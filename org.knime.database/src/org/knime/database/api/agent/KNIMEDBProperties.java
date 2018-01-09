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
 *   Sep 21, 2017 (Tobias): created
 */
package org.knime.database.api.agent;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

import org.knime.database.api.SQLQuery;
import org.knime.database.api.agent.session.DBSession;

/**
 * Container for KNIME specific DB properties that influence the behavior of KNIME methods that work with the DB e.g.
 * the connection pool.
 *
 * @author Tobias Koetter, KNIME
 */
public class KNIMEDBProperties {

    /**
     * property key for the quote identifier
     */
    private static final String KEY_QUOTE_IDENTIFIER = "knime.db.quote_identifier";

    /**
     * property key for the connection pool size
     */
    private static final String KEY_CONNECTION_POOL_SIZE = "knime.db.connection.pool_size";

    /**
     * property key for the SQL query to validate DB connection
     */
    private static final String KEY_VALIDATION_QUERY = "knime.db.connection.validation_query";

    private static final Map<String, String> DEFAULTS = new HashMap<>();
    static {
        DEFAULTS.put(KEY_QUOTE_IDENTIFIER, "\"");
        DEFAULTS.put(KEY_CONNECTION_POOL_SIZE, "10");
        DEFAULTS.put(KEY_VALIDATION_QUERY, "SELECT 1");
    }

    private final Map<String, String> m_properties = new HashMap<>(DEFAULTS);

    /**
     * The Default KNIME Properties set
     */
    public static final KNIMEDBProperties DEFAULT_PROPERTIES = new KNIMEDBProperties();

    /**
     * The KNIME Properties set for an Oracle database
     */
    public static final KNIMEDBProperties MYSQL_DEFAULT_PROPERTIES =
        new KNIMEDBProperties(10, "`", new SQLQuery("SELECT 1"));

    /**
     * The KNIME Properties set for an Oracle database
     */
    public static final KNIMEDBProperties ORACLE_DEFAULT_PROPERTIES =
        new KNIMEDBProperties(10, "\"", new SQLQuery("SELECT 1 FROM dual"));

    /**
     * The KNIME Properties set for a IBM Db2 database
     */
    public static final KNIMEDBProperties IBM_DB2_DEFAULT_PROPERTIES =
        new KNIMEDBProperties(10, "\"", new SQLQuery("VALUES 1"));

    private final Properties m_dbSpecificProperties = new Properties();

    /**
     * Default constructor to provide default KNIME DB properties out of the box
     */
    public KNIMEDBProperties() {
    }

    /**
     * Constructor to create {@link KNIMEDBProperties} from the key-value pairs of {@link String}
     *
     * @param properties
     */
    public KNIMEDBProperties(final Map<String, String> properties) {
        Objects.requireNonNull(properties, "properties must not be null");
        m_properties.putAll(properties);
    }

    /**
     * @param connectionPoolSize the size of the connection pool
     * @param identifierQuoteString the DB identifier quote character
     * @param validateConnectionQuery that can be executed to check if a DB connection is still valid
     */
    public KNIMEDBProperties(final int connectionPoolSize, final String identifierQuoteString,
        final SQLQuery validateConnectionQuery) {
        this(connectionPoolSize, identifierQuoteString, validateConnectionQuery, null);
    }

    /**
     * @param connectionPoolSize the size of the connection pool
     * @param identifierQuoteString the DB identifier quote character
     * @param validateConnectionQuery that can be executed to check if a DB connection is still valid
     * @param dbSpecificProperties the bunch of database specific properties maintained by KNIME
     */
    public KNIMEDBProperties(final int connectionPoolSize, final String identifierQuoteString,
        final SQLQuery validateConnectionQuery, final Properties dbSpecificProperties) {

        m_properties.put(KEY_CONNECTION_POOL_SIZE, String.valueOf(connectionPoolSize));
        m_properties.put(KEY_QUOTE_IDENTIFIER, identifierQuoteString);
        m_properties.put(KEY_VALIDATION_QUERY, validateConnectionQuery.getQuery());

        if (dbSpecificProperties != null) {
            m_dbSpecificProperties.putAll(dbSpecificProperties);
        }
    }

    /**
     * Copy constructor.
     *
     * @param otherKNIMEDBProperties
     */
    public KNIMEDBProperties(final KNIMEDBProperties otherKNIMEDBProperties) {
        Objects.requireNonNull(otherKNIMEDBProperties, "Other KNIMEDBProperties must not be null");

        m_properties.put(KEY_CONNECTION_POOL_SIZE, String.valueOf(otherKNIMEDBProperties.getConnectionPoolSize()));
        m_properties.put(KEY_QUOTE_IDENTIFIER, otherKNIMEDBProperties.getIdentifierQuoteString());
        m_properties.put(KEY_VALIDATION_QUERY, otherKNIMEDBProperties.getValidateConnectionQuery().getQuery());

        m_dbSpecificProperties.putAll(otherKNIMEDBProperties.getDBSpecificProperties());
    }

    /**
     * @return the size of the connection pool
     */
    public int getConnectionPoolSize() {
        return Integer.valueOf(m_properties.get(KEY_CONNECTION_POOL_SIZE));
    }

    /**
     * @return the DB identifier quote character
     * @see DatabaseMetaData#getIdentifierQuoteString()
     */
    public String getIdentifierQuoteString() {
        return m_properties.get(KEY_QUOTE_IDENTIFIER);
    }

    /**
     * @return {@link SQLQuery} that can be executed to check if a DB connection is still valid. If empty the
     *         {@link Connection#isValid(int)} method is used.
     */
    public SQLQuery getValidateConnectionQuery() {
        return new SQLQuery(m_properties.get(KEY_VALIDATION_QUERY));
    }

    /**
     * Container for db specific properties. This way a db specific connector node can pass on db specific settings to
     * the {@link DBSession}.
     *
     * @return the dbSpecificProperties
     */
    public Properties getDBSpecificProperties() {
        return m_dbSpecificProperties;
    }

    /**
     * Get KNIME DB specific property as {@link Map}<String, String>
     *
     * @return KNIME DB property
     */
    public Map<String, String> asMap() {
        return Collections.unmodifiableMap(m_properties);
    }

    @Override
    public String toString() {
        return "KNIMEDBProperties [m_properties=" + m_properties + "]";
    }

}
