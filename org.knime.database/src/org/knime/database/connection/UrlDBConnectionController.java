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
package org.knime.database.connection;

import static java.lang.String.format;
import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isEmpty;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_INITIAL_PARAMETER_SEPARATOR;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_LAST_PARAMETER_SUFFIX;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL;
import static org.knime.database.util.PropertiesObjects.flatCopy;

import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Map.Entry;
import java.util.Properties;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.VariableContext;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeValueRepository;

/**
 * Immutable database connection management controller, based only on the connection URL.
 *
 * @author Noemi Balassa
 */
public class UrlDBConnectionController extends DBConnectionController {

    /**
     * The wrapped driver that stores the JDBC url and properties after establishing the connection.
     * @since 4.6
     */
    protected final class ControlledDriver implements Driver {
        private final Driver m_driver;

        private ControlledDriver(final Driver driver) {
            if (requireNonNull(driver, "driver") instanceof ControlledDriver) {
                throw new IllegalArgumentException("driver has already been wrapped in a ControlledDriver.");
            }
            m_driver = driver;
        }

        @Override
        public Connection connect(final String url, final Properties info) throws SQLException {
            boolean error = false;
            try {
                return m_driver.connect(url, info);
            } catch (final Throwable throwable) {
                error = true;
                LOGGER.info("Could not create connection to database using URL: " + url + " and parameters: "
                    + info.keySet() + ". Exception: " + throwable.getMessage());
                throw throwable;
            } finally {
                if (error) {
                    setConnectionJdbcUrl(null);
                    setConnectionJdbcProperties(null);
                } else {
                    setConnectionJdbcUrl(url);
                    setConnectionJdbcProperties(info);
                }
            }

        }

        /**
         * Returns the controlled driver. If you use this driver to establish the connection
         * also call the {@link #setConnectionJdbcUrl(String)} and {@link #setConnectionJdbcProperties(Properties)}
         * methods once the connection has been established.
         *
         * @return the controlled driver
         * @see #setConnectionJdbcUrl(String)
         * @see #setConnectionJdbcProperties(Properties)
         */
        public Driver getDriver() {
            return m_driver;
        }

        /**
         * Sets the {@link Properties} of the connection.
         *
         * @param info the properties used during connection
         */
        public void setConnectionJdbcProperties(final Properties info) {
            m_connectionJdbcProperties = info;
        }

        /**
         * Sets the JDBC url of the connection.
         *
         * @param url JDBC url
         */
        public void setConnectionJdbcUrl(final String url) {
            m_connectionJdbcUrl = url;
        }

        @Override
        public boolean acceptsURL(final String url) throws SQLException {
            return m_driver.acceptsURL(url);
        }

        @Override
        public DriverPropertyInfo[] getPropertyInfo(final String url, final Properties info) throws SQLException {
            return m_driver.getPropertyInfo(url, info);
        }

        @Override
        public int getMajorVersion() {
            return m_driver.getMajorVersion();
        }

        @Override
        public int getMinorVersion() {
            return m_driver.getMinorVersion();
        }

        @Override
        public boolean jdbcCompliant() {
            return m_driver.jdbcCompliant();
        }

        @Override
        public Logger getParentLogger() throws SQLFeatureNotSupportedException {
            return m_driver.getParentLogger();
        }

    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(UrlDBConnectionController.class);

    /**
     * The settings key of the database URL.
     */
    protected static final String KEY_DB_URL = "dbURL";

    private static final String NULL_DB_URL = "internalSettings[\"" + KEY_DB_URL + "\"]";

    private Properties m_connectionJdbcProperties;

    private String m_connectionJdbcUrl;

    private final String m_jdbcUrl;

    /**
     * Constructs a {@link UrlDBConnectionController} object.
     *
     * @param internalSettings the internal settings to load from.
     * @throws InvalidSettingsException if the settings are not valid.
     */
    public UrlDBConnectionController(final NodeSettingsRO internalSettings) throws InvalidSettingsException {
        // Backward compatible with the preview version. Nested settings for the controller would be better.
        m_jdbcUrl =
            requireNonNull(requireNonNull(internalSettings, "internalSettings").getString(KEY_DB_URL), NULL_DB_URL);
    }

    /**
     * Constructs a {@link UrlDBConnectionController} object.
     *
     * @param jdbcUrl the database connection URL as a {@link String}.
     * @throws NullPointerException if {@code jdbcUrl} is {@code null}.
     */
    public UrlDBConnectionController(final String jdbcUrl) {
        m_jdbcUrl = requireNonNull(jdbcUrl, "jdbcUrl");
    }

