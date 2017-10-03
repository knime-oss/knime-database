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
package org.knime.database.drivers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.knime.core.util.Version;
import org.knime.database.api.DBType;

/**
 *
 * @author Tamas_Pacsay
 */
public class DBDriverSearchTree {

//    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBDriverSearchTree.class);

    private Map<String, DBDriverWrapper> m_nameToWrapper = new HashMap<>();
    private Map<String, SortedMap<Version, DBDriverWrapper>> m_driverClassToWrapperOrdByVersion = new HashMap<>();

    private Map<DBType, SortedMap<Version, DBDriverWrapper>> m_typeToWrapperOrdByVersion = new HashMap<>();

    /**
     * Driver information read from the extension point as a registration information source.
     *
     * @param dBDriverWrapper : information got from extension point
     */
    public void addDriver( final DBDriverWrapper dBDriverWrapper) {

        boolean inParamsOk = dBDriverWrapper != null && checkParams( dBDriverWrapper.getDriverDefinition());

        if ( inParamsOk ) {
            //        LOGGER.warnWithFormat( "addDriver() : dBDriverWrapper = %s.", dBDriverWrapper);

            // Add to the map that associates driver name to driver wrappers.
            if ( m_nameToWrapper.putIfAbsent(dBDriverWrapper.getDriverDefinition().getName(), dBDriverWrapper) != null ) {
                //            LOGGER.warnWithFormat( "addDriver() : duplicate driver definition %s (skipped). END", dBDriverWrapper.getDriverDefinition().getName());

                return;
            }

            // Add to the map that associates driver names to driver wrappers ordered by version.
            SortedMap<Version, DBDriverWrapper> versionToWrapperSortByVersion = m_driverClassToWrapperOrdByVersion.get( dBDriverWrapper.getDriverDefinition().getDriverClass());
            if ( versionToWrapperSortByVersion == null ) {
                versionToWrapperSortByVersion = new TreeMap<>();

                versionToWrapperSortByVersion.put( dBDriverWrapper.getDriverDefinition().getVersion(), dBDriverWrapper);

                m_driverClassToWrapperOrdByVersion.put( dBDriverWrapper.getDriverDefinition().getDriverClass(), versionToWrapperSortByVersion);
            }
            else {
                if ( versionToWrapperSortByVersion.putIfAbsent( dBDriverWrapper.getDriverDefinition().getVersion(), dBDriverWrapper) != null ) {
                    // Class name with same name AND same version exists already (for different driver definition -> configuration error)
                    // Skip & delete driver name from other map as well

                    m_nameToWrapper.remove( dBDriverWrapper.getDriverDefinition().getName());

                    //                LOGGER.warnWithFormat( "addDriver() : duplicate driver definition %s (skipped). END", dBDriverWrapper.getDriverDefinition().getName());

                    return;
                }
            }

            // Add to map that associates DBType to driver wrappers ordered by version.
            SortedMap<Version, DBDriverWrapper> versionToWrapperSortByVersionType = m_typeToWrapperOrdByVersion.get( dBDriverWrapper.getDriverDefinition().getDBType());
            if ( versionToWrapperSortByVersionType == null ) {
                versionToWrapperSortByVersion = new TreeMap<>();

                versionToWrapperSortByVersion.put( dBDriverWrapper.getDriverDefinition().getVersion(), dBDriverWrapper);

                m_typeToWrapperOrdByVersion.put( dBDriverWrapper.getDriverDefinition().getDBType(), versionToWrapperSortByVersion);
            }
            else {
                if ( versionToWrapperSortByVersionType.putIfAbsent( dBDriverWrapper.getDriverDefinition().getVersion(), dBDriverWrapper) != null ) {
                    // Class name with same DBType AND same version exists already (for different driver definition -> configuration error)
                    // Skip & delete driver name from other map as well

                    m_nameToWrapper.remove( dBDriverWrapper.getDriverDefinition().getName());

                    SortedMap<Version, DBDriverWrapper> versionToWrapperSortByVersion2 = m_driverClassToWrapperOrdByVersion.get( dBDriverWrapper.getDriverDefinition().getDriverClass());

                    if ( versionToWrapperSortByVersion2 != null ) {
                        // Removal does not create inconsistency as it was possible to get here only if the version to class name to wrapper had been added
                        versionToWrapperSortByVersion2.remove( dBDriverWrapper.getDriverDefinition().getVersion());
                    }

                    //                LOGGER.warnWithFormat( "addDriver() : duplicate driver definition %s (skipped). END", dBDriverWrapper.getDriverDefinition().getName());

                    return;
                }
            }
        }
    }


    /**
     * Driver information added by the user.
     *
     * @param dBDriverWrapper : information got from extension point
     */
    public void registerDriver(final DriverDefinition driverDefinition) {
        //TODO: Implement me ?
        //        LOGGER.errorWithFormat( "registerDriver() : %s not implemented (yet)", driverDefinition);

        throw new UnsupportedOperationException();
    }

