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
import java.util.Objects;
import java.util.Optional;

import org.knime.core.data.convert.map.Destination;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.config.Config;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.datatype.mapping.DataTypeMappingRegistry;
import org.knime.node.datatype.mapping.SettingsModelDataTypeMapping;

/**
 * Model for database data type mapping settings.
 *
 * @author Noemi Balassa
 */
public class SettingsModelDatabaseDataTypeMapping extends SettingsModelDataTypeMapping<SQLType> {

    /**
     *
     */
    private static final String DB_TYPE = "DBType";

    /**
     *
     */
    private static final String TYPE_SETTINGS = "Type settings";

    /**
     *
     */
    private static final String DB_SETTINGS = "DB settings";

    private static final String COLUMN_NAME_EXTERNAL_TYPE = "Database Type";

    private DBType m_dbType;

    /**
     * Constructs a {@link SettingsModelDatabaseDataTypeMapping}.
     *
     * @param configName the identifier of the model's {@link Config} in node settings objects.
     * @param mappingDirection the direction of the data type mapping.
     */
    public SettingsModelDatabaseDataTypeMapping(final String configName,
        final DataTypeMappingDirection mappingDirection) {
        super(configName, COLUMN_NAME_EXTERNAL_TYPE, mappingDirection);
    }

    private SettingsModelDatabaseDataTypeMapping(final SettingsModelDatabaseDataTypeMapping original) {
        super(original);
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
        NodeSettingsRO nodeSettings;
        try {
            nodeSettings = settings.getNodeSettings(DB_SETTINGS);
            Optional<DBType> dbType = DBTypeRegistry.getInstance().getRegisteredDBType(nodeSettings.getString(DB_TYPE, null));
            m_dbType = dbType.orElseGet(null);
            final NodeSettingsRO typeSettings = settings.getNodeSettings(TYPE_SETTINGS);
            super.loadSettingsForDialog(typeSettings, specs);
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage(), e);
        }
    }

    @Override
    protected void loadSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        final NodeSettingsRO nodeSettings = settings.getNodeSettings(DB_SETTINGS);
        Optional<DBType> dbType = DBTypeRegistry.getInstance().getRegisteredDBType(nodeSettings.getString(DB_TYPE, null));
        m_dbType = dbType.orElseGet(null);
        final NodeSettingsRO typeSettings = settings.getNodeSettings(TYPE_SETTINGS);
        super.loadSettingsForModel(typeSettings);
    }

    @Override
    protected void saveSettingsForDialog(final NodeSettingsWO settings) throws InvalidSettingsException {
        saveSettingsForModel(settings);
    }

    @Override
    protected void saveSettingsForModel(final NodeSettingsWO settings) {
        final NodeSettingsWO dbSettings = settings.addNodeSettings(DB_SETTINGS);
        if (m_dbType != null) {
            dbSettings.addString(DB_TYPE, m_dbType.getId());
        }
        final NodeSettingsWO typeSettings = settings.addNodeSettings(TYPE_SETTINGS);
        super.saveSettingsTo(typeSettings);
    }

    // D is present only for supporting the use of a type variable that refers to the real type across statements.
    @SuppressWarnings("unchecked")
    @Override
    protected <D extends Destination<SQLType>> DataTypeMappingRegistry<SQLType, ?, D> getDataTypeMappingRegistry() {
//        m_dbType;
        return (DataTypeMappingRegistry<SQLType, ?, D>)DBTypeMappingRegistry.getInstance();
    }

}
