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
package org.knime.database.node.manipulation.query;

import static org.knime.core.node.port.database.DatabaseQueryConnectionSettings.TABLE_PLACEHOLDER;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;

import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.Node;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.workflow.NodeContext;
import org.knime.core.webui.node.dialog.scripting.CodeGenerationRequest;
import org.knime.core.webui.node.dialog.scripting.CodeGenerationRequest.PromptRequestBody;
import org.knime.core.webui.node.dialog.scripting.InputOutputModel;
import org.knime.core.webui.node.dialog.scripting.InputOutputModelNameAndTypeUtils;
import org.knime.core.webui.node.dialog.scripting.ScriptingService;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.FileStoreFactoryCreator;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.node.webui.sql.DBFlowVariableProvider;
import org.knime.database.node.webui.sql.SQLEditorDialogUtils;
import org.knime.database.node.webui.sql.SQLEditorScriptingService;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;

/**
 * {@link ScriptingService} implementation for the DB Query node.
 *
 * @author Benjamin Wilhelm, KNIME GmbH, Berlin, Germany
 */
final class DBSQLQueryScriptingService extends SQLEditorScriptingService {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBSQLQueryScriptingService.class);

    private static final int PREVIEW_ROWS_LIMIT = 10;

    private final DBFlowVariableProvider m_flowVarProvider;

    private final DBOutputTablePreview m_tablePreview;

    DBSQLQueryScriptingService(final DBOutputTablePreview tablePreview) {
        m_tablePreview = tablePreview;
        m_flowVarProvider = new DBFlowVariableProvider(getWorkflowControl());
    }

    @Override
    public RpcService getJsonRpcService() {
        return new DBSQLQueryRpcService();
    }

    public DBOutputTablePreview getTablePreview() {
        return m_tablePreview;
    }

    public final class DBSQLQueryRpcService extends SQLEditorRpcService {

        private final Optional<DBPortObject> m_dbPortObject;

        DBSQLQueryRpcService() {
            var workflowControl = getWorkflowControl();

            // Get the DBPortObject from the input port (if available)
            m_dbPortObject = Optional.ofNullable(workflowControl.getInputData()[0]) //
                .filter(DBPortObject.class::isInstance) //
                .map(DBPortObject.class::cast);
        }

        /**
         * Thread-safe reference to the currently running execution monitor. This allows safe cancellation from any
         * thread.
         */
        private final AtomicReference<ExecutionMonitor> m_currentExecutionMonitor = new AtomicReference<>();

        /**
         * Resolves a query to make it executable for previewing. Replace flow variables and the table placeholder.
         * Replace flow variables and the table placeholder.
         *
         * Similar to SQLTextEditor.PreviewPanelQueryResolver.
         *
         * @param configuredQuery the input query from the editor
         * @return an {@link SQLQuery} object
         */
        private SQLQuery resolveQuery(final String configuredQuery) {
            DBDataPortObjectSpec inputSpecs;
            try {
                inputSpecs = DBNodeDialogHelper.asDBDataPortObjectSpec(getWorkflowControl().getInputSpec()[0]);
            } catch (NotConfigurableException e) {
                // this should never happen because the preview evaluation is disabled if the input is not usable
                throw new IllegalStateException(e.getMessage(), e);
            }
            var inQuery = inputSpecs.getData().getQuery().getQuery();
            var query =
                configuredQuery.trim().replaceAll(TABLE_PLACEHOLDER, "(" + Matcher.quoteReplacement(inQuery) + ")");
            query = FlowVariableResolver.parse(query, m_flowVarProvider);
            return new SQLQuery(query.endsWith(";") ? query.substring(0, query.length() - 1) : query);
        }

        /**
         * @return the DBPortObject from the DB input port
         * @throws IllegalStateException if no valid DB connection is available (this should be prevented by disabling
         *             the preview evaluation in this case)
         */
        private DBPortObject getDBPortObject() {
            if (m_dbPortObject.isPresent()) {
                return m_dbPortObject.get();
            }
            // this should never happen because the preview evaluation is disabled if the input is not usable
            throw new IllegalStateException("No valid database connection available.");
        }

        /**
         * Runs the preview query and updates the status. This method handles all execution logic including setup and
         * cleanup of the execution monitor.
         *
         * @param configuredQuery the query to execute
         */
        private void runPreviewAndUpdateStatus(final String configuredQuery) {
            final var execMonitor = new ExecutionMonitor();

            // Register this execution monitor for cancellation support
            m_currentExecutionMonitor.set(execMonitor);

            var dbPort = getDBPortObject();
            var session = dbPort.getDBSession();

            // Create a limited version of the query
            var resolvedQuery = resolveQuery(configuredQuery);
            var limitQuery =
                session.getDialect().dataManipulation().createLimitQuery(resolvedQuery, PREVIEW_ROWS_LIMIT);

            // Execute the query
            var fsf = FileStoreFactoryCreator.createNotInWorkflowCreator();
            var externalToKnime = SQLEditorDialogUtils.getExternalToKnimeMapping(dbPort);
            var reader = session.getAgent(DBReader.class);
            try {
                var resultTable = reader.read(execMonitor, fsf, DBPreviewTable::reader, limitQuery, externalToKnime);

                // Update the preview table with results
                m_tablePreview.updateTable(resultTable);
                updateOutputTable("Preview limited to " + PREVIEW_ROWS_LIMIT + " rows");

                updatePreviewStatus(PreviewResult.okay());

            } catch (CanceledExecutionException e) {
                // User canceled the execution - this is expected behavior, not an error
                LOGGER.debug("Preview query execution was canceled by user");
                // Clear the preview table to avoid showing stale data
                m_tablePreview.updateTable(null);
                updatePreviewStatus(PreviewResult.okay());
            } catch (InvalidSettingsException e) {
                LOGGER.debug("Preview query failed due to invalid type mapping configuration", e);
                updatePreviewStatus(
                    PreviewResult.error("The type mapping configuration is invalid.", limitQuery.getQuery()));
            } catch (SQLException e) {
                LOGGER.debug("Preview query failed with SQL error: " + e.getMessage(), e);
                updatePreviewStatus(PreviewResult.error("SQL error: " + e.getMessage(), limitQuery.getQuery()));
            } catch (IOException e) {
                LOGGER.debug("Preview query failed with I/O error: " + e.getMessage(), e);
                updatePreviewStatus(PreviewResult.error("I/O error: " + e.getMessage()));
            } catch (Exception e) {
                LOGGER.error("Unexpected error during preview query execution", e);
                updatePreviewStatus(PreviewResult.error("Unexpected error: " + e.getMessage(), limitQuery.getQuery()));
            } finally {
                // Always clear the execution monitor when done to prevent memory leaks
                // and indicate that no execution is currently running
                m_currentExecutionMonitor.set(null);
            }
        }

        /**
         * Called by the frontend to start a preview evaluation. This method starts the evaluation in a background
         * thread to avoid blocking the UI.
         *
         * @param configuredQuery the query to evaluate as written in the editor (templates for variables and table name
         *            will be replaced)
         */
        public void evaluatePreview(final String configuredQuery) {
            // Cancel any currently running preview before starting a new one
            cancelPreviewEvaluation();

            // Start the new preview evaluation in a dedicated thread
            new Thread(() -> runPreviewAndUpdateStatus(configuredQuery), "DB SQL Query Preview Evaluation").start();
        }

        /**
         * Called by the frontend to cancel a running preview evaluation. This method is thread-safe and can be called
         * from any thread.
         */
        public void cancelPreviewEvaluation() {
            final var currentMonitor = m_currentExecutionMonitor.get();
            if (currentMonitor != null) {
                LOGGER.debug("Canceling running preview query execution");
                currentMonitor.getProgressMonitor().setExecuteCanceled();
                updatePreviewStatus(PreviewResult.okay());
            } else {
                LOGGER.debug("No preview query execution is currently running");
            }
        }

        private record PreviewResult(String state, String error, String limitQuery) {
            public static PreviewResult okay() {
                return new PreviewResult("okay", null, null);
            }

            public static PreviewResult error(final String errorMessage) {
                return error(errorMessage, null);
            }

            public static PreviewResult error(final String errorMessage, final String limitQuery) {
                return new PreviewResult("error", errorMessage, limitQuery);
            }
        }

        private void updatePreviewStatus(final PreviewResult result) {
            sendEvent("updatePreviewState", result);
        }

        @Override
        protected CodeGenerationRequest getCodeSuggestionRequest(final String userPrompt, final String currentCode,
            final InputOutputModel[] inputModels) {
            NodeContext context = NodeContext.getContext();
            String source = context == null ? "DB SQL Query" : context.getNodeContainer().getName();

            var inputTables = InputOutputModelNameAndTypeUtils.getAllTables(inputModels);

            // Build a description of available input tables
            StringBuilder tableInfo = new StringBuilder();
            if (inputTables.length > 0) {
                tableInfo.append("Available input table:\n");
                tableInfo.append("- Use the placeholder '#table#' to reference the incoming DB Data table\n");
                tableInfo.append("- Available columns:\n");
                for (var column : inputTables[0]) {
                    tableInfo.append("  * ").append(column.name())
                            .append(" (").append(column.type()).append(")\n");
                }
            } else {
                tableInfo.append("No input tables available. The '#table#' placeholder represents the incoming DB Data.\n");
            }

            String prompt = """
                    Generate SQL code for the DB SQL Query node based on the user's request.

                    CRITICAL REQUIREMENTS:
                    1. You MUST use the '#table#' placeholder to reference the incoming DB Data table
                    2. The '#table#' placeholder will be replaced with the incoming SQL query during execution
                    3. Your SQL will create a sub-query by wrapping the incoming query
                    4. Do NOT remove or forget the '#table#' placeholder - it is essential

                    %s

                    Node Description:
                    %s

                    User Request:
                    %s

                    Generate only the SQL query without additional explanations.
                    Do NOT put it in a ```sql ``` code block, but return it plain text.
                    Remember to use '#table#' as the table reference.
                    """.formatted(tableInfo.toString(),
                                 Node.invokeGetNodeDescription(new DBSQLQueryNodeFactory()).getXMLDescription(),
                                 userPrompt);

            return new CodeGenerationRequest(//
                "/prompt", new PromptRequestBody(prompt, source));
        }

        // Forward DBBrowserTreeAPI calls to the the service instance

        @Override
        public Result<List<String>> getCatalogs(final boolean forceReload) {
            return m_dbBrowserTreeService.getCatalogs(forceReload);
        }

        @Override
        public Result<List<String>> getSchemas(final String catalog, final boolean forceReload) {
            return m_dbBrowserTreeService.getSchemas(catalog, forceReload);
        }

        @Override
        public Result<List<Table>> getTables(final String catalog, final String schema, final boolean forceReload) {
            return m_dbBrowserTreeService.getTables(catalog, schema, forceReload);
        }

        @Override
        public Result<List<Column>> getColumns(final String catalog, final String schema, final String table,
            final boolean forceReload) {
            return m_dbBrowserTreeService.getColumns(catalog, schema, table, forceReload);
        }
    }
}
