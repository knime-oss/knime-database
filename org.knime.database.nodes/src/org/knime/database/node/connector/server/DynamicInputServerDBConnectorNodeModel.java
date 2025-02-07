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

package org.knime.database.node.connector.server;

import java.util.List;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.ArrayUtils;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.node.connector.DBSessionSettings;

/**
 * The abstract model class for the server-based database connector nodes that have a dynamic input port for
 * authentication information such as Microsoft Authentication.
 *
 * @param <PO> the {@link PortObject} class of the input connection
 * @param <POS> the {@link PortObjectSpec} class of the input connection
 * @param <S> the type of server-based database connector node {@linkplain ServerDBConnectorSettings settings}
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.5
 */
public abstract class DynamicInputServerDBConnectorNodeModel<POS extends PortObjectSpec, PO extends PortObject,
    S extends ServerDBConnectorSettings> extends ServerDBConnectorNodeModel<S> {

    private final boolean m_hasInputPort;

    /**
     * Creates a {@link DynamicInputServerDBConnectorNodeModel} object.
     *
     * @param portsConfiguration {@link PortsConfiguration} with the input port info. Can be <code>null</code>.
     * @param settings the server-based database connector {@linkplain ServerDBConnectorSettings settings}
     */
    protected DynamicInputServerDBConnectorNodeModel(final PortsConfiguration portsConfiguration, final S settings) {
        super(settings, getInputPorts(portsConfiguration));
        m_hasInputPort = ArrayUtils.isNotEmpty(getInputPorts(portsConfiguration));
    }

    private static PortType[] getInputPorts(final PortsConfiguration portsConfiguration) {
        if (portsConfiguration != null) {
            return portsConfiguration.getInputPorts();
        }
        return new PortType[0];
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        if (m_hasInputPort) {
            @SuppressWarnings("unchecked")
            final POS in = (POS)inSpecs[0];
            checkInputConnection(in);
        }
        return super.configure(inSpecs);
    }

    /**
     * Gets called whenever a dynamic input port is configured.
     *
     * @param in the input connection or <code>null</code> if not connected
     * @throws InvalidSettingsException if the input connection is not compatible
     */
    protected void checkInputConnection(final POS in) throws InvalidSettingsException {
        if (in == null) {
            throw new InvalidSettingsException("No input connection available");
        }
    }

    @Override
    protected DBConnectionController createConnectionController(final NodeSettingsRO internalSettings)
        throws InvalidSettingsException {
        if (m_hasInputPort) {
            return createConnectionControllerWithInput(internalSettings);
        }
        return super.createConnectionController(internalSettings);
    }

    /**
     * Creates a {@linkplain DBConnectionController} from the given {@link NodeSettingsRO internal node settings}
     * if an input connection was available.
     *
     * @param internalSettings the internal settings with data for the connection controller to create.
     * @return a {@link DBConnectionController} object.
     * @throws InvalidSettingsException if the settings are not valid.
     * @see #createConnectionController(NodeSettingsRO)
     */
    protected abstract DBConnectionController createConnectionControllerWithInput(NodeSettingsRO internalSettings)
            throws InvalidSettingsException;

    @SuppressWarnings("unchecked")
    @Override
    protected DBConnectionController createConnectionController(final List<PortObject> inObjects,
        final S sessionSettings, final ExecutionMonitor monitor) throws InvalidSettingsException {
        if (CollectionUtils.isNotEmpty(inObjects)) {
            return createConnectionController((PO) inObjects.get(0), sessionSettings, monitor);
        }
        //if no input connection is available use the default controller
        return createConnectionController(sessionSettings);
    }

    /**
     * Creates a {@linkplain DBConnectionController} from the given arguments. This method is only called if an
     * input connection is available.
     *
     * @param input the input connection.
     * @param sessionSettings the {@link DBSessionSettings} with data for the connection controller to be created.
     * @return a {@link DBConnectionController} object.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @throws InvalidSettingsException if the settings are not valid.
     * @see #createConnectionController(List, ServerDBConnectorSettings, ExecutionMonitor)
     */
    protected abstract DBConnectionController createConnectionController(PO input, S sessionSettings,
        ExecutionMonitor monitor) throws InvalidSettingsException;
}
