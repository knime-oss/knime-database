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
 *   2018. m�rc. 9. (Mor Kalla): created
 */
package org.knime.database.node.manipulation.query.completion;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import org.fife.ui.autocomplete.AutoCompletion;
import org.fife.ui.autocomplete.BasicCompletion;
import org.fife.ui.autocomplete.Completion;
import org.fife.ui.autocomplete.CompletionCellRenderer;
import org.fife.ui.autocomplete.DefaultCompletionProvider;
import org.fife.ui.autocomplete.ShorthandCompletion;
import org.fife.ui.autocomplete.TemplateCompletion;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.port.database.aggregation.AggregationFunction;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.DBTableSpec;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.metadata.DBMetaDataReader;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.agent.metadata.impl.SQLKeywords;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.function.aggregation.DBAggregationFunctionSet;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBSchema;
import org.knime.database.model.DBTable;
import org.knime.database.model.DBView;
import org.knime.database.session.DBSession;

/**
 *
 * @author Mor Kalla
 */
public class AutoCompletionResolver {

    private final RSyntaxTextArea m_editor;

    private final DefaultCompletionProvider m_completionProvider;

    private final Map<CompletionType, Set<Completion>> m_completions = new HashMap<>();

    private DBSession m_session;

    private DBSQLDialect m_dialect;

    private DBSQLDialectParameters m_dialectParameters;

    /**
     * Constructor.
     *
     * @param editor the {@link RSyntaxTextArea} editor
     */
    public AutoCompletionResolver(final RSyntaxTextArea editor) {
        m_editor = editor;

        m_completionProvider = new DefaultCompletionProvider();
        m_completionProvider.setAutoActivationRules(true, null);
    }

    /**
     * Install {@link AutoCompletion} object to editor.
     */
    public void installAutoCompletionIntoEditor() {
        final AutoCompletion autoCompletion = new AutoCompletion(m_completionProvider);
        autoCompletion.setListCellRenderer(new CompletionCellRenderer());
        autoCompletion.setParameterAssistanceEnabled(true);
        autoCompletion.install(m_editor);
    }

    /**
     * Refresh database session variables.
     *
     * @param dbSession
     */
    public void refreshDBSessionVariables(final DBSession dbSession) {
        m_session = dbSession;
        final DBAgent agent = m_session == null ? null : dbSession.getAgent();
        m_dialect = agent == null ? null : agent.getDialect();
        m_dialectParameters = agent == null ? null : agent.getDialectParameters();
    }

    //----------------------- Refresh auto-completions -----------------------//

    /**
     * Refresh the completions by adding common completions.
     *
     * @param dbSpec
     * @param flowVariables
     * @throws SQLException
     */
    public void refreshCommonCompletions(final DBTableSpec dbSpec, final Collection<FlowVariable> flowVariables)
        throws SQLException {
        m_completionProvider.clear();

        updateCommonCompletions(dbSpec, flowVariables);
        forEachCompletion(m_completionProvider::addCompletion);
    }

    /**
     * Refresh completions by only showing the default data.
     *
     * @throws SQLException
     */
    public void refreshToDefaultCompletions() throws SQLException {
        m_completionProvider.clear();
        m_completions.clear();

        addSQLKeywords(null);
        addSQLFunctions(null, null);
        forEachCompletion(m_completionProvider::addCompletion);
    }

    /**
     * Refresh the completions by adding database metadata information.
     */
    public void refreshDatabaseSchemaCompletions() {
        m_completionProvider.clear();

        updateDatabaseSchemaCompletions();
        forEachCompletion(m_completionProvider::addCompletion);
    }

    private void updateCommonCompletions(final DBTableSpec dbSpec, final Collection<FlowVariable> flowVariables)
        throws SQLException {
        m_completions.remove(CompletionType.FLOW_VARIABLE);
        m_completions.remove(CompletionType.SQL_FUNCTION);
        m_completions.remove(CompletionType.INPUT_COLUMN);
        m_completions.remove(CompletionType.SQL_KEYWORD);

        addFlowVariables(flowVariables);
        addInputColumns(dbSpec);
        final DBAgent agent = m_session.getAgent();
        addSQLKeywords(agent.getDBMetaDataReader());
        addSQLFunctions(agent.getDBMetaDataReader(), agent.getAggregationFunctions());
    }

    private void forEachCompletion(final Consumer<Completion> consumer) {
        m_completions.values().stream().flatMap(Collection::stream).forEach(consumer);
    }

    private void updateDatabaseSchemaCompletions() {
        m_completions.remove(CompletionType.SCHEMA);
        m_completions.remove(CompletionType.TABLE);
        m_completions.remove(CompletionType.VIEW);
        m_completions.remove(CompletionType.COLUMN);

        addMetadataInformation(m_session.getAgent().getDBMetadataProvider());
    }

    //----------------------- Add auto-completions -----------------------//

    private void addFlowVariables(final Collection<FlowVariable> flowVariables) {
        final Set<Completion> completions =
            m_completions.computeIfAbsent(CompletionType.FLOW_VARIABLE, k -> new HashSet<>());

        for (FlowVariable flowVariable : flowVariables) {
            final String replacement = FlowVariableResolver.getPlaceHolderForVariable(flowVariable);
            final String description = "Flow Variable (" + flowVariable.getType() + ")";
            final ShorthandCompletion completion =
                new ShorthandCompletion(m_completionProvider, flowVariable.getName(), replacement, description);
            completion.setIcon(CompletionType.FLOW_VARIABLE.getIcon());
            completions.add(completion);
        }
    }

