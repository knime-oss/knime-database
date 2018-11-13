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
 *   May 25, 2018 (Noemi_Balassa): created
 */
package org.knime.node.datatype.mapping;

import static java.util.Objects.requireNonNull;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.config.Config;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.datatype.mapping.DataTypeMappingService;

/**
 * Model for data type mapping settings.
 *
 * @param <X> the type whose instances describe the external data types.
 * @author Noemi Balassa
 */
public abstract class SettingsModelDataTypeMapping<X> extends SettingsModel {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(SettingsModelDataTypeMapping.class);

    private final String m_configName;

    private final String m_externalTypeColumnName;

    private final DataTypeMappingDirection m_mappingDirection;

    // Caching the resolved configuration could be done.
    //private DataTypeMappingConfiguration<X> m_dataTypeMappingConfiguration;

    private DataTypeMappingConfigurationData m_dataTypeMappingConfigurationData;

    /**
     * Constructs a {@link SettingsModelDataTypeMapping}.
     *
     * @param configName the identifier of the model's {@link Config} in node settings objects.
     * @param externalTypeColumnName the name of the column that contains the external types.
     * @param mappingDirection the direction of the data type mapping.
     */
    protected SettingsModelDataTypeMapping(final String configName, final String externalTypeColumnName,
        final DataTypeMappingDirection mappingDirection) {
        if (StringUtils.isBlank(requireNonNull(configName, "configName"))) {
            throw new IllegalArgumentException("configName must not be blank.");
        }
        m_configName = configName;
        if (StringUtils.isBlank(requireNonNull(externalTypeColumnName, "externalTypeColumnName"))) {
            throw new IllegalArgumentException("externalTypeColumnName must not be blank.");
        }
        m_externalTypeColumnName = externalTypeColumnName;
        m_mappingDirection = requireNonNull(mappingDirection, "mappingDirection");
    }

    /**
     * Constructs a {@link SettingsModelDataTypeMapping} based on an existing instance.
     *
     * @param original the {@link SettingsModelDataTypeMapping} to copy.
     */
    protected SettingsModelDataTypeMapping(final SettingsModelDataTypeMapping<X> original) {
        m_configName = original.m_configName;
        m_externalTypeColumnName = original.m_externalTypeColumnName;
        m_mappingDirection = original.m_mappingDirection;
    }

    /**
     * Gets the configuration that contains the data type mapping rules.
     *
     * @param mappingService the data type mapping service to use for resolving the mapping rules.
     * @return a {@link DataTypeMappingConfiguration} object.
     * @throws InvalidSettingsException if the data type mapping configuration data cannot be loaded.
     * @throws NullPointerException if {@code mappingService} is {@code null}.
     */
    public DataTypeMappingConfiguration<X> getDataTypeMappingConfiguration(
        final DataTypeMappingService<X, ?, ?> mappingService) throws InvalidSettingsException {
        requireNonNull(mappingService, "mappingService");
        return getDataTypeMappingConfigurationData().resolve(mappingService, m_mappingDirection);
    }

    /**
     * Gets the unresolved data type mapping configuration data.
     *
     * @return a {@link DataTypeMappingConfigurationData} object.
     */
    public DataTypeMappingConfigurationData getDataTypeMappingConfigurationData() {
        DataTypeMappingConfigurationData dataTypeMappingConfigurationData = m_dataTypeMappingConfigurationData;
        if (dataTypeMappingConfigurationData == null) {
            dataTypeMappingConfigurationData = DataTypeMappingConfigurationData.empty();
            setDataTypeMappingConfigurationData(dataTypeMappingConfigurationData);
        }
        return dataTypeMappingConfigurationData;
    }

    /**
     * Gets the direction of the data type mapping.
     *
     * @return the direction of the data type mapping.
     */
    public final DataTypeMappingDirection getDataTypeMappingDirection() {
        return m_mappingDirection;
    }

    /**
     * Sets the configuration that contains the data type mapping rules.
     *
     * @param dataTypeMappingConfiguration the {@link DataTypeMappingConfiguration} object to set.
     */
    public void setDataTypeMappingConfiguration(final DataTypeMappingConfiguration<X> dataTypeMappingConfiguration) {
        setDataTypeMappingConfigurationData(dataTypeMappingConfiguration == null ? null
            : DataTypeMappingConfigurationData.from(dataTypeMappingConfiguration));
    }

    /**
     * Sets the unresolved data type mapping configuration data.
     *
     * @param dataTypeMappingConfigurationData the {@link DataTypeMappingConfigurationData} object to set.
     */
    public void
        setDataTypeMappingConfigurationData(final DataTypeMappingConfigurationData dataTypeMappingConfigurationData) {
        m_dataTypeMappingConfigurationData = dataTypeMappingConfigurationData;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " ('" + m_configName + "')";
    }

    @Override
    protected String getConfigName() {
        return m_configName;
    }

    /**
     * Gets the name of the column that contains the external types.
     *
     * @return the name of the column that contains the external types.
     */
    protected String getExternalTypeColumnName() {
        return m_externalTypeColumnName;
    }

    @Override
    protected String getModelTypeID() {
        return "SMID_dataTypeMapping";
    }

    @Override
    protected void loadSettingsForDialog(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        try {
            final String configName = m_configName;
            setDataTypeMappingConfigurationData(settings.containsKey(configName)
                ? DataTypeMappingConfigurationData.from(settings.getNodeSettings(configName))
                // No mapping configuration
                : null);
        } catch (final InvalidSettingsException exception) {
            throw new NotConfigurableException(exception.getMessage());
        }
    }

    @Override
    protected void loadSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        setDataTypeMappingConfigurationData(
            DataTypeMappingConfigurationData.from(settings.getNodeSettings(m_configName)));
    }

    @Override
    protected void saveSettingsForDialog(final NodeSettingsWO settings) throws InvalidSettingsException {
        saveSettingsForModel(settings);
    }

    @Override
    protected void saveSettingsForModel(final NodeSettingsWO settings) {
        final DataTypeMappingConfigurationData dataTypeMappingConfigurationData = getDataTypeMappingConfigurationData();
        final NodeSettingsWO mappingSettings = settings.addNodeSettings(m_configName);
        dataTypeMappingConfigurationData.copyTo(mappingSettings);
    }

    @Override
    protected void validateSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        // No extra validation for now.
    }

}
