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
 */

package org.knime.database.node.component.sqleditor.completion;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.fife.ui.autocomplete.AutoCompletion;
import org.fife.ui.autocomplete.BasicCompletion;
import org.fife.ui.autocomplete.Completion;
import org.fife.ui.autocomplete.CompletionCellRenderer;
import org.fife.ui.autocomplete.DefaultCompletionProvider;
import org.fife.ui.autocomplete.TemplateCompletion;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.knime.core.node.port.database.aggregation.AggregationFunction;
import org.knime.database.agent.metadata.impl.SQLKeywords;
import org.knime.database.function.aggregation.DBAggregationFunctionSet;
import org.knime.database.session.DBSession;

/**
 * A model to manage the SQL text editor auto-completions.
 *
 * @author Mor Kalla
 */
public class AutoCompletionResolver {

    private final RSyntaxTextArea m_textEditor;

    private final DefaultCompletionProvider m_completionProvider;

    private final Map<CompletionType, Set<Completion>> m_completions = new HashMap<>();

    private final List<AutoCompletable> m_registeredAutoCompletables = new ArrayList<>();

    private AutoCompletable m_metadataAutoCompletable;

    private AutoCompletion m_currentlyInstalledAutoCompletion;

    private DBSession m_session;

    /**
     * Constructor for {@code AutoCompletionResolver}.
     *
     * @param textEditor the {@link RSyntaxTextArea} SQL text editor
     */
    public AutoCompletionResolver(final RSyntaxTextArea textEditor) {
        m_textEditor = textEditor;

        m_completionProvider = new DefaultCompletionProvider();
        m_completionProvider.setAutoActivationRules(true, null);
    }

    /**
     * Installs the {@code AutoCompletion} object into SQL text editor.
     */
    public void installAutoCompletionIntoEditor() {
        if (m_currentlyInstalledAutoCompletion != null) {
            m_currentlyInstalledAutoCompletion.uninstall();
        }

        m_currentlyInstalledAutoCompletion = new AutoCompletion(m_completionProvider);
        m_currentlyInstalledAutoCompletion.setListCellRenderer(new CompletionCellRenderer());
        m_currentlyInstalledAutoCompletion.setParameterAssistanceEnabled(true);
        m_currentlyInstalledAutoCompletion.install(m_textEditor);
    }

    /**
     * Registers an {@code AutoCompletable} object for a further processing.
     * <p>
     * The database metadata auto-completions must be registered be the
     * {@link #setMetadataAutoCompletable(AutoCompletable)}.
     *
     * @param autoCompletable the {@link AutoCompletable} object
     */
    public void registerAutoCompletable(final AutoCompletable autoCompletable) {
        m_registeredAutoCompletables.add(autoCompletable);
    }

    /**
     * Sets an {@code AutoCompletable} object to get completion from the metadata browser.
     *
     * @param autoCompletable the {@link AutoCompletable} object
     */
    public void setMetadataAutoCompletable(final AutoCompletable autoCompletable) {
        m_metadataAutoCompletable = autoCompletable;
    }

    /**
     * Refreshes database session variables.
     *
     * @param session the {@link DBSession} object
     */
    public void setDBSession(final DBSession session) {
        m_session = session;
    }

    //----------------------- Refresh auto-completions -----------------------//

    /**
     * Refreshes available completions.
     *
     * @throws SQLException if database metadata is not available
     */
    public void refreshCommonCompletions() throws SQLException {
        m_completionProvider.clear();

        for (AutoCompletable supplier : m_registeredAutoCompletables) {
            supplier.createAutoCompletions(m_completionProvider).forEach(m_completions::put);
        }

        m_completions.remove(CompletionType.SQL_KEYWORD);
        addSQLKeywords(m_session.getMetadata().getSQLKeywords());

        m_completions.remove(CompletionType.SQL_FUNCTION);
        addSQLFunctions(m_session.getMetadata().getSQLFunctions(), m_session.getAggregationFunctions());

        addAllCompletionsToProvider();
    }

    /**
     * Refreshes completions by only showing the default one.
     *
     * @throws SQLException if database metadata is not available
     */
    public void refreshToDefaultCompletions() throws SQLException {
        m_completionProvider.clear();
        m_completions.clear();

        addSQLKeywords(null);
        addSQLFunctions(null, null);

        addAllCompletionsToProvider();
    }

    /**
     * Refreshes completions by adding database metadata information.
     */
    public void refreshDatabaseSchemaCompletions() {
        m_completionProvider.clear();

        Objects.requireNonNull(m_metadataAutoCompletable, "metadataAutoCompletable");

        m_metadataAutoCompletable.createAutoCompletions(m_completionProvider).forEach(m_completions::put);

        addAllCompletionsToProvider();
    }

    private void addAllCompletionsToProvider() {
        m_completions.values().stream().flatMap(Collection::stream).forEach(m_completionProvider::addCompletion);
    }

    //----------------------- Add auto-completions -----------------------//

    private void addSQLKeywords(final String[] sqlKeywords) {
        final Set<Completion> completions =
            m_completions.computeIfAbsent(CompletionType.SQL_KEYWORD, key -> new HashSet<>());

        //TODO: AP-9205: Revisit SQLKeywords implementation.
        final Set<String> keywords = new HashSet<>(Arrays.asList(SQLKeywords.getSQLKeywords("DUMMY")));

        if (sqlKeywords != null) {
            Arrays.stream(sqlKeywords).map(String::toUpperCase).forEach(keywords::add);
        }

        keywords.stream().map(s -> new BasicCompletion(m_completionProvider, s)).forEach(completion -> {
            completion.setIcon(CompletionType.SQL_KEYWORD.getIcon());
            completions.add(completion);
        });
    }

    private void addSQLFunctions(final String[] sqlFunctions, final DBAggregationFunctionSet aggregationFunctionSet) {
        final Set<Completion> completions =
            m_completions.computeIfAbsent(CompletionType.SQL_FUNCTION, key -> new HashSet<>());

        //TODO: AP-9205: Revisit SQLKeywords implementation.
        final Set<String> functions = new HashSet<>(Arrays.asList(SQLKeywords.getFunctions("DUMMY")));
        if (sqlFunctions != null) {
            Arrays.stream(sqlFunctions).map(String::toUpperCase).forEach(functions::add);
        }

        if (aggregationFunctionSet != null) {
            aggregationFunctionSet.getFunctions().stream().map(AggregationFunction::getLabel).forEach(functions::add);
        }

        //escape all $ in the template part to prevent deadlock in the TemplateCompletion parser AP-17520
        functions.stream()
            .map(s -> new TemplateCompletion(m_completionProvider, s, s, s.replace("$", "$$") + "(${cursor})"))
            .forEach(completion -> {
                completion.setIcon(CompletionType.SQL_FUNCTION.getIcon());
                completions.add(completion);
            });
    }

}
