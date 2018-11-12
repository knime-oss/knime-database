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
 *   Jun 22, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.datatype.mapping;

import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.config.Config;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.datatype.mapping.DataTypeMappingService;
import org.knime.node.datatype.mapping.SettingsModelDataTypeMapping;

/**
 * Model for database data type mapping settings.
 *
 * @author Noemi Balassa
 */
public class SettingsModelDatabaseDataTypeMapping extends SettingsModelDataTypeMapping<SQLType> {

    private static final String DB_TYPE = "DBType";

    private static final String DB_SETTINGS = "DB settings";

    private static final String COLUMN_NAME_EXTERNAL_TYPE = "Database Type";

    private DBType m_dbType;

    private final String m_confKey;

    /**
     * Constructs a {@link SettingsModelDatabaseDataTypeMapping}.
     *
     * @param configName the identifier of the model's {@link Config} in node settings objects.
     * @param mappingDirection the direction of the data type mapping.
     */
    public SettingsModelDatabaseDataTypeMapping(final String configName,
        final DataTypeMappingDirection mappingDirection) {
        this(configName, mappingDirection, null, false);
    }

    /**
     * Constructs a {@link SettingsModelDatabaseDataTypeMapping}.
     *
     * @param configName the identifier of the model's {@link Config} in node settings objects.
     * @param mappingDirection the direction of the data type mapping.
     * @param newNode new typemapping node
     */
    public SettingsModelDatabaseDataTypeMapping(final String configName,
        final DataTypeMappingDirection mappingDirection, final boolean newNode) {
        this(configName, mappingDirection, null, newNode);
    }

    /**
     * Constructs a {@link SettingsModelDatabaseDataTypeMapping}.
     *
     * @param configName the identifier of the model's {@link Config} in node settings objects.
     * @param mappingDirection the direction of the data type mapping.
     * @param dbType {@link DBType} or <code>null</code>
     * @param newNode new type mapping node
     */
    public SettingsModelDatabaseDataTypeMapping(final String configName,
        final DataTypeMappingDirection mappingDirection, final DBType dbType, final boolean newNode) {
        super(configName, COLUMN_NAME_EXTERNAL_TYPE, mappingDirection, newNode);
        m_confKey = configName + "_" + DB_SETTINGS;
        m_dbType = dbType;
    }

    private SettingsModelDatabaseDataTypeMapping(final SettingsModelDatabaseDataTypeMapping original) {
        super(original);
        m_dbType = original.m_dbType;
        m_confKey = original.m_confKey;
    }

    /**
     * Sets the {@link DBType} to use.
     *
     * @param dbType {@link DBType} to use
     */
    public void setDBType(final DBType dbType) {
        m_dbType = dbType;
    }

    @Override
    protected String convertExternalTypeToString(final SQLType externalType) {
        if (Objects.requireNonNull(externalType, "externalType") instanceof JDBCType) {
            return externalType.getName();
        }
        throw new IllegalArgumentException("externalType must be an instance of " + JDBCType.class.getTypeName());
    }

    @Override
    protected SQLType convertStringToExternalType(final String string) {
        return JDBCType.valueOf(Objects.requireNonNull(string, "string"));
    }

    @Override
    @SuppressWarnings("unchecked") // The type parameter is only on the method.
    protected SettingsModelDatabaseDataTypeMapping createClone() {
        return new SettingsModelDatabaseDataTypeMapping(this);
    }

