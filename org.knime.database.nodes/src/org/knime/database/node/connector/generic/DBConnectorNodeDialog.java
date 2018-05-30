/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Dec 31, 2017 (viktor): created
 */
package org.knime.database.node.connector.generic;

import static org.knime.database.node.connector.DBConnectorUIHelper.INSETS_PANEL;
import static org.knime.database.node.util.SwingHelper.actionListener;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;

import javax.swing.JPanel;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.connector.AbstractDBConnectorNodeDialog;
import org.knime.database.node.connector.domain.DBDialectUI;
import org.knime.database.node.connector.domain.DBDriverUI;
import org.knime.database.node.connector.domain.DBTypeUI;

/**
 * A node dialog to change the <em>generic database connector node</em>.
 *
 * @author Viktor Buria
 */
class DBConnectorNodeDialog extends AbstractDBConnectorNodeDialog<DBConnectorSettings> {

    private final ConnectionPanel m_connectionPanel;

    private final SettingsModelAuthentication m_modelAuthentication = getSettings().getAuthenticationModel();

    private final DialogComponentAuthentication m_componentAuthentication =
        new DialogComponentAuthentication(m_modelAuthentication, "Authentication", AuthenticationType.NONE,
            AuthenticationType.USER, AuthenticationType.USER_PWD, AuthenticationType.CREDENTIALS);

    /**
     * Constructs a {@link DBConnectorNodeDialog} object.
     */
    DBConnectorNodeDialog() {
        super(new DBConnectorSettings());

        m_connectionPanel = new ConnectionPanel();

        m_connectionPanel.addDBTypeActionListener(actionListener(this::updateAgentAttributesBinding));
        m_connectionPanel.addDialectActionListener(actionListener(this::updateDialectAttributesBinding));
        m_connectionPanel.addDriverActionListener(actionListener(this::updateDriverAttributesBinding));

        initialize();
    }

    @Override
    protected DBTypeUI getDBType() {
        return m_connectionPanel.getDBType();
    }

    @Override
    protected DBDialectUI getDialect() {
        return m_connectionPanel.getDialect();
    }

    @Override
    protected DBDriverUI getDriver() {
        return m_connectionPanel.getDriver();
    }

    //********************** Connection Settings Tab **********************

    @Override
    protected JPanel createConnectionSettingsTab() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        // first line
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = INSETS_PANEL;
        panel.add(m_connectionPanel, gbc);
        // second line
        gbc.gridy++;
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(m_componentAuthentication.getComponentPanel(), gbc);

        return panel;
    }

    //********************** Save / Load Settings **********************

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_connectionPanel.saveSettingsTo(getSettings());

        m_componentAuthentication.saveSettingsTo(settings);

        super.saveSettingsTo(settings);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        super.loadSettingsFrom(settings, specs);

        m_connectionPanel.loadSettingsFrom(getSettings(), specs);

        m_componentAuthentication.loadSettingsFrom(settings, specs, getCredentialsProvider());
    }

}
