/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.node.connector.file;

import static org.knime.database.node.connector.DBConnectorUIHelper.INSETS_PANEL;

import java.awt.GridBagConstraints;

import javax.swing.Box;
import javax.swing.JPanel;

import org.knime.core.node.FlowVariableModel;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.node.connector.AbstractDBConnectorNodeDialog;
import org.knime.database.node.connector.ConfigurationPanel;

/**
 * An abstract node dialog to change the <em>file-based database connector node</em> {@linkplain FileDBConnectorSettings
 * settings}.
 *
 * @param <S> the type of the file-based database {@linkplain FileDBConnectorSettings connector settings}
 * @author Viktor Buria
 */
public abstract class FileDBConnectorNodeDialog<S extends FileDBConnectorSettings>
    extends AbstractDBConnectorNodeDialog<S> {

    private final DatabaseFileLocationPanel<S> m_locationPanel;

    /**
     * Constructs a {@link FileDBConnectorNodeDialog}.
     *
     * @param settings the connector settings
     * @param configurationPanel the {@linkplain ConfigurationPanel configuration panel}
     * @param locationPanel the {@linkplain DatabaseFileLocationPanel database file location panel}
     * @param invokeInitializeSettingsPanel whether constructor should invoke {@link #initializeConnectionSettingsPanel}
     * @since 5.1
     */
    protected FileDBConnectorNodeDialog(final S settings, final ConfigurationPanel<S> configurationPanel,
        final DatabaseFileLocationPanel<S> locationPanel, final boolean invokeInitializeSettingsPanel) {
        super(settings, configurationPanel);

        m_locationPanel = locationPanel;
        final String[] pathModelKey = new String[]{getSettings().getConfigName(), FileDBConnectorSettings.KEY_DB_PATH};
        final FlowVariableModel pathModel = createFlowVariableModel(pathModelKey, FlowVariable.Type.STRING);
        m_locationPanel.initialize(pathModel);
        if (invokeInitializeSettingsPanel) {
            initializeConnectionSettingsPanel();
        }
    }

    //********************** Connection Settings Tab **********************

    /**
     * Initializes the panel of the <em>Connection Settings</em> tab.
     */
    protected void initializeConnectionSettingsPanel() {
        final JPanel panel = getConnectionSettingsPanel();
        final GridBagConstraints gbc = new GridBagConstraints();
        // connection
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = INSETS_PANEL;
        panel.add(getConfigurationPanel(), gbc);
        // location
        gbc.gridy++;
        panel.add(m_locationPanel, gbc);
        //add resizeable box to move components to top
        gbc.gridy++;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        panel.add(Box.createVerticalBox(), gbc);
    }

    /**
     * Gets the panel of the file location.
     *
     * @return the file location {@linkplain JPanel panel} for a dialog.
     * @since 5.1
     */
    protected JPanel getFileLocationPanel() {
        return m_locationPanel;
    }

    //********************** Save / Load Settings **********************

    @Override
    protected void updateComponents(final S settings, final PortObjectSpec[] specs) throws NotConfigurableException {
        super.updateComponents(settings, specs);
        m_locationPanel.updateComponent(getSettings(), specs);
    }

    @Override
    protected void updateSettings(final S settings) throws InvalidSettingsException {
        super.updateSettings(settings);
        m_locationPanel.updateSettings(settings);
    }

}
