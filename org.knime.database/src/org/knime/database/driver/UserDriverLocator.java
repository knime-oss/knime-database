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

import static java.util.Collections.emptySet;
import static java.util.Collections.unmodifiableSet;
import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.stripToEmpty;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_TRANSACTION_ENABLED;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import org.knime.database.DBType;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.driver.DBDriverDefinition.Origin;

/**
 * An immutable driver locator defined by a user, not an extension.
 *
 * @author Noemi Balassa
 */
public class UserDriverLocator extends AbstractDriverLocator {
    private static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder =
            AttributeCollection.builder(DBConnectionManagerAttributes.getAttributes());
        builder.add(Accessibility.EDITABLE, ATTRIBUTE_TRANSACTION_ENABLED);
        ATTRIBUTES = builder.build();
    }

    private final DBType m_dbType;

    private final String m_driverClassName;

    private final String m_driverDescription;

    private final String m_driverId;

    private final String m_driverName;

    private final Set<String> m_driverPaths;

    private final Origin m_origin;

    private final String m_urlTemplate;

    private final String m_version;

    /**
     * Constructs a {@link UserDriverLocator} object.
     *
     * @param driverId the ID of the driver.
     * @param driverName the name of the driver.
     * @param driverPaths the {@link Collection} of driver path strings.
     * @param driverClassName the name of the {@link java.sql.Driver Driver} class.
     * @param dbType the database type of the driver.
     * @param description the description of the driver.
     * @param urlTemplate the URL template of the driver.
     * @param version the version of the driver.
     * @param origin the {@linkplain Origin origin} of the driver.
     * @throws IllegalArgumentException if {@code origin} is not either {@link Origin#USER USER} or
     *             {@link Origin#USER_DEFAULT USER_DEFAULT}.
     * @throws NullPointerException if {@code driverPaths} or {@code origin} is {@code null}.
     */
    public UserDriverLocator(final String driverId, final String driverName, final Collection<String> driverPaths,
        final String driverClassName, final DBType dbType, final String description, final String urlTemplate,
        final String version, final Origin origin) {
        super(ATTRIBUTES);
        m_driverId = driverId;
        m_driverName = driverName;
        m_driverPaths = requireNonNull(driverPaths, "driverPaths").isEmpty() ? emptySet()
            : unmodifiableSet(new LinkedHashSet<>(driverPaths));
        m_driverClassName = driverClassName;
        m_dbType = dbType;
        m_driverDescription = description;
        m_urlTemplate = stripToEmpty(urlTemplate);
        m_version = version == null ? "" : version;
        if (requireNonNull(origin, "origin") != Origin.USER && origin != Origin.USER_DEFAULT) {
            throw new IllegalArgumentException("Invalid user driver origin: " + origin.name());
        }
        m_origin = requireNonNull(origin, "origin");
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        final UserDriverLocator other = (UserDriverLocator)obj;
        return Objects.equals(m_driverId, other.m_driverId);
    }

    @Override
    public DBType getDBType() {
        return m_dbType;
    }

    @Override
    public String getDriverClassName() {
        return m_driverClassName;
    }

    /**
     * Gets the description of the located driver.
     *
     * @return the description of the located driver.
     */
    public String getDriverDescription() {
        return m_driverDescription;
    }

    @Override
    public String getDriverId() {
        return m_driverId;
    }

    @Override
    public String getDriverName() {
        return m_driverName;
    }

    /**
     * Gets the {@link Collection} of driver path strings.
     *
     * @return an unmodifiable {@link Collection} of the paths of files and directories that contain driver classes.
     */
    @Override
    public Collection<String> getDriverPaths() {
        return m_driverPaths;
    }

    @Override
    public Origin getOrigin() {
        return m_origin;
    }

    @Override
    public String getURLTemplate() {
        return m_urlTemplate;
    }

    /**
     * Gets the version of the located driver.
     *
     * @return the version of the located driver or the {@linkplain String#isEmpty() empty} string, but never
     *         {@code null}.
     */
    public String getVersion() {
        return m_version;
    }

    @Override
    public int hashCode() {
        return Objects.hash(m_driverId);
    }
}