    private void addInputColumns(final DBTableSpec dbSpec) {
        final Set<Completion> completions =
            m_completions.computeIfAbsent(CompletionType.INPUT_COLUMN, k -> new HashSet<>());

        for (DBColumn colSpec : dbSpec.getColumns()) {
            final String replacement = m_dialect.delimit(colSpec.getName(), m_dialectParameters);
            final ShorthandCompletion completion =
                new ShorthandCompletion(m_completionProvider, colSpec.getName(), replacement, "( from input port )");
            completion.setIcon(CompletionType.INPUT_COLUMN.getIcon());
            completions.add(completion);
        }
    }

    private void addSQLKeywords(final DBMetaDataReader metadataReader) throws SQLException {
        final Set<Completion> completions =
            m_completions.computeIfAbsent(CompletionType.SQL_KEYWORD, k -> new HashSet<>());

        final Set<String> keywords = new HashSet<>(Arrays.asList(SQLKeywords.getSQLKeywords("DUMMY")));

        if (metadataReader != null) {
            Arrays.stream(metadataReader.getSQLKeywords()).map(String::toUpperCase).forEach(keywords::add);
        }

        keywords.stream().map(s -> new BasicCompletion(m_completionProvider, s)).forEach(c -> {
            c.setIcon(CompletionType.SQL_KEYWORD.getIcon());
            completions.add(c);
        });
    }

    private void addSQLFunctions(final DBMetaDataReader metadataReader,
        final DBAggregationFunctionSet aggregationFunctionSet) throws SQLException {
        final Set<Completion> completions =
            m_completions.computeIfAbsent(CompletionType.SQL_FUNCTION, k -> new HashSet<>());

        final Set<String> functions = new HashSet<>(Arrays.asList(SQLKeywords.getFunctions("DUMMY")));
        if (metadataReader != null) {
            Arrays.stream(metadataReader.getFunctions()).map(String::toUpperCase).forEach(functions::add);
        }

        if (aggregationFunctionSet != null) {
            aggregationFunctionSet.getFunctions().stream().map(AggregationFunction::getLabel).forEach(functions::add);
        }

        functions.stream().map(s -> new TemplateCompletion(m_completionProvider, s, s, s + "(${cursor})"))
            .forEach(c -> {
                c.setIcon(CompletionType.SQL_FUNCTION.getIcon());
                completions.add(c);
            });
    }

    private void addMetadataInformation(final DBMetadataProvider metadataProvider) {
        final Set<Completion> completions = m_completions.computeIfAbsent(CompletionType.SCHEMA, k -> new HashSet<>());

        if (metadataProvider.getMetadata().isPresent()) {
            ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DBMetadata metadata = metadataProvider.getMetadata().get();

            for (DBSchema schema : metadata.getSchemas()) {

                String schemaName = schema.getName();

                final String replacement = m_dialect.delimit(schemaName, m_dialectParameters);
                ShorthandCompletion completion =
                    new ShorthandCompletion(m_completionProvider, schemaName, replacement, null);
                completion.setIcon(CompletionType.SCHEMA.getIcon());
                completions.add(completion);

                addTablesAndColumns(executionMonitor, schemaName, schema.getTables());
                addViewsAndColumns(executionMonitor, schemaName, schema.getViews());
            }
        }

    }

    private void addTablesAndColumns(final ExecutionMonitor exec, final String schemaName,
        final Iterable<DBTable> tables) {

        final Set<Completion> completions = m_completions.computeIfAbsent(CompletionType.TABLE, k -> new HashSet<>());

        for (DBTable table : tables) {
            final String tableName = table.getName();
            final String replacement = m_dialect.delimit(tableName, m_dialectParameters);
            final ShorthandCompletion completion =
                new ShorthandCompletion(m_completionProvider, tableName, replacement, "( " + schemaName + " )");
            completion.setIcon(CompletionType.TABLE.getIcon());
            completions.add(completion);

            addColumns(table.getStoredColumns(exec), tableName);
        }
    }

    private void addViewsAndColumns(final ExecutionMonitor exec, final String schemaName,
        final Iterable<DBView> views) {

        final Set<Completion> completions = m_completions.computeIfAbsent(CompletionType.VIEW, k -> new HashSet<>());

        for (DBView view : views) {
            final String viewName = view.getName();
            final String replacement = m_dialect.delimit(viewName, m_dialectParameters);
            final ShorthandCompletion completion =
                new ShorthandCompletion(m_completionProvider, viewName, replacement, "( " + schemaName + " )");
            completion.setIcon(CompletionType.VIEW.getIcon());
            completions.add(completion);

            addColumns(view.getStoredColumns(exec), viewName);
        }
    }

    private void addColumns(final Iterable<DBColumn> columns, final String parentName) {
        final Set<Completion> completions = m_completions.computeIfAbsent(CompletionType.COLUMN, k -> new HashSet<>());
        if (columns != null) {
            for (DBColumn column : columns) {
                final String replacement = m_dialect.delimit(column.getName(), m_dialectParameters);
                final ShorthandCompletion completion = new ShorthandCompletion(m_completionProvider, column.getName(),
                    replacement, "( " + parentName + " )");
                completion.setIcon(CompletionType.COLUMN.getIcon());
                completions.add(completion);
            }
        }
    }

}
