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

package org.knime.database.node.manipulation.binning;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.pmml.PMMLPortObject;
import org.knime.core.webui.node.dialog.defaultdialog.NodeParametersUtil;
import org.knime.node.parameters.NodeParameters;

/**
 * WebUI compatible abstract base class for DB Binner node.
 *
 * @author Paul Baernreuther
 * @param <S> the type of {@link NodeParameters} used for configuration
 */
public abstract class AbstractWebUIDBBinnerNodeModel<S extends NodeParameters> extends AbstractDBBinnerNodeModel {

    private S m_modelSettings;

    private final Class<S> m_modelSettingsClass;

    /**
     * Constructor for AbstractDBBinnerNodeModel.
     *
     * @param inPortTypes the input port types
     * @param outPortTypes the output port types
     * @param modelSettingsClass the class for model settings
     */
    protected AbstractWebUIDBBinnerNodeModel(final PortType[] inPortTypes, final PortType[] outPortTypes,
        final Class<S> modelSettingsClass) {
        super(inPortTypes, outPortTypes);
        m_modelSettingsClass = modelSettingsClass;
    }

    @Override
    protected String[] getIncludeColumns(final DataTableSpec dataTableSpec, final PMMLPortObject pmmlPortObject)
        throws InvalidSettingsException {
        return getIncludeColumns(dataTableSpec, pmmlPortObject, m_modelSettings);
    }

    @Override
    protected final void saveSettingsToInternal(final NodeSettingsWO settings) {
        final var modelSettings =
            m_modelSettings == null ? NodeParametersUtil.createSettings(m_modelSettingsClass) : m_modelSettings;
        NodeParametersUtil.saveSettings(m_modelSettingsClass, modelSettings, settings);
    }

    @Override
    protected final void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        final var modelSettings = NodeParametersUtil.loadSettings(settings, m_modelSettingsClass);
        validateSettingsInternal(modelSettings);
    }

    @Override
    protected final void loadValidatedSettingsFromInternal(final NodeSettingsRO settings)
        throws InvalidSettingsException {
        m_modelSettings = NodeParametersUtil.loadSettings(settings, m_modelSettingsClass);
    }

    @Override
    protected final PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        if (m_modelSettings == null) {
            m_modelSettings = NodeParametersUtil.createSettings(m_modelSettingsClass, inSpecs);
            validateSettingsInternal(m_modelSettings);
        }
        return configure(inSpecs, m_modelSettings);
    }

    @Override
    protected final PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        return execute(inObjects, exec, m_modelSettings);
    }

    /**
     * @param inSpecs the input port specifications
     * @param params the current model settings
     * @return the output port specifications
     * @throws InvalidSettingsException if the configuration is invalid
     * @see NodeModel#configure(PortObjectSpec[])
     */
    protected abstract PortObjectSpec[] configure(PortObjectSpec[] inSpecs, S params) throws InvalidSettingsException;

    /**
     * @param inData the input port objects
     * @param exec the current {@link ExecutionContext}
     * @param params the current model settings
     * @return the output port objects
     * @throws Exception if anything goes wrong during the execution
     * @see NodeModel#execute(PortObject[], ExecutionContext)
     */
    protected abstract PortObject[] execute(PortObject[] inData, ExecutionContext exec, S params) throws Exception;

    /**
     * Validates the given settings.
     *
     * @param params to validate
     * @throws InvalidSettingsException if the settings are invalid
     */
    protected void validateSettingsInternal(final S params) throws InvalidSettingsException {
        params.validate();
    }

    /**
     * Gets the included columns for binning.
     *
     * @param dataTableSpec the {@link DataTableSpec} object
     * @param pmmlPortObject the {@link PMMLPortObject} object
     * @param params the parameters
     * @return the included columns
     * @throws InvalidSettingsException if settings are invalid
     */
    protected abstract String[] getIncludeColumns(DataTableSpec dataTableSpec, PMMLPortObject pmmlPortObject, S params)
        throws InvalidSettingsException;

}
