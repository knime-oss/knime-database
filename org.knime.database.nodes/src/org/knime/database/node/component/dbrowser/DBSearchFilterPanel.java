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
 *   Apr 27, 2017 (adewi): created
 */
package org.knime.database.node.component.dbrowser;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.regex.Pattern;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

import org.knime.database.node.component.dbrowser.filter.search.DefaultSearchFilter;
import org.knime.database.node.component.dbrowser.filter.search.SchemaSearchFilter;
import org.knime.database.node.component.dbrowser.filter.search.SearchFilter;
import org.knime.database.node.component.dbrowser.filter.search.TableSearchFilter;

/**
 * The panel for the DB metadata search filter.
 *
 * @author Andisa Dewi, KNIME.com, Berlin, Germany
 */
public class DBSearchFilterPanel extends JPanel {

    private static final long serialVersionUID = -6298721143049346668L;

    private static final String[] FILTER_OPTION = {"All", "Schema", "Table", "View"};

    private final JTextField m_keyword = new JTextField(10);

    private final JComboBox<String> m_dropDownList = new JComboBox<>(FILTER_OPTION);

    /**
     * The constructor for the DB search filter panel.
     *
     * @param panel the metadata tree browser
     */
    public DBSearchFilterPanel(final DBMetadataTreeBrowserPanel panel) {
        JLabel label = new JLabel("Search: ");

        m_dropDownList.setSelectedIndex(0);
        m_dropDownList.setToolTipText("Specify what to search");

        m_keyword.setToolTipText("Search using a keyword");
        m_keyword.addActionListener(e -> doSearch(panel));

        JButton searchButton = createSearchButton(panel);
        JButton resetButton = createResetButton(panel);
        JPanel searchPanel = createSearchPanel(label, searchButton, resetButton);

        setLayout(new BorderLayout());
        add(searchPanel, BorderLayout.NORTH);

    }

    private JButton createResetButton(final DBMetadataTreeBrowserPanel panel) {
        JButton resetButton = new JButton("Reset");
        resetButton.setToolTipText("Reset search results");
        resetButton.addActionListener(e -> doReset(panel));
        return resetButton;
    }

    private JButton createSearchButton(final DBMetadataTreeBrowserPanel panel) {
        JButton searchButton = new JButton("Search");
        searchButton.setToolTipText("Apply search");
        searchButton.addActionListener(e -> doSearch(panel));
        return searchButton;
    }

    private JPanel createSearchPanel(final JLabel label, final JButton searchButton, final JButton resetButton) {

        JPanel panelForm = new JPanel(new GridBagLayout());
        panelForm.setBorder(new EmptyBorder(5, 5, 5, 10));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 3, 0, 3);
        gbc.gridx = 0;
        gbc.gridy = 0;
        panelForm.add(label, gbc);

        gbc.gridx++;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        panelForm.add(m_keyword, gbc);

        gbc.gridx++;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        panelForm.add(m_dropDownList, gbc);

        gbc.gridx++;
        panelForm.add(searchButton, gbc);

        gbc.gridx++;
        panelForm.add(resetButton);
        return panelForm;
    }

    /**
     * Reset the tree browser and the search box.
     *
     * @param panel the tree browser
     */
    private void doReset(final DBMetadataTreeBrowserPanel panel) {
        panel.updateTreeFilter(null);
        m_keyword.setText("");
    }

    /**
     * Execute the search filter. At the end the tree browser should be updated.
     *
     * @param panel the tree browser
     */
    private void doSearch(final DBMetadataTreeBrowserPanel panel) {
        if (!m_keyword.getText().isEmpty()) {
            SearchFilter filter = null;
            Pattern regex = Pattern.compile("^.*(" + Pattern.quote(m_keyword.getText()) + ").*$",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
            switch (m_dropDownList.getSelectedIndex()) {
                case 0:
                    filter = new DefaultSearchFilter(regex);
                    break;
                case 1:
                    filter = new SchemaSearchFilter(regex);
                    break;
                case 2:
                    filter = new TableSearchFilter(regex, 0);
                    break;
                case 3:
                    filter = new TableSearchFilter(regex, 1);
                    break;
                default:
                    break;
            }
            panel.updateTreeFilter(filter);
        } else {
            doReset(panel);
        }
    }
}
