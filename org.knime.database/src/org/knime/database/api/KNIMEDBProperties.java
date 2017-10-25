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
package org.knime.database.api;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.Properties;

/**
 * Container for KNIME specific DB properties that influence the behavior of KNIME methods that work with the DB e.g.
 * the connection pool.
 *
 * @author Tobias Koetter, KNIME
 */
public class KNIMEDBProperties {

    public static final KNIMEDBProperties DEFAULT_PROPERTIES =
        new KNIMEDBProperties(10, "\"", new SQLQuery("SELECT 1"));

    public static final KNIMEDBProperties ORACLE_DEFAULT_PROPERTIES =
        new KNIMEDBProperties(10, "\"", new SQLQuery("SELECT 1 FROM dual"));

    public static final KNIMEDBProperties IBM_DB2_DEFAULT_PROPERTIES =
        new KNIMEDBProperties(10, "\"", new SQLQuery("VALUES 1"));

    private final int m_connectionPoolSize;

    private final String m_identifierQuoteString;

    private final SQLQuery m_validateConnectionQuery;

    private final Properties m_dbSpecificProperties;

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
        super();
        m_connectionPoolSize = connectionPoolSize;
        m_identifierQuoteString = identifierQuoteString;
        m_validateConnectionQuery = validateConnectionQuery;
        m_dbSpecificProperties = new Properties();

        if ( dbSpecificProperties != null ) {
            m_dbSpecificProperties.putAll(dbSpecificProperties);
        }
    }

    /**
     * Copy constructor.
     *
     * @param otherKNIMEDBProperties
     */
    public KNIMEDBProperties( final KNIMEDBProperties otherKNIMEDBProperties) {
        super();

        if ( otherKNIMEDBProperties != null ) {
            m_connectionPoolSize = otherKNIMEDBProperties.getConnectionPoolSize();
            m_identifierQuoteString = otherKNIMEDBProperties.getIdentifierQuoteString();

            if ( otherKNIMEDBProperties.getValidateConnectionQuery() != null &&
                 otherKNIMEDBProperties.getValidateConnectionQuery().getQuery() != null ) {
                m_validateConnectionQuery = new SQLQuery( otherKNIMEDBProperties.getValidateConnectionQuery().getQuery());
            }
            else {
                m_validateConnectionQuery = new SQLQuery( "");
            }

            m_dbSpecificProperties = new Properties();
            m_dbSpecificProperties.putAll( otherKNIMEDBProperties.getDBSpecificProperties());
        }
        else {
            m_connectionPoolSize = 0;
            m_identifierQuoteString = "";
            m_validateConnectionQuery = new SQLQuery( "");
            m_dbSpecificProperties = new Properties();
        }
    }

    /**
     * @return the size of the connection pool
     */
    public int getConnectionPoolSize() {
        return m_connectionPoolSize;
    }

    /**
     * @return the DB identifier quote character
     * @see DatabaseMetaData#getIdentifierQuoteString()
     */
    public String getIdentifierQuoteString() {
        return m_identifierQuoteString;
    }

    /**
     * @return {@link SQLQuery} that can be executed to check if a DB connection is still valid. If empty the
     *         {@link Connection#isValid(int)} method is used.
     */
    public SQLQuery getValidateConnectionQuery() {
        return m_validateConnectionQuery;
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
}
