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

    private static final int ALL = 0;

    private static final int SCHEMA = 1;

    private static final int TABLE = 2;

    private static final int VIEW = 3;

    private final JTextField m_keyword = new JTextField(10);

    private final JComboBox<String> m_dropDownList = new JComboBox<>(FILTER_OPTION);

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

        m_dropDownList.setSelectedIndex(0);
        m_dropDownList.setToolTipText("Specify what to search");

        m_keyword.setToolTipText("Search using a keyword");
        m_keyword.addActionListener(e -> doSearch(metadataBrowser));

        final JButton searchButton = createSearchButton(metadataBrowser);
        final JButton resetButton = createResetButton(metadataBrowser);

        final JLabel searchLabel = (labelText != null) ? new JLabel(labelText) : null;
        final JPanel searchPanel = createSearchPanel(searchLabel, searchButton, resetButton);

        setLayout(new BorderLayout());
        add(searchPanel, BorderLayout.NORTH);

    }

    private JButton createResetButton(final DBMetadataBrowser metadataBrowser) {
        final JButton resetButton = new JButton("Reset");
        resetButton.setToolTipText("Reset search results");
        resetButton.addActionListener(e -> doReset(metadataBrowser));
        return resetButton;
    }

    private JButton createSearchButton(final DBMetadataBrowser metadataBrowser) {
        final JButton searchButton = new JButton("Search");
        searchButton.setToolTipText("Apply search");
        searchButton.addActionListener(e -> doSearch(metadataBrowser));
        return searchButton;
    }

    private JPanel createSearchPanel(final JLabel label, final JButton searchButton, final JButton resetButton) {

        final JPanel panelForm = new JPanel(new GridBagLayout());
        panelForm.setBorder(new EmptyBorder(5, 5, 5, 10));

        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 3, 0, 3);
        gbc.gridx = -1;
        gbc.gridy = 0;

        if (label != null) {
            gbc.gridx++;
            panelForm.add(label, gbc);
        }

        gbc.gridx++;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        panelForm.add(m_keyword, gbc);

        //TODO: Filter by database object was disabled. The source code should be cleaned up letter.
        //gbc.gridx++;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        //panelForm.add(m_dropDownList, gbc);

        gbc.gridx++;
        panelForm.add(searchButton, gbc);

        gbc.gridx++;
        panelForm.add(resetButton);
        return panelForm;
    }

    private void doReset(final DBMetadataBrowser metadataBrowser) {
        metadataBrowser.updateTreeFilter(null);
        m_keyword.setText("");
    }

    private void doSearch(final DBMetadataBrowser metadataBrowser) {
        if (!m_keyword.getText().isEmpty()) {
            SearchFilter filter = null;
            final Pattern regex = Pattern.compile("^.*(" + Pattern.quote(m_keyword.getText()) + ").*$",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
            switch (m_dropDownList.getSelectedIndex()) {
                case ALL:
                    filter = new DefaultSearchFilter(regex);
                    break;
                case SCHEMA:
                    filter = new SchemaSearchFilter(regex);
                    break;
                case TABLE:
                    filter = new TableSearchFilter(regex, TableSearchFilter.TABLE_ONLY);
                    break;
                case VIEW:
                    filter = new TableSearchFilter(regex, TableSearchFilter.VIEW_ONLY);
                    break;
                default:
                    break;
            }
            metadataBrowser.updateTreeFilter(filter);
        } else {
            doReset(metadataBrowser);
        }
    }
}
