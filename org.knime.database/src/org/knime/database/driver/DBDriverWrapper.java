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

package org.knime.database.driver;

import static java.util.Objects.requireNonNull;

import java.nio.file.Path;
import java.sql.Driver;
import java.util.Collection;
import java.util.Optional;

import org.knime.core.node.NodeLogger;
import org.knime.core.node.message.Message;
import org.knime.core.util.Version;
import org.knime.database.attribute.AttributeCollection;

/**
 * The class that associates driver information with the driver class.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBDriverWrapper implements DBDriver, DBDriverProperties {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBDriverWrapper.class);

    private final AttributeCollection m_attributes;

    private final Driver m_driver;

    private final ClassLoader m_driverClassLoader;

    private final DBDriverDefinition m_driverDefinition;

    private final Collection<Path> m_driverFiles;

    private final String m_urlTemplate;

    private final boolean m_deprecated;

    private final Optional<Message> m_deprecatedMessage;

    private final boolean m_showInGenericConnector;

    /**
     * Constructs a new {@link DBDriverWrapper} object.
     *
     * @param locator the {@linkplain DBDriverLocator driver locator}.
     * @param driverFiles the collection of the paths that locate the driver's files.
     * @param driver the instantiated {@link Driver}.
     * @throws NullPointerException if {@code locator} or {@code driver} is {@code null}.
     */
    public DBDriverWrapper(final DBDriverLocator locator, final Collection<Path> driverFiles, final Driver driver) {
        requireNonNull(locator, "locator");
        m_driverFiles = requireNonNull(driverFiles, "driverFiles");
        m_driver = requireNonNull(driver, "driver");
        m_driverDefinition = new DBDriverDefinition(locator.getDriverId(), locator.getDriverName(),
            new Version(driver.getMajorVersion(), driver.getMinorVersion(), 0), locator.getDriverClassName(),
            locator.getDBType(), "", locator.getOrigin(), locator.isDeprecated());
        m_driverClassLoader = driver.getClass().getClassLoader();
        m_attributes = locator.getAttributes();
        m_urlTemplate = locator.getURLTemplate();
        m_deprecated = locator.isDeprecated();
        m_deprecatedMessage = locator.getDeprecatedMessage();
        m_showInGenericConnector = locator.showInGenericConnector();

    }

    @Override
    public AttributeCollection getAttributes() {
        return m_attributes;
    }

    /**
     * Gets the class loader associated with the driver member variable.
     *
     * @return a driver {@link ClassLoader}
     */
    public ClassLoader getClassLoader() {
        return m_driverClassLoader;
    }

    /**
     * Gets the driver data member.
     *
     * @return an instance of the {@link Driver}
     */
    public Driver getDriver() {
        return m_driver;
    }

    @Override
    public Optional<Class<?>> getDriverClass(final String name, final boolean initialize) {
        try {
            return Optional.of(Class.forName(name, initialize, m_driverClassLoader));
        } catch (final ClassNotFoundException notFoundException) {
            LOGGER.debugWithFormat("Driver class not found: \"%s\"", name);
            return Optional.empty();
        }
    }

    @Override
    public DBDriverDefinition getDriverDefinition() {
        return m_driverDefinition;
    }

    @Override
    public Collection<Path> getDriverFiles() {
        return m_driverFiles;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((m_driverDefinition == null) ? 0 : m_driverDefinition.hashCode());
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
        final DBDriverWrapper other = (DBDriverWrapper)obj;
        if (m_driverDefinition == null) {
            if (other.m_driverDefinition != null) {
                return false;
            }
        } else if (!m_driverDefinition.equals(other.m_driverDefinition)) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "DBDriverWrapper [m_driverDefinition=" + m_driverDefinition + ", m_driver=" + m_driver + "]";
    }

    @Override
    public String getURLTemplate() {
        return m_urlTemplate;
    }

    @Override
    public boolean isDeprecated() {
        return m_deprecated;
    }

    @Override
    public Optional<Message> getDeprecatedMessage() {
        return m_deprecatedMessage;
    }

    /**
     * Indicates if a driver should be shown in the generic DB Connector node and not only in its dedicated
     * connector node e.g. BigQuery Connector
     *
     * @return <code>true</code> if the driver should be shown in the generic connector node
     * @since 5.3
     */
    public boolean showInGenericConnector() {
        return m_showInGenericConnector;
    }
}
