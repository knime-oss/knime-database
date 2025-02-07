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

package org.knime.database.testing.framework.db;

import static java.util.Collections.emptyList;
import static java.util.Collections.emptyMap;
import static org.knime.database.testing.framework.DBProperties.PASSWORD;
import static org.knime.database.testing.framework.DBProperties.USER;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.ICredentials;
import org.knime.core.node.workflow.VariableType;
import org.knime.database.DBType;
import org.knime.database.VariableContext;
import org.knime.database.attribute.Attribute;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.DatabaseBuilder;
import org.knime.database.testing.framework.validator.DBValidator;
import org.knime.database.util.DerivableProperties;

/**
 * Abstract database builder implementation.
 *
 * @param <B> the type of the {@link DatabaseBuilder}
 * @param <D> the type of the {@link Database}
 * @param <V> the type of the {@link DBValidator}
 *
 * @author Viktor Buria
 */
public abstract class AbstractBuilder<B extends DatabaseBuilder<B, D>, D extends Database<V>, V extends DBValidator>
    implements DatabaseBuilder<B, D> {


    /*
     * Copied over from org.knime.database.testing.framework.DBSessionTestHelper to avoid cyclic dependency.
     */
    private static final VariableContext EMPTY_VARIABLE_CONTEXT = new VariableContext() {

        @Override
        public ICredentials getCredentials(final String id) {
            throw new IllegalArgumentException("No credentials. Requested ID: " + id);
        }

        @Override
        public Collection<String> getCredentialsIds() {
            return emptyList();
        }

        @Override
        @Deprecated
        public Map<String, FlowVariable> getInputFlowVariables() {
            return emptyMap();
        }

        @Override
        public Map<String, FlowVariable> getInputFlowVariables(final VariableType<?>[] types) {
            return Collections.emptyMap();
        }

    };

    private final Database.ID m_id;

    private final DBType m_type;

    private final String m_dialect;

    private final DBDriverWrapper m_driver;

    private final Properties m_jdbcProperties = new Properties();

    private DBProperties m_dbProperties;

    /**
     * Constructor for the {@link AbstractBuilder} class.
     *
     * @param type the {@link DBType}
     * @param dialect the {@link DBSQLDialect} ID
     * @param driver the {@link DBDriverWrapper} ID
     */
    protected AbstractBuilder(final DBType type, final String dialect, final String driver) {
        m_type = Objects.requireNonNull(type, "database type");
        m_dialect = requireExistingDialect(dialect);
        m_driver = requireExistingDriver(driver);
        m_id = Database.id(m_type, m_dialect, m_driver.getDriverDefinition().getId());
    }

    /**
     * Gets the {@link DBProperties}.
     *
     * @return the dbProperties
     */
    protected DBProperties getDBProperties() {
        return m_dbProperties;
    }


    /**
     * Gets the database identifier.
     *
     * @return the database identifier
     */
    protected Database.ID getId() {
        return m_id;
    }

    /**
     * Gets the database type.
     *
     * @return the database type
     */
    protected DBType getType() {
        return m_type;
    }

    /**
     * Gets the database dialect ID.
     *
     * @return the database dialect ID
     */
    protected String getDialect() {
        return m_dialect;
    }

    /**
     * Gets the database driver ID.
     *
     * @return the database driver ID
     */
    protected DBDriverWrapper getDriver() {
        return m_driver;
    }

    /**
     * Gets the JDBC properties.
     *
     * @return the JDBC properties
     */
    protected Properties getJdbcProperties() {
        return m_jdbcProperties;
    }

    @Override
    public B withDBProperties(final DBProperties properties) {
        m_dbProperties = properties;
        withUser(properties.get(USER, getId()));
        withPassword(properties.get(PASSWORD, getId()));
        return self();
    }


    @Override
    public B withUser(final String user) {
        withJdbcProperty(Database.JDBC_PROPERTY_USER, Objects.requireNonNull(user, "user"));
        return self();
    }

    @Override
    public B withPassword(final String password) {
        withJdbcProperty(Database.JDBC_PROPERTY_PASSWORD, Objects.requireNonNull(password, "password"));
        return self();
    }

    @Override
    public B withJdbcProperty(final String key, final String value) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(value);
        m_jdbcProperties.put(key, value);
        return self();
    }

    @Override
    public B withJdbcProperties(final Attribute<DerivableProperties> props) {
        final Properties values = props.getValue().getDerivedProperties(EMPTY_VARIABLE_CONTEXT);
        m_jdbcProperties.putAll(values);
        return self();
    }

    @SuppressWarnings("unchecked")
    private B self() {
        return (B)this;
    }

    private String requireExistingDialect(final String dialect) {
        DBSQLDialectRegistry.getInstance().getFactory(m_type, dialect)
            .orElseThrow(() -> new IllegalArgumentException("SQL dialect not found: \"" + dialect + "\"."));
        return dialect;
    }

    private static DBDriverWrapper requireExistingDriver(final String driver) {
        Objects.requireNonNull(driver, "driver");
        return DBDriverRegistry.getInstance().getDriver(driver)
            .orElseThrow(() -> new IllegalArgumentException("Driver not found: \"" + driver + "\"."));
    }
}
