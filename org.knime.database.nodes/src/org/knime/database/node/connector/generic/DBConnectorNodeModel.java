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
 *   Oct 9, 2017 (Tobias): created
 */
package org.knime.database.node.connector.generic;

import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.connection.DBConnectionParameters;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.AbstractDBConnectorNodeModel;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.impl.DefaultDBSessionInformation;

/**
 * DBConnector node's model
 *
 * @author Tobias Koetter
 */
public class DBConnectorNodeModel extends AbstractDBConnectorNodeModel {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBConnectorNodeModel.class);

    /**
     * A configuration name for the Authentication component settings
     */
    public static final String CONFIG_AUTHENTICATION = "authentication";

    private final SettingsModelAuthentication m_modelAuthentication =
        new SettingsModelAuthentication(CONFIG_AUTHENTICATION, AuthenticationType.NONE);

    private final DBSessionSettings m_sessionSettings = new DBSessionSettings();

    /**
     * {@inheritDoc}
     */
    @Override
    protected DBSessionInformation createSessionInfo() throws InvalidSettingsException {
        m_sessionSettings.validate();

        final DBSessionID sessionID = new DBSessionID();
        final String dbTypeId = StringUtils.stripToEmpty(m_sessionSettings.getDBType());
        final Optional<DBType> optionalDBType = DBTypeRegistry.getInstance().getRegisteredDBType(dbTypeId);
        if (!optionalDBType.isPresent()) {
            LOGGER.warnWithFormat("The database type \"%s\" is invalid or not registered. Default is used instead.",
                dbTypeId);
        }
        final DBType dbType = optionalDBType.orElse(DBType.DEFAULT);
        final String settingsDialect = m_sessionSettings.getDialect();
        final Optional<DBSQLDialectFactory> dialectFactory =
            DBSQLDialectRegistry.getInstance().getFactory(dbType, settingsDialect);
        final String dialectName;
        if (dialectFactory.isPresent()) {
            dialectName = dialectFactory.get().getName();
        } else {
            dialectName = DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(dbType).getName();
            if (StringUtils.isNotEmpty(settingsDialect)) {
                setWarningMessage("The selected SQL dialect could not be found and the default is used instead.");
                LOGGER.warnWithFormat(
                    "The selected SQL dialect [%s] could not be found and the default [%s] is used instead.",
                    settingsDialect, dialectName);
            }
        }

        final String sessionsDriver = m_sessionSettings.getDriver();
        final DBDriverRegistry driverRegistry = DBDriverRegistry.getInstance();
        DBDriverWrapper driver = driverRegistry.getDriver(sessionsDriver).orElseGet(() -> {
            final DBDriverWrapper substitute = driverRegistry.getLatestDriver(dbType);
            if (StringUtils.isNotEmpty(sessionsDriver)) {
                setWarningMessage("The selected driver could not be found and the latest "
                    + "for the chosen database type is used instead.");
                // TODO: There seems to be a logic error here. Is it not possible to have no driver at all, anymore?
                LOGGER.warnWithFormat(
                    "The selected driver [%s] could not be found and the latest [%s] is used instead.", sessionsDriver,
                    substitute.getDriverDefinition().getName());
            }
            return substitute;
        });

        final DBConnectionParameters connectionParameters = new DBConnectionParameters(m_sessionSettings.getDBUrl(),
            m_modelAuthentication.getUserName(getCredentialsProvider()),
            m_modelAuthentication.getPassword(getCredentialsProvider()));
        return new DefaultDBSessionInformation(dbType, dialectName, sessionID, driver.getDriverDefinition(),
            connectionParameters, m_sessionSettings.getAttributeValues());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_sessionSettings.saveSettingsTo(settings);
        m_modelAuthentication.saveSettingsTo(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_sessionSettings.validateSettings(settings);
        m_modelAuthentication.validateSettings(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_sessionSettings.loadSettingsFrom(settings);
        m_modelAuthentication.loadSettingsFrom(settings);
    }

}
