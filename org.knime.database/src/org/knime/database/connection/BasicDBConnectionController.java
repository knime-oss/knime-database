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
import java.util.Properties;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.VariableContext;
import org.knime.database.attribute.AttributeValueRepository;

/**
 * Immutable database connection management controller, based on basic authentication information.
 *
 * @author Noemi Balassa
 */
public class BasicDBConnectionController extends DBConnectionController {

    /**
     * The key used for password encryption.
     */
    protected static final String ENCRYPTION_KEY = "c-rH4Tkyk";

    /**
     * The settings key of the database user password.
     */
    protected static final String KEY_DB_PASSWORD = "dbPassword";

    /**
     * The settings key of the database URL.
     */
    protected static final String KEY_DB_URL = "dbURL";

    /**
     * The settings key of the database user name.
     */
    protected static final String KEY_DB_USER = "dbUser";

    private static final String NULL_DB_URL = "internalSettings[\"" + KEY_DB_URL + "\"]";

    private final String m_jdbcUrl;

    private final String m_user;

    private final String m_password;

    /**
     * Constructs a {@link BasicDBConnectionController} object.
     *
     * @param internalSettings the internal settings to load from.
     * @throws InvalidSettingsException if the settings are not valid.
     * @throws NullPointerException if {@code internalSettings} or the JDBC URL in {@code internalSettings} is
     *             {@code null}.
     */
    public BasicDBConnectionController(final NodeSettingsRO internalSettings) throws InvalidSettingsException {
        // Backward compatible with the preview version. Nested settings for the controller would be better.
        m_jdbcUrl =
            requireNonNull(requireNonNull(internalSettings, "internalSettings").getString(KEY_DB_URL), NULL_DB_URL);
        m_user = internalSettings.getString(KEY_DB_USER, null);
        m_password = internalSettings.getPassword(KEY_DB_PASSWORD, ENCRYPTION_KEY, null);
    }

    /**
     * Constructs a {@link BasicDBConnectionController} object.
     *
     * @param jdbcUrl the database connection URL as a {@link String}.
     * @param user the optional name of the database user.
     * @param password the optional password of the database user.
     * @throws NullPointerException if {@code jdbcUrl} is {@code null}.
     */
    public BasicDBConnectionController(final String jdbcUrl, final String user, final String password) {
        m_jdbcUrl = requireNonNull(jdbcUrl, "jdbcUrl");
        m_user = user;
        m_password = password;
    }

    @Override
    public String getConnectionDescription() {
        final StringBuilder description = new StringBuilder("URL=\"").append(getJdbcUrl()).append('"');
        final String user = getUser();
        if (user != null) {
            description.append(", user=\"").append(user).append('"');
        }
        return description.toString();
    }

    /**
     * Gets the JDBC connection URL of the database to which to connect.
     *
     * @return the JDBC connection URL as {@link String}
     */
    public String getJdbcUrl() {
        return m_jdbcUrl;
    }

    /**
     * Gets the optional database user password.
     *
     * @return the password string or {@code null}.
     */
    public String getPassword() {
        return m_password;
    }

    /**
     * Gets the optional database user name.
     *
     * @return the user name string or {@code null}.
     */
    public String getUser() {
        return m_user;
    }

    @Override
    public void saveInternalsTo(final NodeSettingsWO settings) {
        // Backward compatible with the preview version. Nested settings for the controller would be better.
        settings.addString(KEY_DB_URL, m_jdbcUrl);
        settings.addString(KEY_DB_USER, m_user);
        settings.addPassword(KEY_DB_PASSWORD, ENCRYPTION_KEY, m_password);
    }

    @Override
    public String toString() {
        final StringBuilder buffer = new StringBuilder(getClass().getTypeName()) // Forced line break.
            .append("=(user=").append(getUser()) // Forced line break.
            .append(", password=").append(getPassword() != null) // Forced line break.
            .append(", url=").append(getJdbcUrl());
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
        final Properties jdbcProperties =
            getDerivableJdbcProperties(attributeValues).getDerivedProperties(variableContext);
        final String user = getUser();
        final String password = getPassword();
        if (user != null) {
            jdbcProperties.setProperty("user", user);
        }
        if (password != null) {
            jdbcProperties.setProperty("password", password);
        }
        monitor.checkCanceled();
        return driver.connect(getJdbcUrl(), jdbcProperties);
    }

}
