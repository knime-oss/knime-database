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

package org.knime.database.node.component.dbrowser;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.regex.Pattern;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

import org.knime.core.node.util.SharedIcons;
import org.knime.database.node.component.dbrowser.filter.search.DefaultSearchFilter;

/**
 * The panel for the DB metadata search filter.
 *
 * @author Andisa Dewi, KNIME.com, Berlin, Germany
 */
public class DBSearchFilterPanel extends JPanel {

    private static final long serialVersionUID = -6298721143049346668L;

    private final JTextField m_keyword = new JTextField(10);

    private final DBMetadataBrowser m_metadataBrowser;

    /**
     * The constructor for the DB search filter panel.
     *
     * @param metadataBrowser the metadata tree browser
     */
    public DBSearchFilterPanel(final DBMetadataBrowser metadataBrowser) {
        this(metadataBrowser, "Search: ");
    }

    /**
     * The constructor for the DB search filter panel.
     *
     * @param metadataBrowser the metadata tree browser
     * @param labelText the search metadata label text. It will be shown from the left side near the searching field and
     *            label will be ignored when text is null.
     */
    public DBSearchFilterPanel(final DBMetadataBrowser metadataBrowser, final String labelText) {

        m_metadataBrowser = metadataBrowser;
        m_keyword.setToolTipText("Search using a keyword in the loaded elements");
        m_keyword.addKeyListener(new KeyListener() {

            @Override
            public void keyTyped(final KeyEvent e) {
                //nothing to do
            }

            @Override
            public void keyReleased(final KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    doSearch();
                }
            }

            @Override
            public void keyPressed(final KeyEvent e) {
                //nothing to do
            }
        });

        final JLabel searchLabel = (labelText != null && !labelText.isEmpty()) ? new JLabel(labelText) : null;

        final JPanel searchPanel = createSearchPanel(searchLabel);

        super.setBorder(new EmptyBorder(0, 5, 0, 5));

        setLayout(new BorderLayout());
        add(searchPanel, BorderLayout.NORTH);

    }

    /**
     * Gets the search filter.
     *
     * @return {@link DefaultSearchFilter} object
     */
    public DefaultSearchFilter getSearchFilter() {
        if (!m_keyword.getText().isEmpty()) {
            final Pattern regex = Pattern.compile("^.*(" + Pattern.quote(m_keyword.getText()) + ").*$",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
            return new DefaultSearchFilter(regex);
        }
        return null;
    }

    private JPanel createSearchPanel(final JLabel label) {

        final JPanel panelForm = new JPanel(new GridBagLayout());
        panelForm.setBorder(new EmptyBorder(5, 0, 5, 0));

        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = -1;
        gbc.gridy = 0;

        if (label != null) {
            gbc.insets = new Insets(0, 3, 0, 3);
            gbc.gridx++;
            panelForm.add(label, gbc);
        }

        gbc.gridx++;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        panelForm.add(m_keyword, gbc);

        final JButton searchButton = new JButton(SharedIcons.SEARCH.get());
        searchButton.setPreferredSize(new Dimension(22, 22));
        searchButton.addActionListener(l -> doSearch());
        searchButton.setToolTipText("Start search in the loaded elements");
        panelForm.add(searchButton);

        return panelForm;
    }

    /**
     * Updates the tree filter according to the given search text.
     */
    public void doSearch() {
        m_metadataBrowser.updateTreeFilter(getSearchFilter());
    }

}
