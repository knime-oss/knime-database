/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ---------------------------------------------------------------------
 *
 * History
 *   Sep 6, 2023 (benjamin): created
 */
package org.knime.database.node.webui.sql;

import java.util.List;

import org.knime.core.node.Node;
import org.knime.core.node.NodeFactory;
import org.knime.core.webui.node.dialog.scripting.CodeGenerationRequest;
import org.knime.core.webui.node.dialog.scripting.CodeGenerationRequest.PromptRequestBody;
import org.knime.core.webui.node.dialog.scripting.InputOutputModel;
import org.knime.core.webui.node.dialog.scripting.InputOutputModelNameAndTypeUtils;
import org.knime.core.webui.node.dialog.scripting.ScriptingService;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.node.webui.sql.SQLEditorAutoCompletion.DBMetadataSuggestion;

/**
 * Shared {@link ScriptingService} implementation for the DB SQL Editor nodes.
 *
 * @author Benjamin Wilhelm, KNIME GmbH, Berlin, Germany
 */
public class SQLEditorScriptingService extends ScriptingService {

    /**
     * Interface for a provider of a code suggestion prompt for the SQL Editor.
     */
    public interface CodeSuggestionPromptProvider {
        /**
         * Generate the appropriate prompt for an LLM based on the user prompt, current SQL statement as well as this
         * node's configuration.
         *
         * @param userPrompt the free-form instruction provided by the user
         * @param currentCode the current SQL statement shown in the editor
         * @param inputModels the models describing the available input tables and columns for this node
         * @return a {@link CodeGenerationRequest} that encapsulates the constructed LLM prompt and related metadata,
         *         which will be used by the scripting framework to request and apply an SQL code suggestion in the SQL
         *         Editor node
         */
        CodeGenerationRequest getCodeSuggestionRequest(String userPrompt, String currentCode,
            InputOutputModel[] inputModels);
    }

    private final CodeSuggestionPromptProvider m_codeSuggestionPromptProvider;

    /**
     * Constructor for the SQL editor scripting service that defines how to get a code suggestion for the respective
     * node.
     *
     * @param codeSuggestionPromptProvider The prompt provider for the node that starts the scripting service
     */
    public SQLEditorScriptingService(final CodeSuggestionPromptProvider codeSuggestionPromptProvider) {
        super(null, SQLEditorDialogUtils.SUPPORTED_VARIABLE_TYPES::contains);
        m_codeSuggestionPromptProvider = codeSuggestionPromptProvider;
    }

    @Override
    public RpcService getJsonRpcService() {
        return new SQLEditorRpcService();
    }

    public class SQLEditorRpcService extends RpcService {
        @Override
        protected CodeGenerationRequest getCodeSuggestionRequest(final String userPrompt, final String currentCode,
            final InputOutputModel[] inputModels) {
            return m_codeSuggestionPromptProvider.getCodeSuggestionRequest(userPrompt, currentCode, inputModels);
        }

        public List<DBMetadataSuggestion> getAutoCompletionSuggestions() {
            return SQLEditorDialogUtils.findDBPortObject(getWorkflowControl().getInputSpec()) //
                .filter(po -> po.isSessionExists()) //
                .map(po -> po.getDBSession()) //
                .flatMap(session -> {
                    var dialect = session.getDialect();
                    var metadataReader = session.getAgent(DBMetadataReader.class);

                    return metadataReader.getMetadata() //
                        .map(metadata -> SQLEditorAutoCompletion.getMetadataSuggestions(dialect, metadata)); //
                }) //
                .orElseGet(List::of);

        }
    }

    /**
     * Default implementation of a {@link CodeSuggestionPromptProvider} for SQL nodes.
     */
    public static class DefaultSQLEditorCodeSuggestionPromptProvider implements CodeSuggestionPromptProvider {

        private final NodeFactory<?> m_nodeFactory;

        /**
         * Construct a {@link DefaultSQLEditorCodeSuggestionPromptProvider} with a node factory from which the node
         * description is fetched.
         *
         * @param nodeFactory The node factory to fetch the node description from
         */
        public DefaultSQLEditorCodeSuggestionPromptProvider(final NodeFactory<?> nodeFactory) {
            m_nodeFactory = nodeFactory;
        }

