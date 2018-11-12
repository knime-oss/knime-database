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
 *   Mar 10, 2018 (Viktor_Buria): created
 */
package org.knime.database.node.component.sqleditor;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Insets;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.border.EtchedBorder;

import org.fife.rsta.ui.search.ReplaceToolBar;
import org.fife.rsta.ui.search.SearchEvent;
import org.fife.rsta.ui.search.SearchListener;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rtextarea.RTextArea;
import org.fife.ui.rtextarea.RTextScrollPane;
import org.fife.ui.rtextarea.SearchContext;
import org.fife.ui.rtextarea.SearchEngine;
import org.fife.ui.rtextarea.SearchResult;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.SQLQuery;
import org.knime.database.node.component.sqleditor.fragment.preview.DBViewPreviewPanel;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * The SQL text editor with an integrated find &amp; replace tool bar.
 *
 * @author Gal Rubinstein
 */
public class SQLTextEditor {

    /**
     * Interface to provide a resolver from the dialogue to the the {@link SQLTextEditor} to resolve the query for the
     * query reviewer.
     *
     * @author Gal_Rubinstein
     */
    public interface PreviewPanelQueryResolver {

        /**
         * Resolves a query to make it executable for previewing.
         *
         * @param editedQuery the input query.
         * @param session the current database session.
         * @return an {@link SQLQuery} object.
         * @throws InvalidSettingsException if the query is not available due to invalid settings.
         */
        SQLQuery resolve(String editedQuery, DBSession session) throws InvalidSettingsException;

    }

    /**
     * The advanced SQL editor with a syntaxes highlighting and integrated find &amp; replace tool bar.
     *
     * @author Viktor Buria
     */
    private static class SearchToolBarPanel extends JPanel implements SearchListener {

        private static final long serialVersionUID = 110086244721382437L;

        private final RTextArea m_textArea;

        private final ReplaceToolBar m_replaceToolBar;

        private final JLabel m_statusLabel;

        SearchToolBarPanel(final RTextArea textArea) {

            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

            m_textArea = textArea;

            m_replaceToolBar = new ReplaceToolBar(this);
            add(m_replaceToolBar);

            // Workaround for the "Mark All" check-box to enable by default.
            final SearchContext context = m_replaceToolBar.getSearchContext();
            context.setMarkAll(false);
            context.setMarkAll(true);

            m_statusLabel = new JLabel();
            add(createSearchStatusPanel(m_statusLabel));
        }

        private static JPanel createSearchStatusPanel(final JLabel statusLabel) {
            final JPanel panel = new JPanel();
            panel.setLayout(new BorderLayout());
            panel.add(new JLabel(" "), BorderLayout.LINE_START);
            panel.add(statusLabel, BorderLayout.CENTER);
            return panel;
        }

        /**
         * Listens for events from our search dialogs and actually does the dirty work.
         */
        @Override
        public void searchEvent(final SearchEvent e) {

            final SearchEvent.Type type = e.getType();
            final SearchContext context = e.getSearchContext();
            final SearchResult result;

            switch (type) {
                case MARK_ALL:
                    result = SearchEngine.markAll(m_textArea, context);
                    break;
                case FIND:
                    result = SearchEngine.find(m_textArea, context);
                    if (!result.wasFound()) {
                        UIManager.getLookAndFeel().provideErrorFeedback(m_textArea);
                    }
                    break;
                case REPLACE:
                    result = SearchEngine.replace(m_textArea, context);
                    if (!result.wasFound()) {
                        UIManager.getLookAndFeel().provideErrorFeedback(m_textArea);
                    }
                    break;
                case REPLACE_ALL:
                    result = SearchEngine.replaceAll(m_textArea, context);
                    JOptionPane.showMessageDialog(null, result.getCount() + " occurrences replaced.");
                    break;
                default:
                    result = null;
                    break;
            }

            String text = "Text not found";
            if (result != null) {
                if (result.wasFound()) {
                    text = "Text found; occurrences marked: " + result.getMarkedCount();
                } else if (type == SearchEvent.Type.MARK_ALL) {
                    if (result.getMarkedCount() > 0) {
                        text = "Occurrences marked: " + result.getMarkedCount();
                    } else {
                        text = "";
                    }
                }
            }

            m_statusLabel.setText(text);
        }