    @Override
    public String getConnectionDescription() {
        return "URL=\"" + getJdbcUrl() + '"';
    }

    /**
     * Gets the JDBC properties last used for creating a connection. The returned non-{@code null} objects are not
     * backed by the one being used by the connection and are independent instances, thus their modifications neither
     * have an effect on the created connection nor are they reflected in any of the others properties objects returned
     * by this method.
     *
     * @return a <em>flat</em> {@link Properties} object with the connection's JDBC properties, or {@code null} if
     *         <ul>
     *         <li>no connection has been created yet,</li>
     *         <li>the connection has been created with a {@code null} properties argument, or</li>
     *         <li>the connection creation failed.</li>
     *         </ul>
     */
    public Properties getConnectionJdbcProperties() {
        return flatCopy(m_connectionJdbcProperties);
    }

    /**
     * Gets the JDBC URL last used for creating a connection. The returned non-{@code null} string may be different from
     * the one returned by {@link #getJdbcUrl()}, e.g. if properties are added to the initial URL as part of the
     * connection creation process.
     *
     * @return a JDBC connection URL string, or {@code null} if either no connection has been created yet or the
     *         connection creation failed.
     */
    public String getConnectionJdbcUrl() {
        return m_connectionJdbcUrl;
    }

    /**
     * Gets the initial JDBC connection URL of the database to which to connect, the same as it has been received from
     * the node.
     *
     * @return the JDBC connection URL as a {@link String}.
     */
    public String getJdbcUrl() {
        return m_jdbcUrl;
    }

    @Override
    public void saveInternalsTo(final NodeSettingsWO settings) {
        // Backward compatible with the preview version. Nested settings for the controller would be better.
        settings.addString(KEY_DB_URL, m_jdbcUrl);
    }

    @Override
    public String toString() {
        final StringBuilder buffer = new StringBuilder(getClass().getTypeName()) // Forced line break.
            .append("=(url=").append(getJdbcUrl());
        return appendToStringRepresentation(buffer).append(')').toString();
    }

    /**
     * This method returns the JDBC URL with all properties appended to it. This method is only called if the attribute
     * {@link DBConnectionManagerAttributes#ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL} is enabled.
     *
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     * @param jdbcUrl original JDBC URL the properties should be appended to
     * @param jdbcProperties the JDBC properties to append
     * @return the original JDBC URL with all the passed in properties appended to it
     * @see DBConnectionManagerAttributes#ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL
     */
    protected String appendPropertiesToURL(final AttributeValueRepository attributeValues, final String jdbcUrl,
        final Properties jdbcProperties) {
        final String entrySeparator = attributeValues.get(ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR);
        final StringBuilder buffer = new StringBuilder(jdbcUrl);
        boolean separateEntries = false;
        boolean initial = true;
        for (Entry<Object, Object> property : jdbcProperties.entrySet()) {
            if (separateEntries) {
                buffer.append(entrySeparator);
            } else if (initial) {
                final String initialSeparator = attributeValues.get(ATTRIBUTE_APPEND_JDBC_INITIAL_PARAMETER_SEPARATOR);
                if (!isEmpty(initialSeparator)) {
                    buffer.append(initialSeparator);
                }
                separateEntries = !isEmpty(entrySeparator);
                initial = false;
            }
            buffer.append(property.getKey()).append("=").append(property.getValue());
        }
        if (!initial) {
            final String lastEntrySuffix = attributeValues.get(ATTRIBUTE_APPEND_JDBC_LAST_PARAMETER_SUFFIX);
            if (!isEmpty(lastEntrySuffix)) {
                buffer.append(lastEntrySuffix);
            }
        }
        return buffer.toString();
    }

    /**
     * Appends to the string representation returned by the {@link #toString()} method.
     * <p>
     * The default implementation only returns the buffer, without appending to it.
     * <p>
     *
     * @param buffer the buffer to append to.
     * @return {@code buffer}.
     */
    protected StringBuilder appendToStringRepresentation(final StringBuilder buffer) {
        return buffer;
    }

