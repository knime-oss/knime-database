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
package org.knime.database.session;

import org.knime.core.util.Version;
import org.knime.database.api.DBSessionInformation;
import org.knime.database.api.DBSessionProvider;
import org.knime.database.api.DBType;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.drivers.DriverDefinition;

/**
 *
 * @author Tobias Koetter, KNIME
 */
public class DefaultDBSessionInformation implements DBSessionInformation {

    private final DBType m_type;
    private final Version m_dbVersion;
    private final String m_id;
    private final DriverDefinition m_driverDefinition;
    private final DBConnectionProperties m_connProperties;
    private final KNIMEDBProperties m_knimeProperties;
    private final JdbcProperties m_jdbcProperties;

    /**
     * @param type {@link DBType}
     * @param dbVersion {@link Version} of the {@link DBSessionProvider} to use
     * @param driverDefinition {@link DriverDefinition}
     * @param connProperties {@link DBConnectionProperties}
     * @param knimeProperties {@link KNIMEDBProperties}
     * @param jdbcProperties {@link JdbcProperties}
     *
     */
    public DefaultDBSessionInformation(final DBType type, final Version dbVersion,
        final DriverDefinition driverDefinition, final DBConnectionProperties connProperties,
        final KNIMEDBProperties knimeProperties, final JdbcProperties jdbcProperties) {
        this(type, dbVersion, createID(), driverDefinition, connProperties, knimeProperties, jdbcProperties);
    }

    /**
     * @return a unique id
     */
    private static String createID() {
        return java.util.UUID.randomUUID().toString();
    }

    /**
     * @param type {@link DBType}
     * @param dbVersion {@link Version} of the {@link DBSessionProvider} to use
     * @param id the unique id of this session
     * @param driverDefinition {@link DriverDefinition}
     * @param connProperties {@link DBConnectionProperties}
     * @param knimeProperties {@link KNIMEDBProperties}
     * @param jdbcProperties {@link JdbcProperties}
     *
     */
    public DefaultDBSessionInformation(final DBType type, final Version dbVersion, final String id,
        final DriverDefinition driverDefinition, final DBConnectionProperties connProperties,
        final KNIMEDBProperties knimeProperties, final JdbcProperties jdbcProperties) {
        if (type == null) {
            throw new NullPointerException("type must not be null");
        }
        if (dbVersion == null) {
            throw new NullPointerException("dbVersion must not be null");
        }
        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException("id must not be empty");
        }
        if (driverDefinition == null) {
            throw new NullPointerException("driverDefinition must not be null");
        }
        if (connProperties == null) {
            throw new NullPointerException("connProperties must not be null");
        }
        if (knimeProperties == null) {
            throw new NullPointerException("knimeProperties must not be null");
        }
        if (jdbcProperties == null) {
            throw new NullPointerException("jdbcProperties must not be null");
        }
        m_type = type;
        m_dbVersion = dbVersion;
        m_id = id;
        m_driverDefinition = driverDefinition;
        m_connProperties = connProperties;
        m_knimeProperties = knimeProperties;
        m_jdbcProperties = jdbcProperties;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBType getDBType() {
        return m_type;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getID() {
        return m_id;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Version getDBVersion() {
        return m_dbVersion;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DriverDefinition getDriverDefinition() {
        return m_driverDefinition;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBConnectionProperties getConnectionParameter() {
        return m_connProperties;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public KNIMEDBProperties getKNIMEDBProperties() {
        return m_knimeProperties;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JdbcProperties getJDBCProperties() {
        return m_jdbcProperties;
    }

}
