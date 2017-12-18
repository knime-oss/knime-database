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
 *   Oct 3, 2017 (Tamas_Pacsay): created
 */
package org.knime.database.session.driver;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.knime.core.node.NodeLogger;
import org.knime.core.util.Version;
import org.knime.database.api.session.DBType;
import org.knime.database.api.session.driver.DBDriverWrapper;
import org.knime.database.api.session.driver.DriverDefinition;

/**
 *
 * @author Tamas_Pacsay
 */
public class DBDriverSearchTree {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBDriverSearchTree.class);

    private final Map<DriverDefinition, DBDriverWrapper> m_driverMap = new ConcurrentHashMap<>();

    /**
     * Driver information read from the extension point as a registration information source.
     *
     * @param driverWrapper : information got from extension point
     */
    public void addDriver(final DBDriverWrapper driverWrapper) {
        Objects.requireNonNull(driverWrapper, "DriverWrapper should not be null");
        final DriverDefinition driverDefinition = driverWrapper.getDriverDefinition();

        if (isDriverNameRegisteredAlready(driverDefinition)) {
            LOGGER.errorWithFormat("addDriver() : driver with the name %s already exists.", driverDefinition.getName());
        } else {
            final DBDriverWrapper previousDriver = m_driverMap.put(driverDefinition, driverWrapper);
            if (previousDriver != null) {
                LOGGER.warnWithFormat("addDriver() : duplicate driver definition %s detected.",
                    driverDefinition.getName());
            }
        }
    }

    private boolean isDriverNameRegisteredAlready(final DriverDefinition definition) {
        return m_driverMap.keySet().stream().filter(df -> definition.getName().equals(df.getName())).findFirst()
            .isPresent();
    }

    /**
     * Searches for a driver by provided driver name.
     *
     * @param driverName The name of registered driver
     * @return a registered {@link DBDriverWrapper} instance or null otherwise
     */
    public DBDriverWrapper getDriverByName(final String driverName) {
        final Optional<DriverDefinition> driverDefinition =
            m_driverMap.keySet().stream().filter(df -> driverName.equals(df.getName())).findFirst();
        return driverDefinition.isPresent() ? m_driverMap.get(driverDefinition.get()) : null;
    }

    /**
     * Searches for a driver following the rules of the Driver Lookup Tree.
     *
     * @param definition the {@link DriverDefinition} null fields, these field correspond to *.
     * @return {@link DBDriverWrapper} in case of error null will be returned
     */
    public DBDriverWrapper getDriver(final DriverDefinition definition) {
        DBDriverWrapper driver = m_driverMap.get(definition);
        if (driver == null) {
            driver = getDriverByName(definition);

            if (driver == null) {
                driver = getDriverWhenDriverNameNotFound(definition);
            }
        }

        return driver;
    }

    private DBDriverWrapper getDriverByName(final DriverDefinition definition) {
        DBDriverWrapper driver = null;
        final Optional<DriverDefinition> definitionByName =
            m_driverMap.keySet().stream().filter(df -> definition.getName().equals(df.getName())).findFirst();
        if (definitionByName.isPresent()) {
            if (isDefinitionsEqualByTypeAndDriverClass(definition, definitionByName.get())) {
                driver = m_driverMap.get(definitionByName.get());
            } else {
                LOGGER.errorWithFormat(
                    "getDriver() : driver found for Name %s but has other DBType %s and DriverClass %s.",
                    definition.getName(), definition.getDBType().getName(), definition.getDriverClass());
            }
        }

        return driver;
    }

    private boolean isDefinitionsEqualByTypeAndDriverClass(final DriverDefinition definition,
        final DriverDefinition definitionByName) {
        return definition.getDBType().equals(definitionByName.getDBType())
            && definition.getDriverClass().equals(definitionByName.getDriverClass());
    }

    private DBDriverWrapper getDriverWhenDriverNameNotFound(final DriverDefinition definition) {
        final List<DriverDefinition> definitionsByTypeAndDriverClass =
            getDriverDefinitionBy(definition.getDBType(), definition.getDriverClass());
        final Version version = definition.getVersion();
        DBDriverWrapper driver = null;
        if (!definitionsByTypeAndDriverClass.isEmpty()) {

            final DriverDefinition definitionWithSameVersion = definitionsByTypeAndDriverClass.stream()
                .filter(df -> version.equals(df.getVersion())).findFirst().orElse(null);
            if (definitionWithSameVersion != null) {
                driver = m_driverMap.get(definitionWithSameVersion);
            } else {
                driver = getLatestDriver(definition.getDBType());
                LOGGER.warnWithFormat(
                    "getDriver() : driver found with DBType %s and DriverClass %s but with other Version %s.",
                    definition.getDBType().getName(), definition.getDriverClass(), definition.getVersion());
            }

        } else {
            LOGGER.errorWithFormat("getDriver() : no driver found for DBType %s and DriverClass %s.",
                definition.getDBType().getName(), definition.getDriverClass());
        }
        return driver;
    }

    private List<DriverDefinition> getDriverDefinitionBy(final DBType type, final String driverClass) {
        return m_driverMap.keySet().stream()
            .filter(df -> type.equals(df.getDBType()) && driverClass.equals(df.getDriverClass()))
            .collect(Collectors.toList());
    }

    /**
     * @param type the {@link DBType}
     * @return all {@link DriverDefinition}s that are compatible with the given {@link DBType}
     */
    public List<DBDriverWrapper> getDrivers(final DBType type) {
        Objects.requireNonNull(type, "The DBType should not be NULL");
        return m_driverMap.entrySet().stream().filter(entry -> type.equals(entry.getKey().getDBType()))
            .map(entry -> entry.getValue()).collect(Collectors.toList());
    }

    private static final Comparator<DBDriverWrapper> LATEST_VERSION_FIRST_COMPARATOR =
        (d1, d2) -> d2.getDriverDefinition().getVersion().compareTo(d1.getDriverDefinition().getVersion());

    /**
     * @param type the {@link DBType}
     * @return the {@link DriverDefinition} with the highest version that is compatible with the given {@link DBType}
     */
    public DBDriverWrapper getLatestDriver(final DBType type) {
        Objects.requireNonNull(type, "The DBType should not be NULL");
        final List<DBDriverWrapper> drivers = getDrivers(type);
        drivers.sort(LATEST_VERSION_FIRST_COMPARATOR);
        final DBDriverWrapper driver = (drivers.isEmpty()) ? null : drivers.get(0);
        return driver;
    }

    /**
     * @return registered DB Types
     */
    public List<DBType> getDBTypes() {
        return m_driverMap.keySet().stream().map(definition -> definition.getDBType()).distinct()
            .collect(Collectors.toList());
    }
}