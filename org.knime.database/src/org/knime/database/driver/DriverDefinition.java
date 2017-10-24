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
package org.knime.database.driver;

import java.sql.Driver;
import java.util.Objects;

import org.apache.commons.lang3.Validate;
import org.knime.core.util.Version;
import org.knime.database.api.DBType;
import org.knime.database.api.DBTypeProvider;

/**
 * Container that holds information about a JDBC driver.
 *
 * @author Tobias Koetter, KNIME
 */
public class DriverDefinition implements DBTypeProvider {

    private final String m_name;

    private final Version m_version;

    private final String m_driverClass;

    private final DBType m_dbType;

    private final String m_description;

    /**
     * @param name - the name of the configuration
     * @param version - version of the database driver
     * @param driverClass - the interface driver class
     * @param dbType - the database flavor
     */
    public DriverDefinition(final String name, final Version version, final String driverClass, final DBType dbType, final String description) {
        Validate.notEmpty(name);
        Objects.requireNonNull(version);
        Validate.notEmpty(driverClass);
        Objects.requireNonNull(dbType);
        Objects.requireNonNull(description);

        m_name = name;
        m_version = version;
        m_driverClass = driverClass;
        m_dbType = dbType;
        m_description =  description;
    }

    /**
     * @return the unique name of the driver
     */
    public String getName() {
        return m_name;
    }

    /**
     * @return the driver {@link Version}
     */
    public Version getVersion() {
        return m_version;
    }

    /**
     * @return the Java class that implements {@link Driver}
     */
    public String getDriverClass() {
        return m_driverClass;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBType getDBType() {
        return m_dbType;
    }

    public String getDescription() {
        return m_description;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((m_dbType == null) ? 0 : m_dbType.hashCode());
        result = prime * result + ((m_driverClass == null) ? 0 : m_driverClass.hashCode());
        result = prime * result + ((m_name == null) ? 0 : m_name.hashCode());
        result = prime * result + ((m_version == null) ? 0 : m_version.hashCode());
        result = prime * result + ((m_description == null) ? 0 : m_description.hashCode());
        return result;
    }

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
        DriverDefinition other = (DriverDefinition)obj;
        if (m_dbType == null) {
            if (other.m_dbType != null) {
                return false;
            }
        } else if (!m_dbType.equals(other.m_dbType)) {
            return false;
        }
        if (m_driverClass == null) {
            if (other.m_driverClass != null) {
                return false;
            }
        } else if (!m_driverClass.equals(other.m_driverClass)) {
            return false;
        }
        if (m_name == null) {
            if (other.m_name != null) {
                return false;
            }
        } else if (!m_name.equals(other.m_name)) {
            return false;
        }
        if (m_version == null) {
            if (other.m_version != null) {
                return false;
            }
        } else if (!m_version.equals(other.m_version)) {
            return false;
        } else if (!m_description.equals(other.m_description)) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "DriverDefinition [m_name=" + m_name + ", m_version=" + m_version + ", m_driverClass=" + m_driverClass
            + ", m_dbType=" + m_dbType + ", m_description=" + m_description + "]";
    }
}
