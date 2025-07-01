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
 *   Feb 18, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector.generic;

import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_IS_NOT_SELECTED;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_NONE_REGISTERED;

import java.io.Serializable;
import java.sql.SQLType;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.workflow.CredentialsProvider;
import org.knime.core.webui.node.dialog.defaultdialog.setting.credentials.AuthenticationSettings;
import org.knime.core.webui.node.impl.WebUINodeConfiguration;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.DBTypes;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.Attribute.InvalidValueAction;
import org.knime.database.attribute.EditableAttribute;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.connection.UserDBConnectionController;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.node.connector.AbstractDBConnectorNodeModel2;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils;
import org.knime.database.node.connector.component.DBConnectorNodeJDBCParameter;
import org.knime.database.node.webui.typemapping.DBTypeMappingUtils;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Node model for the "DB Connector" node.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
final class DBConnectorNodeModel2 extends AbstractDBConnectorNodeModel2<DBConnectorNodeSettings> {

    protected DBConnectorNodeModel2(final WebUINodeConfiguration configuration) {
        super(configuration, DBConnectorNodeSettings.class);
    }

    @Override
    protected Map<String, Serializable> getAttributeValues(final DBConnectorNodeSettings modelSettings) {
        final var values = new HashMap<String, Serializable>();
        final var attributes = DBConnectorNodeSettingsUtils
            .loadAttributes(DBTypeRegistry.getInstance().getRegisteredDBType(modelSettings.m_dbType).get(),
                modelSettings.m_dbDialect, modelSettings.m_dbDriver, modelSettings.m_useLatestDriver)
            .stream().collect(Collectors.toMap(Attribute::getId, Function.identity(),
                (oldValue, newValue) -> oldValue == null ? newValue : oldValue));
        updateAttributesFromSettings(attributes, modelSettings);
        attributes.entrySet().stream().map(entry -> entry.getValue())
            .forEach(attr -> values.put(attr.getId(), attr.getValue()));

        values.put(DBConnectorNodeSettingsUtils.ID_JDBC_PROPERTIES_ATTRIBUTE,
            getJDBCProperties(modelSettings.m_jdbcParameters));
        return values;
    }

    @SuppressWarnings("unchecked")
    private void updateAttributesFromSettings(final Map<String, Attribute<? extends Serializable>> attributes,
        final DBConnectorNodeSettings modelSettings) {
        final var values = modelSettings.m_additionalSettings.m_attributes.entrySet().stream()
            .collect(Collectors.toMap(Map.Entry::getKey, entry -> (Serializable)entry.getValue()));
        attributes.entrySet().forEach(entry -> {
            if (entry.getValue().isEditable() && values.containsKey(entry.getKey())) {
                ((EditableAttribute<Serializable>)entry.getValue()).setValue(values.get(entry.getKey()),
                    InvalidValueAction.THROW_EXCEPTION);
            }
        });
    }

    @Override
    protected DBConnectionController createConnectionController(final DBConnectorNodeSettings modelSettings)
        throws InvalidSettingsException {
        final CredentialsProvider credentialsProvider = getCredentialsProvider();
        final var credentials = modelSettings.m_authentication.getCredentials();
        return new UserDBConnectionController(modelSettings.m_dbUrl,
            getAuthenticationType(modelSettings.m_authentication), credentials.getUsername(), credentials.getPassword(),
            null, credentialsProvider, null); //TODO
    }

    private static AuthenticationType getAuthenticationType(final AuthenticationSettings authSettings) {
        return switch (authSettings.getType()) {
            case KERBEROS -> AuthenticationType.KERBEROS;
            case NONE -> AuthenticationType.NONE;
            case USER_PWD -> AuthenticationType.USER_PWD;
            case USER -> AuthenticationType.USER;
            default -> throw new IllegalArgumentException("Unknown Authentication type");
        };
    }

    @Override
    protected DataTypeMappingConfiguration<SQLType> getMapping(final DBConnectorNodeSettings modelSettings,
        final DataTypeMappingDirection direction) throws InvalidSettingsException {
        final var dbTypes = DBTypes.parseDBTypesString(modelSettings.m_dbType);
        final var dbType = dbTypes.stream().findFirst().orElse(DBType.DEFAULT);
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType);
        if (direction == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
            return DBTypeMappingUtils.createInputMapping( //
                mappingService, //
                modelSettings.m_inputMapping.getByNameSettings(), //
                modelSettings.m_inputMapping.getByTypeSettings() //
            );
        } else {
            return DBTypeMappingUtils.createOutputMapping( //
                mappingService, //
                modelSettings.m_outputMapping.getByNameSettings(), //
                modelSettings.m_outputMapping.getByTypeSettings() //
            );
        }
    }

    @Override
    protected String getDBTypeId(final DBConnectorNodeSettings modelSettings) {
        return modelSettings.m_dbType;
    }

    @Override
    protected String getDriverId(final DBType dbType, final DBConnectorNodeSettings modelSettings)
        throws InvalidSettingsException {
        if (!modelSettings.m_useLatestDriver) {
            if (modelSettings.m_dbDriver == null) {
                throw new InvalidSettingsException(DATABASE_DRIVER_IS_NOT_SELECTED);
            }
            return modelSettings.m_dbDriver;
        }
        final var dbDriver = DBDriverRegistry.getInstance().getLatestDriver(dbType);
        if (dbDriver == null) {
            throw new InvalidSettingsException(String.format(DATABASE_DRIVER_NONE_REGISTERED, dbType.getName()));
        }
        return dbDriver.getDriverDefinition().getId();
    }

    @Override
    protected String getDialectId(final DBConnectorNodeSettings modelSettings) {
        return modelSettings.m_dbDialect;
    }

    @Override
    protected void validateSessionInfoSettings(final DBConnectorNodeSettings modelSettings)
        throws InvalidSettingsException {
        //No extra validation
    }

    @Override
    protected DBConnectorNodeJDBCParameter[] getJDBCParameters(final DBConnectorNodeSettings modelSettings) {
        return modelSettings.m_jdbcParameters;
    }
}
