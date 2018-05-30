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
 *   May 16, 2018 (Viktor_Buria): created
 */
package org.knime.database.node.connector.generic;

import static org.knime.database.node.connector.DBConnectorUIHelper.INSETS_FIELD;
import static org.knime.database.node.connector.DBConnectorUIHelper.INSETS_LABEL;
import static org.knime.database.node.util.SwingHelper.actionListener;
import static org.knime.database.node.util.SwingHelper.selectFirstItem;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.util.List;
import java.util.ListIterator;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.util.StringHistory;
import org.knime.database.node.connector.ConfigurationPanel;
import org.knime.database.node.connector.DBConnectorUIHelper;

/**
 * A dialog panel to change {@linkplain DBConnectorSettings connection settings} for the <em>generic database connector
 * node</em>.
 *
 * @author Viktor Buria
 */
public class ConnectionPanel extends ConfigurationPanel<DBConnectorSettings> {

    private static final long serialVersionUID = -3201985722005208948L;

    private static final String MESSAGE_MISSING_DATABASE_URL = "Please provide a Database URL.";

    /** Keeps the history of all database URLs. */
    private static final StringHistory DATABASE_URLS =
        StringHistory.getInstance(DBConnectorNodeDialog.class.getName() + "_urls");

    private final JComboBox<String> m_dbUrl = new JComboBox<>();

    /**
     * Constructs a {@link ConnectionPanel} object.
     */
    public ConnectionPanel() {
        super(" Connection ", DBConnectorUIHelper::getDBTypes, DBConnectorUIHelper::getDBDialects,
            DBConnectorUIHelper::getDBDrivers);

        addUrlToConnectionPanel();

        registerConnectionTabListeners();
    }

    private void addUrlToConnectionPanel() {
        final GridBagConstraints gbc = getGridBagConstraints();
        // line: Database URL
        final JLabel dbUrlLabel = new JLabel("Database URL:", SwingConstants.LEFT);
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.ipadx = 0;
        gbc.weightx = 0;
        gbc.insets = INSETS_LABEL;
        add(dbUrlLabel, gbc);
        gbc.gridwidth = 1;
        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.insets = INSETS_FIELD;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        m_dbUrl.setPreferredSize(new Dimension(200, m_dbUrl.getPreferredSize().height));
        m_dbUrl.setEditable(true);
        add(m_dbUrl, gbc);
    }

    //********************** Action Listeners **********************

    private void registerConnectionTabListeners() {
        addDriverActionListener(actionListener(this::refreshDBUrls));
    }

    private void refreshDBUrls() {
        final List<String> urlTemplates = getDriver().getUrlTemplates();
        // Add URL templates in a reverse order to the URL history
        for (final ListIterator<String> iterator = urlTemplates.listIterator(urlTemplates.size()); iterator
            .hasPrevious();) {
            DATABASE_URLS.add(iterator.previous());
        }
        m_dbUrl.setModel(new DefaultComboBoxModel<>(DATABASE_URLS.getHistory()));
        selectFirstItem(m_dbUrl);
    }

    //********************** Save / Load Settings **********************

    @Override
    public void saveSettingsTo(final DBConnectorSettings settings) throws InvalidSettingsException {
        final String url = (String)m_dbUrl.getEditor().getItem();
        if (StringUtils.isBlank(url)) {
            throw new InvalidSettingsException(MESSAGE_MISSING_DATABASE_URL);
        }
        settings.setDBUrl(url);
        DATABASE_URLS.add(url);

        super.saveSettingsTo(settings);
    }

    @Override
    public void loadSettingsFrom(final DBConnectorSettings settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        super.loadSettingsFrom(settings, specs);

        // DB URLs
        final String url = settings.getDBUrl();
        if (StringUtils.isNotBlank(url)) {
            DATABASE_URLS.add(url);
            m_dbUrl.setModel(new DefaultComboBoxModel<>(DATABASE_URLS.getHistory()));
            m_dbUrl.setSelectedItem(url);
        }
    }

}