        @Override
        public String getSelectedText() {
            return m_textArea.getSelectedText();
        }

    }

    private static final EmptyBorder EMPTY_BORDER = new EmptyBorder(5, 5, 5, 5);

    private static final Dimension DEFAULT_PREFERRED_SIZE = new Dimension(550, 400);

    private final RSyntaxTextArea m_editor;

    private final JComponent m_editorComponent;

    private final PreviewPanelQueryResolver m_previewResolver;

    private DBViewPreviewPanel m_previewPanel;

    private JSplitPane m_editorAndPreviewSplitPane;

    /**
     * Constructor for {@linkplain SQLTextEditor} that allows showing/hiding of the filter section.
     *
     * @param showFilter if {@code true} filter section will be shown, {@code false} otherwise.
     * @param previewPanelQueryResolver if not {@code null} query preview will be shown and this resolver will be used,
     *            if {@code null} no query preview will be shown.
     */
    public SQLTextEditor(final boolean showFilter, final PreviewPanelQueryResolver previewPanelQueryResolver) {
        m_editor = createEditor();
        m_editorComponent =
            createEditorComponent(m_editor, showFilter, previewPanelQueryResolver != null, DEFAULT_PREFERRED_SIZE);
        m_previewResolver = previewPanelQueryResolver;
    }

    /**
     * Constructor for {@linkplain SQLTextEditor} that allows showing/hiding of the filter section.
     *
     * @param showFilter if {@code true} filter section will be shown, {@code false} otherwise.
     * @param previewPanelQueryResolver if not {@code null} query preview will be shown and this resolver will be used,
     *            if {@code null} no query preview will be shown.
     * @param preferredSize externally define the preferred size of this component
     */
    public SQLTextEditor(final boolean showFilter, final PreviewPanelQueryResolver previewPanelQueryResolver,
        final Dimension preferredSize) {
        m_editor = createEditor();
        m_editorComponent =
            createEditorComponent(m_editor, showFilter, previewPanelQueryResolver != null, preferredSize);
        m_previewResolver = previewPanelQueryResolver;
    }

    /**
     * Gets the editor component.
     *
     * @return the SQLEditor's {@link JComponent}
     */
    public JComponent getEditorComponent() {
        return m_editorComponent;
    }

    /**
     * Gets the editor.
     *
     * @return the instance of {@link RSyntaxTextArea}
     */
    public RSyntaxTextArea getEditor() {
        return m_editor;
    }

    /**
     * Gets SQL editor's content as string.
     *
     * @return the current content of sql editor
     */
    public String getText() {
        return m_editor.getText();
    }

    /**
     * Sets SQL editor content.
     *
     * @param text the new content of SQL editor.
     */
    public void setText(final String text) {
        m_editor.setText(text);
    }

    /**
     * Initializes this SQL text editor with the current session and {@link DataTypeMappingConfiguration}.
     *
     * @param session the session to set
     * @param externalToKnimeSupplier the configuration supplier that contains the data type mapping rules
     */
    public void initialize(final DBSession session,
        final DBDataTypeMappingConfigurationSupplier externalToKnimeSupplier) {
        if (m_previewPanel != null) {
            m_previewPanel.initialize(session, externalToKnimeSupplier);
        }
    }

    /**
     * Replaces selected text by the provided one.
     *
     * @param text the replacement of selected text
     */
    public void replaceSelection(final String text) {
        m_editor.replaceSelection(text);
        m_editor.requestFocus();
    }

    /**
     * Proxy method to disable the evaluation button and add a tooltip message.
     *
     * @param message the tooltip message
     */
    public void disableEvaluation(final String message) {
        if (m_previewPanel != null) {
            m_previewPanel.disableEvaluation(message);
        }
    }

    /**
     * Proxy method to enable the evaluation button and reset its tooltip.
     */
    public void enableEvaluation() {
        if (m_previewPanel != null) {
            m_previewPanel.enableEvaluation();
        }
    }