        @Override
        public CodeGenerationRequest getCodeSuggestionRequest(final String userPrompt, final String currentCode,
            final InputOutputModel[] inputModels) {
            var nodeDescription = Node.invokeGetNodeDescription(m_nodeFactory);
            var nodeName = nodeDescription.getNodeName();

            var inputTables = InputOutputModelNameAndTypeUtils.getAllTables(inputModels);
            var dbDataModels = InputOutputModelNameAndTypeUtils.getModelsMatchingNamePrefix(inputModels,
                InputOutputModel.OBJECT_PORT_TYPE_NAME, "DB");
            var flowVariables = InputOutputModelNameAndTypeUtils.getSupportedFlowVariables(inputModels);

            // Build a description of available placeholders and input tables
            StringBuilder placeholderInfo = new StringBuilder();
            placeholderInfo.append("AVAILABLE PLACEHOLDERS:\n");
            placeholderInfo.append("1. '#table#' - References the incoming DB Data table/query "
                + "(will be replaced during execution)\n");
            placeholderInfo.append("2. '$columnName$' - References a column from the KNIME input table\n");
            placeholderInfo.append("   - For looping nodes: replaced with a list of values (e.g., for IN clauses)\n");
            placeholderInfo.append("   - For row manipulation: replaced with individual row values\n");
            placeholderInfo
                .append("3. '$${TvariableName}$$' - References a flow variable value, where T is a type prefix\n");
            placeholderInfo.append("   - The type prefix T can be I for integers, D for doubles or S for strings\n");
            placeholderInfo.append("   - Use for parameterization of queries with dynamic values\n");
            placeholderInfo.append("   - Example: SELECT * FROM table WHERE id = $${ImyId}$$\n\n");

            // Add database columns from DB Data port (only the first table because DB nodes have at max one DB table
            // input port)
            if (dbDataModels.length > 0 && dbDataModels[0].length > 0) {
                placeholderInfo.append("DATABASE COLUMNS (from DB Data port):\n");
                placeholderInfo.append("The '#table#' placeholder provides access to these columns:\n");
                for (var column : dbDataModels[0]) {
                    placeholderInfo.append("- ").append(column.name()).append(" (").append(column.type()).append(")\n");
                }
                placeholderInfo.append("\n");
            }

            // Add KNIME input table columns (only the first table because DB nodes have at max one table input port)
            if (inputTables.length > 0) {
                placeholderInfo.append("KNIME INPUT TABLE COLUMNS:\n");
                for (var column : inputTables[0]) {
                    placeholderInfo.append("- ").append(column.name()).append(" (").append(column.type())
                        .append(") -> use as $").append(column.name()).append("$\n");
                }
                placeholderInfo.append("\n");
            }

            // Add flow variables
            if (flowVariables.length > 0) {
                placeholderInfo.append("FLOW VARIABLES:\n");
                for (var flowVar : flowVariables) {
                    var typePrefix = getFlowVariableTypePrefix(flowVar.type());
                    placeholderInfo.append("- ").append(flowVar.name()).append(" (").append(flowVar.type())
                        .append(") -> use as $${").append(typePrefix).append(flowVar.name()).append("}$$\n");
                }
                placeholderInfo.append("\n");
            }

            String prompt = """
                    Generate SQL code for the %s node based on the user's request.

                    %s

                    Node Purpose:
                    %s

                    GUIDELINES:
                    - Choose the appropriate SQL statement type (SELECT, INSERT, UPDATE, DELETE) based on the node's \
                    purpose
                    - Use '#table#' when creating sub-queries from incoming DB Data
                    - Use '$columnName$' placeholders when working with KNIME input table columns
                    - For looping/parameterized queries: use WHERE clauses with IN or equality conditions
                    - For row manipulation: use INSERT/UPDATE/DELETE with column placeholders
                    - Write clean, efficient SQL that matches the node's intended use case

                    User Request:
                    %s

                    RESPONSE FORMAT:
                    - Return ONLY the SQL query as plain text
                    - Do NOT wrap it in ```sql``` code blocks
                    - Do NOT include explanations or comments
                    - Use appropriate placeholders based on the node type and user request
                    """.formatted(nodeName, placeholderInfo.toString(), nodeDescription.getXMLDescription(),
                userPrompt);

            return new CodeGenerationRequest(//
                "/prompt", new PromptRequestBody(prompt, nodeName));
        }

        /**
         * Maps a flow variable type identifier to its type prefix character used in SQL placeholders.
         *
         * @param typeId the flow variable type identifier (e.g., "INTEGER", "DOUBLE", "STRING")
         * @return the type prefix character ('I', 'D', or 'S'), or empty string if type is not supported
         */
        private static String getFlowVariableTypePrefix(final String typeId) {
            return switch (typeId.toUpperCase()) {
                case "INTEGER" -> "I";
                case "DOUBLE" -> "D";
                case "STRING" -> "S";
                default -> throw new IllegalArgumentException("Invalid type encountered");
            };
        }
    }
}
