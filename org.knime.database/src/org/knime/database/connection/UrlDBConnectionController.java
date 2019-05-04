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
package org.knime.database.connection;

import static java.util.Objects.requireNonNull;

import java.sql.Connection;
import java.sql.Driver;
import java.sql.SQLException;
import java.util.Map.Entry;
import java.util.Properties;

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
import org.knime.database.connection.impl.DBConnectionManagerAttributes;

/**
 * Immutable database connection management controller, based only on the connection URL.
 *
 * @author Noemi Balassa
 */
public class UrlDBConnectionController extends DBConnectionController {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(UrlDBConnectionController.class);

    /**
     * The settings key of the database URL.
     */
    protected static final String KEY_DB_URL = "dbURL";

    private static final String NULL_DB_URL = "internalSettings[\"" + KEY_DB_URL + "\"]";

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
     * Gets the JDBC connection URL of the database to which to connect.
     *
     * @return the JDBC connection URL as {@link String}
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
        if (attributeValues.get(DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL)) {
            LOGGER.debug("Append JDBC parameter to URL");
            jdbcURL = appendPropertiesToURL(attributeValues, getJdbcUrl(),
                prepareJdbcProperties(attributeValues, variableContext, monitor));
            jdbcProperties = getNoneURLProperties(attributeValues);
        } else {
            jdbcURL = getJdbcUrl();
            jdbcProperties = prepareJdbcProperties(attributeValues, variableContext, monitor);
        }
        return driver.connect(jdbcURL, jdbcProperties);
    }

    /**
     * This method should return all parameter that should be send to the driver via the properties object even though
     * the parameters should be appended to the JDBC URL. This method is only called if the attribute
     * {@link DBConnectionManagerAttributes#ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL} is enabled.
     *
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     * @return the {@link Properties} to pass to the driver if appending of properties to the JDBC URL is enabled
     * @see DBConnectionManagerAttributes#ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL
     */
    protected Properties getNoneURLProperties(final AttributeValueRepository attributeValues) {
        return new Properties();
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
    protected String appendPropertiesToURL(final AttributeValueRepository attributeValues,
        final String jdbcUrl, final Properties jdbcProperties) {
        final String parameterIndicator =
                attributeValues.get(DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_INITIAL_PARAMETER_SEPARATOR);
        final String parameterSeparator =
                attributeValues.get(DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR);
        final StringBuilder buf = new StringBuilder(jdbcUrl);
        if (StringUtils.isNotEmpty(parameterIndicator)) {
            buf.append(parameterIndicator);
        }
        for (Entry<Object, Object> property : jdbcProperties.entrySet()) {
            buf.append(property.getKey());
            buf.append("=");
            buf.append(property.getValue());
            if (StringUtils.isNotEmpty(parameterSeparator)) {
                buf.append(parameterSeparator);
            }
        }
        //remove the last parameter separator
        buf.setLength(buf.length() - parameterSeparator.length());
        return buf.toString();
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

}
