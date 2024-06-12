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

package org.knime.database.driver;

import java.sql.Driver;
import java.util.Objects;

import org.apache.commons.lang3.Validate;
import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.DBTypeProvider;

/**
 * Container that holds information about a JDBC driver.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBDriverDefinition implements Comparable<DBDriverDefinition>, DBTypeProvider {
    /**
     * The possible origins of {@linkplain DBDriverDefinition driver definition}.
     *
     * @author Noemi Balassa
     */
    public enum Origin {
            /**
             * The driver's origin is a node configuration (or test case).
             */
            CONFIG,
            /**
             * The driver's origin is an extension.
             */
            EXTENSION,
            /**
             * The driver's origin is a definition in the user preferences.
             */
            USER,
            /**
             * The driver's origin is a definition in the default user preferences. The default preferences may come
             * from e.g. a server managed profile.
             */
            USER_DEFAULT,
            /**
             * The driver's origin is not known. This value can be used for backward compatibility, when origin is
             * missing from the old data.
             */
            UNKNOWN,
    }

    private final DBType m_dbType;

    private final String m_description;

    private final String m_driverClass;

    private final String m_id;

    private final String m_name;

    private final Origin m_origin;

    private final Version m_version;

    private boolean m_deprecated;

    /**
     * Constructs a {@link DBDriverDefinition}.
     *
     * @param id the ID of the database driver
     * @param name the name of the database driver
     * @param version the version of the database driver
     * @param driverClass the interface driver class
     * @param dbType the database flavor
     * @param description the driver description
     * @param origin the {@linkplain Origin origin} of the driver definition.
     * @deprecated use {@link #DBDriverDefinition(String, String, Version, String, DBType, String, Origin, boolean)}
     * instead
     */
    @Deprecated
    public DBDriverDefinition(final String id, final String name, final Version version, final String driverClass,
        final DBType dbType, final String description, final Origin origin) {
        this(id, name, version, driverClass, dbType, description, origin, false);
    }
    /**
     * Constructs a {@link DBDriverDefinition}.
     *
     * @param id the ID of the database driver
     * @param name the name of the database driver
     * @param version the version of the database driver
     * @param driverClass the interface driver class
     * @param dbType the database flavor
     * @param description the driver description
     * @param origin the {@linkplain Origin origin} of the driver definition.
     * @param deprecated flag that indicates if the driver is deprecated or not
     * @since 5.3
     */
    public DBDriverDefinition(final String id, final String name, final Version version, final String driverClass,
        final DBType dbType, final String description, final Origin origin, final boolean deprecated) {
        m_id = Validate.notEmpty(id);
        m_name = Validate.notEmpty(name);
        m_version = Objects.requireNonNull(version, "version");
        m_driverClass = Validate.notEmpty(driverClass);
        m_dbType = Objects.requireNonNull(dbType, "dbType");
        m_description = description;
        m_origin = Objects.requireNonNull(origin, "origin");
        m_deprecated = deprecated;
    }

    @Override
    public int compareTo(final DBDriverDefinition other) {
        // The order of comparisons is important for driver lookup.
        int result = Boolean.compare(this.m_deprecated, other.m_deprecated);
        if (result == 0) {
            result = this.m_driverClass.compareTo(other.m_driverClass);
            if (result == 0) {
                //sort version in descending order
                result = other.m_version.compareTo(this.m_version);
                if (result == 0) {
                    result = this.m_name.compareTo(other.m_name);
                    if (result == 0) {
                        result = this.m_id.compareTo(other.m_id);
                    }
                }
            }
        }
        return result;
    }

    /**
     * Gets the ID of the driver.
     *
     * @return the ID of the driver
     */
    public String getId() {
        return m_id;
    }

    /**
     * Gets the name of the driver.
     *
     * @return the name of the driver
     */
    public String getName() {
        return m_name;
    }

    /**
     * Gets the driver {@link Version}.
     *
     * @return the driver {@link Version}
     */
    public Version getVersion() {
        return m_version;
    }

    /**
     * Gets the Java class that implements {@link Driver}.
     *
     * @return the Java class that implements {@link Driver}
     */
    public String getDriverClass() {
        return m_driverClass;
    }

    @Override
    public DBType getDBType() {
        return m_dbType;
    }

    /**
     * Gets the description of the driver.
     *
     * @return the description of the driver
     */
    public String getDescription() {
        return m_description;
    }

    /**
     * Gets the {@linkplain Origin origin} of this {@link DBDriverDefinition}.
     *
     * @return the {@linkplain Origin origin} of this {@link DBDriverDefinition}.
     */
    public Origin getOrigin() {
        return m_origin;
    }

    /**
     * Indicates if a driver is deprecated and a corresponding warning should be show.
     *
     * @return <code>true</code> if the driver is deprecated otherwise <code>false</code>
     * @since 5.3
     */
    public boolean isDeprecated() {
        return m_deprecated;
    }

    @Override
    public int hashCode() {
        return Objects.hash(m_dbType, m_driverClass, m_id, m_version, m_deprecated);
    }

    /**
     * {@inheritDoc}
     * <p>
     * The following fields are required to be equal:
     * </p>
     * <ul>
     * <li>{@link #getDBType() dbType}</li>
     * <li>{@link #getDriverClass() driverClass}</li>
     * <li>{@link #getName() name}</li>
     * <li>{@link #getVersion() version}</li>
     * <li>{@link #isDeprecated() deprecated}</li>
     * </ul>
     */
    @Override
    public boolean equals(final Object object) {
        if (this == object) {
            return true;
        }
        if (object == null || getClass() != object.getClass()) {
            return false;
        }
        final DBDriverDefinition other = (DBDriverDefinition)object;
        return (m_dbType == null ? other.m_dbType == null : m_dbType.equals(other.m_dbType))
            && (m_driverClass == null ? other.m_driverClass == null : m_driverClass.equals(other.m_driverClass))
            && (m_id == null ? other.m_id == null : m_id.equals(other.m_id))
            && (m_version == null ? other.m_version == null : m_version.equals(other.m_version))
            && m_deprecated == other.m_deprecated;
    }

    @Override
    public String toString() {
        return "DBDriverDefinition(id=" + m_id + ", name=" + m_name + ", version=" + m_version + ", driverClass="
            + m_driverClass + ", dbType=" + m_dbType + ", description=" + m_description + ", origin=" + m_origin
            + ", deprecated=" + m_deprecated + ")";
    }
}