    @Override
    protected void loadSettingsForDialog(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final NodeSettingsRO nodeSettings;
        try {
            if (settings.containsKey(m_confKey)) {
                nodeSettings = settings.getNodeSettings(m_confKey);
                m_dbType = DBTypeRegistry.getInstance().getRegisteredDBType(nodeSettings.getString(DB_TYPE, null))
                    .orElse(null);
            }
            super.loadSettingsForDialog(settings, specs);
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage(), e);
        }
    }

    @Override
    protected void loadSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        if (settings.containsKey(m_confKey)) {
            final NodeSettingsRO nodeSettings = settings.getNodeSettings(m_confKey);
            m_dbType =
                DBTypeRegistry.getInstance().getRegisteredDBType(nodeSettings.getString(DB_TYPE, null)).orElse(null);
        }
        super.loadSettingsForModel(settings);
    }

    @Override
    protected void saveSettingsForDialog(final NodeSettingsWO settings) throws InvalidSettingsException {
        saveSettingsForModel(settings);
    }

    @Override
    protected void saveSettingsForModel(final NodeSettingsWO settings) {
        if (m_dbType != null) {
            final NodeSettingsWO dbSettings = settings.addNodeSettings(m_confKey);
            dbSettings.addString(DB_TYPE, m_dbType.getId());
        }
        super.saveSettingsForModel(settings);
    }

    // D is present only for supporting the use of a type variable that refers to the real type across statements.
    @SuppressWarnings("unchecked")
    @Override
    public DataTypeMappingService<SQLType, ? extends DBSource, ? extends DBDestination> getDataTypeMappingService() {
        return DBTypeMappingRegistry.getInstance().getDBTypeMapping(m_dbType == null ? DBType.DEFAULT : m_dbType);
    }

    /**
     * Gets the merged user and input configuration.
     *
     * @param inputConfiguration the {@link DataTypeMappingConfiguration} object
     *
     * @return the merged {@link DataTypeMappingConfiguration} object
     * @throws InvalidSettingsException if type mapping directions are different
     */
    public DataTypeMappingConfiguration<SQLType> getMergedConfiguration(
        final DataTypeMappingConfiguration<SQLType> inputConfiguration) throws InvalidSettingsException {

        final DataTypeMappingConfiguration<SQLType> userConfiguration = getDataTypeMappingConfiguration();

        if (inputConfiguration.getDirection() != userConfiguration.getDirection()) {
            throw new InvalidSettingsException("Input type mapping configuration and user configured type "
                + "mapping configuration has different directions");
        }

        final DataTypeMappingConfiguration<SQLType> outputConfiguration =
            userConfiguration.getDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME
                ? getDataTypeMappingService().newEmptyExternalToKnimeMappingConfiguration()
                : getDataTypeMappingService().newEmptyKnimeToExternalMappingConfiguration();

        mergeTypeRulesIntoOutputConfig(inputConfiguration, userConfiguration, outputConfiguration);
        mergeNameRulesIntoOutputConfig(inputConfiguration, userConfiguration, outputConfiguration);
        return outputConfiguration;
    }

    private static void mergeTypeRulesIntoOutputConfig(final DataTypeMappingConfiguration<SQLType> inputConfiguration,
        final DataTypeMappingConfiguration<SQLType> userConfiguration,
        final DataTypeMappingConfiguration<SQLType> outputConfiguration) {
        final List<DataTypeMappingConfiguration<SQLType>.Rule> inputTypeRules = inputConfiguration.getTypeRules();
        final List<DataTypeMappingConfiguration<SQLType>.Rule> userTypeRules = userConfiguration.getTypeRules();

        final List<DataTypeMappingConfiguration<SQLType>.Rule> addedRules = new ArrayList<>();

        for (final DataTypeMappingConfiguration<SQLType>.Rule rule : inputTypeRules) {
            if (userTypeRules.contains(rule)) {
                addTypeRule(outputConfiguration, userTypeRules.get(userTypeRules.indexOf(rule)));
                addedRules.add(rule);
            } else {
                addTypeRule(outputConfiguration, rule);
            }
        }

        for (final DataTypeMappingConfiguration<SQLType>.Rule rule : userTypeRules) {
            if (!addedRules.contains(rule)) {
                addTypeRule(outputConfiguration, rule);
            }
        }
    }

    private static void mergeNameRulesIntoOutputConfig(final DataTypeMappingConfiguration<SQLType> inputConfiguration,
        final DataTypeMappingConfiguration<SQLType> userConfiguration,
        final DataTypeMappingConfiguration<SQLType> outputConfiguration) {
        final List<DataTypeMappingConfiguration<SQLType>.Rule> inputNameRules = inputConfiguration.getNameRules();
        final List<DataTypeMappingConfiguration<SQLType>.Rule> userNameRules = userConfiguration.getNameRules();

        final List<DataTypeMappingConfiguration<SQLType>.Rule> addedRules = new ArrayList<>();

        for (final DataTypeMappingConfiguration<SQLType>.Rule rule : inputNameRules) {
            if (userNameRules.contains(rule)) {
                addNameRule(outputConfiguration, userNameRules.get(userNameRules.indexOf(rule)));
                addedRules.add(rule);
            } else {
                addNameRule(outputConfiguration, rule);
            }
        }

        for (final DataTypeMappingConfiguration<SQLType>.Rule rule : userNameRules) {
            if (!addedRules.contains(rule)) {
                addNameRule(outputConfiguration, rule);
            }
        }
    }

    private static void addNameRule(final DataTypeMappingConfiguration<SQLType> outputConfiguration,
        final DataTypeMappingConfiguration<SQLType>.Rule rule) {

        if (outputConfiguration.getDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
            if (rule.isValid()) {
                outputConfiguration.addRule(rule.getColumnName(), rule.isRegex(), rule.getConverterFactory());
            } else {
                outputConfiguration.addInvalidRule(rule.getColumnName(), rule.isRegex(), rule.getIntermediateType(),
                    rule.getKnimeType());
            }
        } else {
            if (rule.isValid()) {
                outputConfiguration.addRule(rule.getColumnName(), rule.isRegex(), rule.getConsumerFactory());
            } else {
                outputConfiguration.addInvalidRule(rule.getColumnName(), rule.isRegex(), rule.getIntermediateType(),
                    rule.getExternalType());
            }
        }
    }

    private static void addTypeRule(final DataTypeMappingConfiguration<SQLType> outputConfiguration,
        final DataTypeMappingConfiguration<SQLType>.Rule rule) {

        if (outputConfiguration.getDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
            if (rule.isValid()) {
                outputConfiguration.addRule(rule.getProductionPath());
            } else {
                outputConfiguration.addInvalidRule(rule.getExternalType(), rule.getIntermediateType(),
                    rule.getKnimeType());
            }
        } else {
            if (rule.isValid()) {
                outputConfiguration.addRule(rule.getKnimeType(), rule.getConsumptionPath());
            } else {
                outputConfiguration.addInvalidRule(rule.getKnimeType(), rule.getIntermediateType(),
                    rule.getExternalType());
            }
        }
    }

}
