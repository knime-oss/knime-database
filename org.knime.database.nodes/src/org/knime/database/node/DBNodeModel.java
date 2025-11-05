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

package org.knime.database.node;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.Map;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortType;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.ICredentials;
import org.knime.core.node.workflow.VariableType;
import org.knime.database.VariableContext;

/**
 * Abstract class that all database nodes should extend.
 *
 * @author Tobias Koetter, KNIME
 * @since 4.3
 */
public abstract class DBNodeModel extends NodeModel {

    private final class NodeModelVariableContext implements VariableContext {

        @Override
        public ICredentials getCredentials(final String id) {
            return getCredentialsProvider().get(id);
        }

        @Override
        public Collection<String> getCredentialsIds() {
            return getCredentialsProvider().listNames();
        }

        @Override
        @Deprecated
        public Map<String, FlowVariable> getInputFlowVariables() {
            return getAvailableInputFlowVariables();
        }

        @Override
        public Map<String, FlowVariable> getInputFlowVariables(final VariableType<?>[] types) {
            return getAvailableFlowVariables(types);
        }

    }

    private final VariableContext m_variableContext = new NodeModelVariableContext();

    /**
     * Constructs a {@link DBNodeModel} model.
     *
     * @param inPortTypes an array of non-null in-port types
     * @param outPortTypes an array of non-null out-port types
     * @see NodeModel
     */
    protected DBNodeModel(final PortType[] inPortTypes, final PortType[] outPortTypes) {
        super(inPortTypes, outPortTypes);
    }

    /**
     * Gets a variable context for this node model.
     *
     * @return a {@link VariableContext} object.
     */
    protected VariableContext getVariableContext() {
        return m_variableContext;
    }

    @Override
    protected final void loadInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        loadAdditionalInternals(nodeInternDir, exec);
    }

    /**
     * Loads the additional settings.
     *
     * @param nodeInternDir {@link File} to load internal information
     * @param exec {@link ExecutionMonitor} to provide progress
     * @throws IOException if an exception occurs
     * @throws CanceledExecutionException if the operation was canceled by the user
     * @see #loadInternals(File, ExecutionMonitor)
     * @see #saveAdditionalInternals(File, ExecutionMonitor)
     */
    protected void loadAdditionalInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        //overwrite if you want load node internal state
    }

    @Override
    protected final void saveInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        saveAdditionalInternals(nodeInternDir, exec);
    }

    /**
     * Saves the additional settings.
     *
     * @param nodeInternDir {@link File} to store internal information
     * @param exec {@link ExecutionMonitor} to provide progress
     * @throws IOException if an exception occurs
     * @throws CanceledExecutionException if the operation was canceled by the user
     * @see #saveInternals(File, ExecutionMonitor)
     * @see #loadAdditionalInternals(File, ExecutionMonitor)
     */
    protected void saveAdditionalInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        //overwrite you want to save node internal state
    }

    @Override
    protected final void reset() {
        resetInternal();
    }

    /**
     * To reset internal saved resources.
     *
     * @see #reset()
     */
    protected void resetInternal() {
        //overwrite if necessary
    }

    @Override
    protected final void saveSettingsTo(final NodeSettingsWO settings) {
        saveSettingsToInternal(settings);
    }

    /**
     * Saves the settings to internal.
     *
     * @param settings {@link NodeSettingsWO} to write to
     * @see #saveSettingsTo(NodeSettingsWO)
     */
    protected abstract void saveSettingsToInternal(NodeSettingsWO settings);

    @Override
    protected final void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        validateSettingsInternal(settings);
    }

    /**
     * Validates the settings.
     *
     * @param settings {@link NodeSettingsRO} to read from
     * @throws InvalidSettingsException if the settings are invalid
     * @see #validateSettings(NodeSettingsRO)
     */
    protected abstract void validateSettingsInternal(NodeSettingsRO settings) throws InvalidSettingsException;

    @Override
    protected final void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        loadValidatedSettingsFromInternal(settings);
    }

    /**
     * Loads the validated settings from internal.
     *
     * @param settings {@link NodeSettingsRO} to read from
     * @throws InvalidSettingsException if the settings are invalid
     * @see #loadValidatedSettingsFrom(NodeSettingsRO)
     */
    protected abstract void loadValidatedSettingsFromInternal(NodeSettingsRO settings) throws InvalidSettingsException;

}
