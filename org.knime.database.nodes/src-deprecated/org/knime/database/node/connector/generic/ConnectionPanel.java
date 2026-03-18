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

package org.knime.database.node.connector.generic;

import static org.apache.commons.lang3.StringUtils.isEmpty;
import static org.apache.commons.lang3.StringUtils.trim;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_URL_IS_NOT_DEFINED;
import static org.knime.database.node.connector.DBConnectorUIHelper.INSETS_FIELD;
import static org.knime.database.node.connector.DBConnectorUIHelper.INSETS_LABEL;
import static org.knime.database.node.util.swing.SwingHelper.actionListener;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.util.Arrays;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.util.StringHistoryPanel;
import org.knime.database.node.connector.ConfigurationPanel;
import org.knime.database.node.connector.DBConnectorUIHelper;
import org.knime.database.node.connector.domain.DBDriverUI;
import org.knime.database.node.connector.domain.DBTypeUI;
import org.knime.database.node.util.HistoryPanelHelper;

/**
 * A dialog panel to change connection settings for the <em>generic database connector node</em>.
 *
 * @deprecated This class is deprecated.
 * @author Viktor Buria
 */
@Deprecated
public class ConnectionPanel extends ConfigurationPanel<DBConnectorSettings> {

    private static final long serialVersionUID = -3201985722005208948L;

    private static final String TITLE = " Connection ";

    /**
     * An editable drop-down list for entering the database URLs.
     */
    private final StringHistoryPanel m_dbUrl;

    /**
     * Constructs a {@link ConnectionPanel} object.
     *
     * @param historyPrefix the prefix for the history record IDs
     */
    public ConnectionPanel(final String historyPrefix) {
        super(TITLE, DBConnectorUIHelper::getDBTypes, DBConnectorUIHelper::getDBDialects,
            ConnectionPanel::getAllowedDrivers);

        m_dbUrl = new StringHistoryPanel(historyPrefix + "_url");

        addUrlToConnectionPanel();

        registerConnectionTabListeners();
    }

    /**
     * Helper method that only returns the drivers that should be displayed in the generic DB Connector node.
     * Some driver shouldn't be shown here due to license restrictions e.g. BigQuery.
     *
     * @param dbTypeUI the {@link DBTypeUI}
     * @return all drivers that are allowed to be used in the generic DB Connector node
     */
    private static DBDriverUI[] getAllowedDrivers(final DBTypeUI dbTypeUI) {
        final DBDriverUI[] drivers = DBConnectorUIHelper.getDBDrivers(dbTypeUI);
        return Arrays.stream(drivers).filter(d -> d.getDriver().showInGenericConnector())
            .toArray(DBDriverUI[]::new);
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
        final JPanel urlComboRestrictingPanel = new JPanel(new GridBagLayout()) {
            private static final long serialVersionUID = 4549311993931667367L;

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, super.getMaximumSize().height);
            }

            @Override
            public Dimension getMinimumSize() {
                return new Dimension(0, super.getMinimumSize().height);
            }

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(0, super.getPreferredSize().height);
            }
        };
        final GridBagConstraints urlComboRestrictingConstraints = new GridBagConstraints();
        urlComboRestrictingConstraints.fill = GridBagConstraints.HORIZONTAL;
        urlComboRestrictingConstraints.weightx = 1;
        urlComboRestrictingPanel.add(m_dbUrl.getComboBox(), urlComboRestrictingConstraints);
        add(urlComboRestrictingPanel, gbc);
    }

    //********************** Action Listeners **********************

    private void registerConnectionTabListeners() {
        addDriverActionListener(actionListener(this::refreshDBUrls));
    }

    private void refreshDBUrls() {
        HistoryPanelHelper.setValueToStringHistoryPanel(m_dbUrl, getDriver().getDriver().getURLTemplate());
    }

    //********************** Save / Load Settings **********************

    @Override
    public void updateSettings(final DBConnectorSettings settings) throws InvalidSettingsException {
        super.updateSettings(settings);
        final String url = trim(m_dbUrl.getSelectedString());
        if (isEmpty(url)) {
            throw new InvalidSettingsException(DATABASE_URL_IS_NOT_DEFINED);
        }
        settings.setDBUrl(url);
    }

    @Override
    public void updateComponent(final DBConnectorSettings settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        super.updateComponent(settings, specs);
        final String url = settings.getDBUrl();
        if (url != null) {
            HistoryPanelHelper.setValueToStringHistoryPanel(m_dbUrl, url);
        }
    }

}