    /**
     * Searches for a driver following the rules of the Driver Lookup Tree.
     *
     * @param definition the {@link DriverDefinition} null fields, these field correspond to *.
     * @return {@link DBDriverWrapper} in case of error null will be returned
     */
    public DBDriverWrapper getDriver(final DriverDefinition definition) {
        //        LOGGER.debugWithFormat( "getDriver() : %s", definition);

        boolean inParamsOk = checkParams( definition);

        if ( inParamsOk ) {
            DBDriverWrapper dbDriverWrapper = m_nameToWrapper.get( definition.getName());
            if ( dbDriverWrapper != null ) {
                if ( definition.getDriverClass().equals(dbDriverWrapper.getDriverDefinition().getDriverClass())
                     && definition.getDBType().equals(dbDriverWrapper.getDriverDefinition().getDBType()) ) {
                    return dbDriverWrapper;
                }

                //                LOGGER.errorWithFormat( "getDriver() : no suitable driver found for %s. END", definition);

                return null;
            }
            else {
                // No definition found with this configuration name : try to get one with same DBType & class name
                SortedMap<Version, DBDriverWrapper> versionToDriverDefOrderByVersion =  m_typeToWrapperOrdByVersion.get( definition.getDBType());

                if ( versionToDriverDefOrderByVersion == null ) {
                    //                    LOGGER.errorWithFormat( "getDriver() : no driver found for DBType %s. END", definition.getDBType().getType());

                    return null;
                }
                else {
                    // Check if for the specified DBType corresponding class name exists

                    List<DBDriverWrapper> versionsWithSameClass = versionToDriverDefOrderByVersion.values()
                            .stream()
                            .filter( dBDriverWrapper -> definition.getDriverClass().equals( dBDriverWrapper.getDriverDefinition().getDriverClass()))
                            .collect( Collectors.toList());

                    if ( versionsWithSameClass == null || versionsWithSameClass.isEmpty() ) {
                        return null;
                    }

                    Optional<DBDriverWrapper> sameTypeClassVersionOptional = versionsWithSameClass.stream().filter(dBDriverWrapper -> dBDriverWrapper.getDriverDefinition().getVersion().equals( definition.getVersion())).findFirst();

                    if ( sameTypeClassVersionOptional.isPresent() ) {
                        //                        LOGGER.debugWithFormat( "getDriver() : exact type / class / version match. END");

                        return sameTypeClassVersionOptional.get();
                    }
                    else {
                        DBDriverWrapper dbDriverWrapperWithHighestVersion = versionsWithSameClass.get( versionsWithSameClass.size()-1);
                        // Required version not found -> take the highest available (with warning)
                        //                        LOGGER.warnWithFormat( "getDriver() : no exact version match possible. Required : %s, found : %s. END",  definition.getVersion(), dbDriverWrapperWithHighestVersion.getDriverDefinition().getVersion());

                        // versionsWithSameClass cannot be empty, so -1 is OK
                        return dbDriverWrapperWithHighestVersion;
                    }
                }
            }
        }

        //        LOGGER.errorWithFormat( "getDriver() : Error in params -> null. END");

        return null;
    }

    private boolean checkParams(final DriverDefinition definition) {
        if ( definition == null ) {
            return false;
        }

        if ( definition.getName() == null   || "".equals(definition.getName())) {
            return false;
        }

        if ( definition.getDBType() == null ) {
            return false;
        }

        if ( definition.getDriverClass() == null || "".equals(definition.getDriverClass())) {
            return false;
        }

        if ( definition.getDBType() == null ) {
            return false;
        }

        return true;
    }

    /**
     * @param type the {@link DBType}
     * @return all {@link DriverDefinition}s that are compatible with the given {@link DBType}
     */
    public List<DBDriverWrapper> getDriver(final DBType type) {
       List<DBDriverWrapper> orderedListOfWrappersForTheType = new ArrayList<>();

       SortedMap<Version,DBDriverWrapper> versionToWrapperMap = m_typeToWrapperOrdByVersion.get( type);

       if ( versionToWrapperMap != null ) {
           orderedListOfWrappersForTheType.addAll( versionToWrapperMap.values());
       }

       return orderedListOfWrappersForTheType;
    }

    /**
     * @param type the {@link DBType}
     * @return the {@link DriverDefinition} with the highest version that is compatible with the given {@link DBType}
     */
    public DBDriverWrapper getLatestDriver(final DBType type) {
       SortedMap<Version,DBDriverWrapper> versionToWrapperMap = m_typeToWrapperOrdByVersion.get( type);
       Object[] wrappersForTheType = versionToWrapperMap.values().toArray();

       return (DBDriverWrapper)wrappersForTheType[wrappersForTheType.length-1];
    }
}