    @Override
    protected Connection createConnection(final AttributeValueRepository attributeValues, final Driver driver,
        final VariableContext variableContext, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        final String jdbcURL;
        final Properties jdbcProperties;
        if (attributeValues.get(ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL)) {
            LOGGER.debug("Append JDBC parameter to URL");
            jdbcURL = appendPropertiesToURL(attributeValues, getJdbcUrl(),
                prepareJdbcProperties(attributeValues, variableContext, monitor));
            jdbcProperties = getNonURLProperties(attributeValues);
        } else {
            jdbcURL = getJdbcUrl();
            jdbcProperties = prepareJdbcProperties(attributeValues, variableContext, monitor);
        }
        if (!driver.acceptsURL(jdbcURL)) {
            throw new SQLException("Selected JDBC driver does not support given JDBC url.");
        }
        return connect(attributeValues, driver, jdbcURL, jdbcProperties, monitor);
    }

    /**
     * Uses the provided information to create the database connection.
     *
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     * @param driver {@link Driver} to use
     * @param jdbcURL JDBC connection URL
     * @param jdbcProperties JDBC {@link Properties}
     * @param monitor {@link ExecutionMonitor} for progress and cancellation
     * @return the created {@link Connection}
     * @throws SQLException if the {@link Connection} can not be created
     * @throws CanceledExecutionException if the operation has been cancelled
     * @since 4.5
     */
    protected Connection connect(final AttributeValueRepository attributeValues, final Driver driver,
        final String jdbcURL, final Properties jdbcProperties, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        return driver.connect(jdbcURL, jdbcProperties);
    }

    /**
     * This method should return all the parameters that should be sent to the driver via the properties object even
     * when the parameters are to be appended to the JDBC URL. This method is only called if the attribute
     * {@link DBConnectionManagerAttributes#ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL} is enabled.
     *
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     * @return the {@link Properties} to pass to the driver if appending of properties to the JDBC URL is enabled
     * @see DBConnectionManagerAttributes#ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL
     */
    protected Properties getNonURLProperties(final AttributeValueRepository attributeValues) {
        return new Properties();
    }

    /**
     * {@inheritDoc}
     * <p>
     * This implementation of the method wraps the driver in order to capture the connection creation arguments.
     * </p>
     *
     * @return the wrapped driver for creating a connection.
     */
    @Override
    protected Driver prepareDriver(final Driver driver, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        monitor.checkCanceled();
        return new ControlledDriver(driver);
    }

    /**
     * Prepares the JDBC properties for a connection to be created by
     * {@link #createConnection(AttributeValueRepository, Driver, VariableContext, ExecutionMonitor)}.
     * <p>
     * The default implementation of this method only returns the derived user properties.
     * </p>
     *
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     * @param variableContext the provider of the currently available variables.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @return a {@link Properties} object.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if an error occurs during the preparation of the properties.
     * @see #createConnection(AttributeValueRepository, Driver, VariableContext, ExecutionMonitor)
     */
    protected Properties prepareJdbcProperties(final AttributeValueRepository attributeValues,
        final VariableContext variableContext, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        final Properties jdbcProperties =
            getDerivableJdbcProperties(attributeValues).getDerivedProperties(variableContext);
        monitor.checkCanceled();
        return jdbcProperties;
    }

    /**
     * Extracts the host name form the given jdbc URL.
     *
     * @param attributeValues {@link AttributeValueRepository} to get the host regex from
     * @param jdbcUrl the jdbc URL to parse
     * @return the host name
     * @since 4.5
     * @throws IllegalArgumentException for an empty or <code>null</code> jdbcURL
     */
    protected static String extractedHostName(final AttributeValueRepository attributeValues, final String jdbcUrl) {
        if (StringUtils.isBlank(jdbcUrl)) {
            throw new IllegalArgumentException("JDBC URL must not be blank to find host name");
        }
        //try to get the host name form the JDBC URL
        final String hostRegex =
            attributeValues.get(DBConnectionManagerAttributes.ATTRIBUTE_KERBEROS_CONSTRAINT_DELEGATION_HOST_REGEX);
        if (StringUtils.isBlank(hostRegex)) {
            throw new IllegalArgumentException("Kerberos contraint delegation host name regex must not be null");
        }
        final Matcher m = Pattern.compile(hostRegex).matcher(jdbcUrl);
        if (!m.matches()) {
            throw new IllegalArgumentException(
                format("No host name found in JDBC URL '%s' with regular expression '%s'", jdbcUrl, hostRegex));
        }
        final String hostName = m.group(1);
        LOGGER.debug("Host name found in JDBC URL: " + hostName);
        return hostName;
    }
}