    private static RSyntaxTextArea createEditor() {

        final RSyntaxTextArea editor = new RSyntaxTextArea();
        editor.setSyntaxEditingStyle(SyntaxConstants.SYNTAX_STYLE_SQL);
        editor.setCodeFoldingEnabled(true);
        editor.setAntiAliasingEnabled(true);
        editor.setAutoIndentEnabled(true);
        editor.setAnimateBracketMatching(true);
        editor.setFadeCurrentLineHighlight(true);
        editor.setHighlightCurrentLine(true);
        editor.setLineWrap(false);
        editor.setRoundedSelectionEdges(true);
        editor.setBorder(new EtchedBorder());
        editor.setTabSize(4);

        return editor;
    }

    private JComponent createEditorComponent(final RSyntaxTextArea editor, final boolean showFilter,
        final boolean showPreviewPanel, final Dimension preferredSize) {
        final JPanel sqlEditorPanel = new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = -6301630309225730179L;

            @Override
            public Dimension getMinimumSize() {
                Dimension minimumSize = super.getMinimumSize();
                final DBViewPreviewPanel previewPanel = m_previewPanel;
                if (previewPanel != null && !previewPanel.isOpen()) {
                    final JSplitPane splitPane = m_editorAndPreviewSplitPane;
                    final Insets splitPaneInsets = splitPane.getInsets();
                    final int splitPaneHeight = splitPane.getHeight() - splitPane.getDividerSize() - splitPaneInsets.top
                        - splitPaneInsets.bottom;
                    final int minimumHeight =
                        Math.max(minimumSize.height, splitPaneHeight - previewPanel.getMaximumSize().height);
                    minimumSize = new Dimension(minimumSize.width, minimumHeight);
                }
                return minimumSize;
            }

            @Override
            public Dimension getPreferredSize() {
                final DBViewPreviewPanel previewPanel = m_previewPanel;
                return previewPanel == null || previewPanel.isOpen() ? super.getPreferredSize() : getMinimumSize();
            }
        };
        final JLabel editorLabel = new JLabel("SQL Statement");
        editorLabel.setBorder(EMPTY_BORDER);

        final RTextScrollPane editorScrollPane = new RTextScrollPane(editor);
        editorScrollPane.setPreferredSize(preferredSize);
        editorScrollPane.setFoldIndicatorEnabled(true);
        sqlEditorPanel.add(editorLabel, BorderLayout.NORTH);
        sqlEditorPanel.add(editorScrollPane, BorderLayout.CENTER);

        if (showPreviewPanel) {
            final DBViewPreviewPanel previewPanel = new DBViewPreviewPanel(// Forced line break.
                (session) -> m_previewResolver.resolve(m_editor.getText(), session), // Forced line break.
                (event, panel) -> {
                    switch (event) {
                        case CLOSED:
                            m_editorAndPreviewSplitPane.resetToPreferredSizes();
                            break;
                        case OPENED:
                            m_editorAndPreviewSplitPane.setDividerLocation(.5);
                            break;
                        case UPDATED:
                            if (panel.getSize().height == panel.getMinimumSize().height) {
                                m_editorAndPreviewSplitPane.setDividerLocation(.5);
                            }
                        default:
                            break;
                    }
                });
            previewPanel.setStatementFont(editor.getFont());
            m_previewPanel = previewPanel;
            final JSplitPane editorAndPreviewSplitPane =
                new JSplitPane(JSplitPane.VERTICAL_SPLIT, sqlEditorPanel, previewPanel) {
                    private static final long serialVersionUID = 5987705213821934534L;

                    @Override
                    public Dimension getMinimumSize() {
                        final Dimension topComponentMinimumSize = getTopComponent().getMinimumSize();
                        final Dimension bottomComponentMinimumSize = getBottomComponent().getMinimumSize();
                        return new Dimension(Math.max(topComponentMinimumSize.width, bottomComponentMinimumSize.width),
                            topComponentMinimumSize.height + getDividerSize() + bottomComponentMinimumSize.height);
                    }
                };
            editorAndPreviewSplitPane.setResizeWeight(1.);
            m_editorAndPreviewSplitPane = editorAndPreviewSplitPane;
            return editorAndPreviewSplitPane;
        } else if (showFilter) {
            final SearchToolBarPanel searchPanel = new SearchToolBarPanel(editor);
            sqlEditorPanel.add(searchPanel, BorderLayout.SOUTH);
        }
        return sqlEditorPanel;
    }

}
