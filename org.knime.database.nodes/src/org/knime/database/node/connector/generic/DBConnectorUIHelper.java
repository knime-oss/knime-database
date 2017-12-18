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
 *   11 но€б. 2017 г. (viktor): created
 */
package org.knime.database.node.connector.generic;

import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.database.api.session.DBType;
import org.knime.database.api.session.driver.DBDriverWrapper;
import org.knime.database.node.connector.generic.domain.DBDriverUI;
import org.knime.database.node.connector.generic.domain.DBTypeUI;
import org.knime.database.session.driver.DefaultDriverRegistry;

/**
 * Helper class for the DBConnector dialog to access the KNIME Database Framework methods
 *
 * @author Viktor Buria, KNIME
 */
public class DBConnectorUIHelper {

    /**
     * Find database type by name
     *
     * @param name of database type to search
     * @return database type
     */
    public static Optional<DBTypeUI> getDBTypeBy(final String name) {
        final DBType dbType =
            StringUtils.isBlank(name) ? null : DefaultDriverRegistry.getInstance().getRegisteredDBTypeBy(name);
        return dbType == null ? Optional.empty() : Optional.of(new DBTypeUI(dbType));
    }

    /**
     * Find database driver by name
     *
     * @param name of database type to search
     * @return database type
     */
    public static Optional<DBDriverUI> getDBDriverBy(final String name) {
        final DBDriverWrapper driver =
            StringUtils.isBlank(name) ? null : DefaultDriverRegistry.getInstance().getDriver(name);
        return driver == null ? Optional.empty() : Optional.of(new DBDriverUI(driver));
    }

    /**
     * Find all available database types
     *
     * @return database types
     */
    public static DBTypeUI[] getDBTypes() {
        final List<DBType> dbTypes = DefaultDriverRegistry.getInstance().getRegisteredDBTypes();
        return dbTypes.stream().map(DBTypeUI::new).sorted().toArray(size -> new DBTypeUI[size]);
    }

    /**
     * Find all database drivers by database type
     *
     * @param dbTypeUI database type
     * @return database drivers
     */
    public static DBDriverUI[] getDBDriversBy(final DBTypeUI dbTypeUI) {
        final DBType dbType = DefaultDriverRegistry.getInstance().getRegisteredDBTypeBy(dbTypeUI.getName());
        final List<DBDriverWrapper> drivers = DefaultDriverRegistry.getInstance().getDrivers(dbType);
        return drivers.stream().map(DBDriverUI::new).sorted().toArray(size -> new DBDriverUI[size]);
    }

}
