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
package org.knime.database.extension.oracle.node.connector;

import static java.lang.invoke.MethodHandles.publicLookup;
import static java.lang.invoke.MethodType.methodType;
import static org.apache.commons.lang3.StringUtils.isNoneBlank;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.InvocationTargetException;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.SQLException;
import java.util.Optional;
import java.util.Properties;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.ietf.jgss.GSSCredential;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.workflow.CredentialsProvider;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.connection.UserDBConnectionController;
import org.knime.kerberos.api.KerberosDelegationProvider;

/**
 * {@link UserDBConnectionController} implementation for Oracle that supports constrained delegation.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
class OracleDBConnectionController extends UserDBConnectionController {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(OracleDBConnectionController.class);

    /**
     * Constructs a {@link OracleDBConnectionController} object.
     *
     * @param internalSettings the internal settings to load from.
     * @param credentialsProvider the {@link CredentialsProvider} object for accessing the credential variables of the
     *            workflow.
     * @throws InvalidSettingsException if the settings are not valid.
     */
    OracleDBConnectionController(final NodeSettingsRO internalSettings, final CredentialsProvider credentialsProvider)
        throws InvalidSettingsException {
        super(internalSettings, credentialsProvider);
    }

    /**
     * Constructs a {@link OracleDBConnectionController} object.
     *
     * @param jdbcUrl the database connection URL as a {@link String}.
     * @param authenticationType the {@linkplain AuthenticationType authentication type}.
     * @param user the optional name of the database user.
     * @param password the optional password of the database user.
     * @param credential the optional identifier of the user credential variables.
     * @param credentialsProvider the {@link CredentialsProvider} object for accessing the credential variables of the
     *            workflow.
     * @param hostName host name. Can be <code>null</code> if unknown.
     * @throws NullPointerException if {@code jdbcUrl} or {@code authenticationType} is {@code null}.
     */
    OracleDBConnectionController(final String jdbcUrl, final AuthenticationType authenticationType, final String user,
        final String password, final String credential, final CredentialsProvider credentialsProvider,
        final String hostName) {
        super(jdbcUrl, authenticationType, user, password, credential, credentialsProvider, hostName);
    }

    @Override
    protected Connection connectWithKerberos(final AttributeValueRepository attributeValues, final Driver driver,
        final String jdbcURL, final Properties jdbcProperties, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        final String serviceName =
            attributeValues.get(DBConnectionManagerAttributes.ATTRIBUTE_KERBEROS_CONSTRAINT_DELEGATION_SERVICE);
        if (isNoneBlank(serviceName)) {
            LOGGER.debug("Service name for Kerberos constraint delegation: " + serviceName);
            return connectWithKerberosConstrainedDelegation(driver, jdbcURL, jdbcProperties, monitor);
        } else {
            return super.connectWithKerberos(attributeValues, driver, jdbcURL, jdbcProperties, monitor);
        }
    }

    private static Connection connectWithKerberosConstrainedDelegation(final Driver driver, final String jdbcURL,
        final Properties jdbcProperties, final ExecutionMonitor monitor)
        throws SQLException, CanceledExecutionException {
        try {
            final int majorVersion = driver.getMajorVersion();
            if (majorVersion < 19) {
                //version 18 does not have the gssCredential method
                //https://docs.oracle.com/en/database/oracle/oracle-database/18/jajdb/oracle/jdbc/
                //OracleConnectionBuilder.html
                throw new SQLException(
                    "Kerberos constrained delegation only supported with Oracle JDBC driver 19c and later."
                        + " Selected driver version is " + driver.getMajorVersion() + "." + driver.getMinorVersion());
            }
            return KerberosDelegationProvider.doWithConstrainedDelegationBlocking((credential) -> {
                try {
                    final Driver oracleDriver;
                    if (driver instanceof ControlledDriver) {
                        final ControlledDriver cd = (ControlledDriver)driver;
                        oracleDriver = cd.getDriver();
                        cd.setConnectionJdbcUrl(jdbcURL);
                        cd.setConnectionJdbcProperties(jdbcProperties);
                    } else {
                        oracleDriver = driver;
                    }
                    if (majorVersion >= 21) {
                        return connectWithKerberosConstrainedDelegationV21(oracleDriver, jdbcURL, jdbcProperties,
                            credential);
                    }
                    return connectWithKerberosConstrainedDelegationV19(oracleDriver, jdbcURL, jdbcProperties,
                        credential);
                } catch (Throwable ex) {
                    throw new SQLException("Error setting up Kerberos authentication: " + ex.getMessage(), ex);
                }
            }, monitor);
        } catch (CanceledExecutionException | SQLException e) {
            throw e;
        } catch (Exception e) {
            final String message = ExceptionUtils.getRootCauseMessage(e);
            final String msg;
            if (isNoneBlank(message)) {
                msg = message;
            } else {
                msg = "Kerberos authentication failed. See log file for more details.";
            }
            throw new SQLException(msg, e);
        }
    }

    private static Connection connectWithKerberosConstrainedDelegationV21(final Driver oracleDriver,
        final String jdbcURL, final Properties jdbcProperties, final GSSCredential credential)
        throws ClassNotFoundException, InstantiationException, IllegalAccessException, InvocationTargetException,
        NoSuchMethodException, Throwable {
        LOGGER.debug("Constrained delegation for driver version 21 and later");
        final Lookup lookup = publicLookup();
        final ClassLoader classLoader = oracleDriver.getClass().getClassLoader();
        //get the OracleDataSource and create a OracleConnectionBuilder
        final Class<?> dataSourceClass =
            Optional.of(Class.forName("oracle.jdbc.datasource.impl.OracleDataSource", false, classLoader)).get();
        final Object dataSourceInstance = dataSourceClass.getConstructor().newInstance();
        final Class<?> connectionBuilderClass = Optional
            .of(Class.forName("oracle.jdbc.datasource.impl.OracleConnectionBuilderImpl", false, classLoader)).get();
        final MethodHandle builderHandle =
            lookup.findVirtual(dataSourceClass, "createConnectionBuilder", methodType(connectionBuilderClass));
        final Object connectionBuilderInstance = builderHandle.invoke(dataSourceInstance);

        //set the GSSCredential in the OracleConnectionBuilder
        final Class<?> abstractConnectionBuilderClass =
            Optional.of(Class.forName("oracle.jdbc.internal.AbstractConnectionBuilder", false, classLoader)).get();
        final MethodHandle gssCredentialHandle = lookup.findVirtual(abstractConnectionBuilderClass, "gssCredential",
            methodType(abstractConnectionBuilderClass, GSSCredential.class));
        gssCredentialHandle.invoke(connectionBuilderInstance, credential);

        //call the connect method of the driver with the prepared OracleConnectionBuilder
        final Class<?> driverClass =
            Optional.of(Class.forName("oracle.jdbc.driver.OracleDriver", false, classLoader)).get();
        final MethodHandle connectHandle = lookup.findVirtual(driverClass, "connect",
            methodType(Connection.class, String.class, Properties.class, abstractConnectionBuilderClass));
        return (Connection)connectHandle.invoke(oracleDriver, jdbcURL, jdbcProperties, connectionBuilderInstance);
    }

    private static Connection connectWithKerberosConstrainedDelegationV19(final Driver oracleDriver,
        final String jdbcURL, final Properties jdbcProperties, final GSSCredential credential)
        throws ClassNotFoundException, NoSuchMethodException, IllegalAccessException, Throwable {
        LOGGER.debug("Constrained delegation for driver version 19");
        final Lookup lookup = publicLookup();
        final ClassLoader classLoader = oracleDriver.getClass().getClassLoader();
        //call the connect method of the driver with the credential
        final Class<?> driverClass =
            Optional.of(Class.forName("oracle.jdbc.driver.OracleDriver", false, classLoader)).get();
        final MethodHandle connectHandle = lookup.findVirtual(driverClass, "connect",
            methodType(Connection.class, String.class, Properties.class, GSSCredential.class));
        return (Connection)connectHandle.invoke(oracleDriver, jdbcURL, jdbcProperties, credential);
    }
}
