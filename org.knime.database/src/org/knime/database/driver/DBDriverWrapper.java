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
 *   Sep 26, 2017 (Tobias): created
 */
package org.knime.database.driver;

import java.sql.Driver;
import java.util.Objects;

import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.connection.JdbcProperties;

/**
 * The class that associates driver information with the driver class.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBDriverWrapper implements DBDriverProperties {

    private final AttributeCollection m_attributes;

    private final DBDriverDefinition m_driverDefinition;

    private final Driver m_driver;

    private final JdbcProperties m_jdbcProperties;

    private final URLTemplates m_urlTemplates;

    /**
     *
     * @param driverDefinition - the description of the driver
     * @param driver the driver object itself
     * @param attributes the {@linkplain Attribute attributes} to be overridden by the instance.
     * @param jdbcProperties - the JDBC properties
     * @param urlTemplates
     */
    public DBDriverWrapper(final DBDriverDefinition driverDefinition, final Driver driver,
        final AttributeCollection attributes, final JdbcProperties jdbcProperties,
        final URLTemplates urlTemplates) {
        validateInputParameters(driverDefinition, driver, attributes, jdbcProperties, urlTemplates);
        m_driverDefinition = driverDefinition;
        m_driver = driver;
        m_attributes = attributes;
        m_jdbcProperties = jdbcProperties;
        m_urlTemplates = urlTemplates;
    }

    private void validateInputParameters(final DBDriverDefinition driverDefinition, final Driver driver,
        final AttributeCollection attributes, final JdbcProperties jdbcProperties,
        final URLTemplates urlTemplates) {
        Objects.requireNonNull(driverDefinition, "driverDefinition");
        Objects.requireNonNull(driver, "driver");
        Objects.requireNonNull(attributes, "attributes");
        Objects.requireNonNull(jdbcProperties, "jdbcProperties");
        Objects.requireNonNull(urlTemplates, "urlTemplates");
    }

    /**
     * Gets the driver definition data member.
     *
     * @return {@link DBDriverDefinition} - the description of the driver
     */
    public DBDriverDefinition getDriverDefinition() {
        return m_driverDefinition;
    }

    /**
     * Gets the driver data member.
     *
     * @return an instance of the {@link Driver}
     */
    public Driver getDriver() {
        return m_driver;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public AttributeCollection getAttributes() {
        return m_attributes;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JdbcProperties getJdbcProperties() {
        return m_jdbcProperties;
    }

    /**
     * Gets the class loader associated with the driver member variable.
     *
     * @return a driver {@link ClassLoader}
     */
    public ClassLoader getClassLoader() {
        return (m_driver != null) ? m_driver.getClass().getClassLoader() : null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((m_driverDefinition == null) ? 0 : m_driverDefinition.hashCode());
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        DBDriverWrapper other = (DBDriverWrapper)obj;
        if (m_driverDefinition == null) {
            if (other.m_driverDefinition != null) {
                return false;
            }
        } else if (!m_driverDefinition.equals(other.m_driverDefinition)) {
            return false;
        }
        return true;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        return "DBDriverWrapper [m_driverDefinition=" + m_driverDefinition + ", m_driver=" + m_driver + "]";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public URLTemplates getURLTemplates() {
        return m_urlTemplates;
    }

}
