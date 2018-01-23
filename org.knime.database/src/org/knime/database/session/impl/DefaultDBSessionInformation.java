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
 *   Oct 9, 2017 (Tobias): created
 */
package org.knime.database.session.impl;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.agent.DBAgent;
import org.knime.database.attribute.Attribute;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;

/**
 *
 * @author Tobias Koetter, KNIME
 */
public class DefaultDBSessionInformation implements DBSessionInformation {

    private final DBType m_type;

    private final Version m_dbVersion;

    private final DBSessionID m_id;

    private final String m_dialectName;

    private final DBDriverDefinition m_driverDefinition;

    private final DBConnectionProperties m_connProperties;

    private final KNIMEDBProperties m_knimeProperties;

    private final JdbcProperties m_jdbcProperties;

    private final Map<String, ? extends Serializable> m_attributeValues;

    /**
     * @param type {@link DBType}
     * @param dialectName the name of the chosen {@link DBSQLDialect}.
     * @param dbVersion {@link Version} of the {@link DBAgent} to use
     * @param driverDefinition {@link DBDriverDefinition}
     * @param connProperties {@link DBConnectionProperties}
     * @param knimeProperties {@link KNIMEDBProperties}
     * @param jdbcProperties {@link JdbcProperties}
     * @param attributeValues the {@linkplain Map mapping} of {@linkplain Attribute attribute} values.
     *
     */
    public DefaultDBSessionInformation(final DBType type, final String dialectName, final Version dbVersion,
        final DBDriverDefinition driverDefinition, final DBConnectionProperties connProperties,
        final KNIMEDBProperties knimeProperties, final JdbcProperties jdbcProperties,
        final Map<String, ? extends Serializable> attributeValues) {
        this(type, dialectName, dbVersion, new DBSessionID(), driverDefinition, connProperties, knimeProperties,
            jdbcProperties, attributeValues);
    }

    /**
     * @param type {@link DBType}
     * @param dialectName the name of the chosen {@link DBSQLDialect}.
     * @param dbVersion {@link Version} of the {@link DBAgent} to use
     * @param id the unique id of this session
     * @param driverDefinition {@link DBDriverDefinition}
     * @param connProperties {@link DBConnectionProperties}
     * @param knimeProperties {@link KNIMEDBProperties}
     * @param jdbcProperties {@link JdbcProperties}
     * @param attributeValues the {@linkplain Map mapping} of {@linkplain Attribute attribute} values.
     */
    public DefaultDBSessionInformation(final DBType type, final String dialectName, final Version dbVersion,
        final DBSessionID id, final DBDriverDefinition driverDefinition, final DBConnectionProperties connProperties,
        final KNIMEDBProperties knimeProperties, final JdbcProperties jdbcProperties,
        final Map<String, ? extends Serializable> attributeValues) {
        m_type = Objects.requireNonNull(type, "type");
        m_dialectName = Objects.requireNonNull(dialectName, "dialectName");
        m_dbVersion = Objects.requireNonNull(dbVersion, "dbVersion");
        m_id = Objects.requireNonNull(id, "id");
        m_driverDefinition = Objects.requireNonNull(driverDefinition, "driverDefinition");
        m_connProperties = Objects.requireNonNull(connProperties, "connProperties");
        m_knimeProperties = Objects.requireNonNull(knimeProperties, "knimeProperties");
        m_jdbcProperties = Objects.requireNonNull(jdbcProperties, "jdbcProperties");
        m_attributeValues = Objects.requireNonNull(attributeValues, "attributeValues").isEmpty()
            ? Collections.emptyMap() : Collections.unmodifiableMap(new HashMap<>(attributeValues));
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
    public String getDialectName() {
        return m_dialectName;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBSessionID getID() {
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
    public DBDriverDefinition getDriverDefinition() {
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

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, ? extends Serializable> getAttributeValues() {
        return m_attributeValues;
    }
}
