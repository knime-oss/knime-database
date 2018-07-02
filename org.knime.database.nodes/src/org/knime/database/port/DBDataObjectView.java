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
 *   Oct 7, 2017 (Tobias): created
 */
package org.knime.database.port;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rtextarea.CaretStyle;
import org.fife.ui.rtextarea.ConfigurableCaret;
import org.fife.ui.rtextarea.RTextArea;
import org.fife.ui.rtextarea.RTextScrollPane;
import org.knime.database.DBDataObject;

/**
 * Display component for DB data (DB Query) tab.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBDataObjectView extends JPanel {

    private static final long serialVersionUID = 1L;

    /**
     * Constructor for {@link DBDataObjectView}.
     *
     * @param data {@link DBDataObject}
     */
    public DBDataObjectView(final DBDataObject data) {
        super(new GridBagLayout());
        super.setName("DB Query");
        //editor setup
        final RSyntaxTextArea editor = new RSyntaxTextArea(RTextArea.OVERWRITE_MODE);
        editor.setSyntaxEditingStyle(SyntaxConstants.SYNTAX_STYLE_SQL);
        editor.setText(data.getQuery().getQuery());
        editor.setEditable(false);
        editor.setLineWrap(true);
        final ConfigurableCaret caret = new ConfigurableCaret(CaretStyle.VERTICAL_LINE_STYLE);
        caret.setVisible(false);
        editor.setCaret(caret);
        editor.setHighlightCurrentLine(false);
        editor.setBorder(new LineBorder(Color.BLACK, 1));
        //editor scroll panel setup
        final RTextScrollPane editorScrollPane = new RTextScrollPane(editor);
        editorScrollPane.setBorder(new EmptyBorder(5, 5, 5, 5));
        editorScrollPane.setPreferredSize(new Dimension(300, 300));
        editorScrollPane.setFoldIndicatorEnabled(false);
        editorScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        editorScrollPane.setLineNumbersEnabled(false);
        //copy to clipboard button setup
        final JButton copyToClipboard = new JButton("Copy SQL to clipboard");
        copyToClipboard.addActionListener(event -> {
            final StringSelection selection = new StringSelection(data.getQuery().getQuery());
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, null);
        });
        copyToClipboard.setToolTipText("Copy SQL to clipboard");
        final JPanel copyToClipboardPanel = new JPanel(new BorderLayout());
        copyToClipboardPanel.setBorder(new EmptyBorder(20, 1, 15, 15));
        copyToClipboardPanel.add(copyToClipboard, BorderLayout.EAST);
        //all query display related panels join together here.
        final JPanel queryOutputOuterPanel = new JPanel(new BorderLayout());
        queryOutputOuterPanel.add(editorScrollPane, BorderLayout.CENTER);
        queryOutputOuterPanel.add(copyToClipboardPanel, BorderLayout.SOUTH);

        final JScrollPane jsp = new JScrollPane(queryOutputOuterPanel);
        jsp.setPreferredSize(new Dimension(300, 300));
        final GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.CENTER;
        c.fill = GridBagConstraints.BOTH;
        c.weightx = 1;
        c.weighty = 1;
        super.add(jsp, c);
    }
}
