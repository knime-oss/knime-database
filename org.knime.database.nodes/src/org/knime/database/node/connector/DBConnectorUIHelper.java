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
 *   Dec 11, 2017 (viktor): created
 */
package org.knime.database.node.connector;

import java.awt.Insets;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.connector.domain.DBDialectUI;
import org.knime.database.node.connector.domain.DBDriverUI;
import org.knime.database.node.connector.domain.DBTypeUI;

/**
 * Node dialog helper for the database connectors.
 *
 * @author Viktor Buria
 */
public final class DBConnectorUIHelper {

    /**
     * The common panel insets.
     */
    public static final Insets INSETS_PANEL = new Insets(0, 0, 4, 0);

    /**
     * The common label insets.
     */
    public static final Insets INSETS_LABEL = new Insets(0, 5, 0, 5);

    /**
     * The common field insets.
     */
    public static final Insets INSETS_FIELD = new Insets(5, 0, 5, 0);

    /**
     * The singleton instance of the reserved "default" database type.
     */
    public static final DBTypeUI DB_TYPE_DEFAULT = new DBTypeUI(DBType.DEFAULT);

    private static final DBTypeUI[] DB_TYPES;
    static {
        final Collection<DBType> dbTypes = DBTypeRegistry.getInstance().getRegisteredDBTypes();
        DB_TYPES = dbTypes.stream().map(DBTypeUI::new).sorted().toArray(DBTypeUI[]::new);
    }

    /**
     * Gets all the available database types.
     *
     * @return an array of {@link DBTypeUI} objects that contain the available database types.
     */
    public static DBTypeUI[] getDBTypes() {
        return DB_TYPES;
    }

    /**
     * Gets the default SQL dialect for a database type.
     *
     * @param dbTypeUI the {@link DBTypeUI} object that contains the database type.
     * @return a {@link DBDialectUI} object that contains the default dialect.
     */
    public static DBDialectUI getDefaultDialect(final DBTypeUI dbTypeUI) {
        final DBSQLDialectFactory defaultDialectFactory =
            DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(dbTypeUI.getDbType());
        return new DBDialectUI(defaultDialectFactory);
    }

    /**
     * Gets all the available SQL dialects for a database type.
     *
     * @param dbTypeUI the {@link DBTypeUI} object that contains the database type.
     * @return an array of {@link DBDialectUI} objects that contain the available dialects.
     */
    public static DBDialectUI[] getDBDialects(final DBTypeUI dbTypeUI) {
        final Collection<DBSQLDialectFactory> dialectFactories =
            DBSQLDialectRegistry.getInstance().getFactoriesFor(dbTypeUI.getDbType());
        return dialectFactories.stream().map(DBDialectUI::new).sorted().toArray(DBDialectUI[]::new);
    }

    /**
     * Gets non-default dialects for a database type.
     *
     * @param dbTypeUI the {@link DBTypeUI} object that contains the database type.
     * @return an array of {@link DBDialectUI} objects that contain the available, non fallback dialects.
     */
    public static DBDialectUI[] getNonDefaultDBDialects(final DBTypeUI dbTypeUI) {
        return Arrays.stream(getDBDialects(dbTypeUI))
            .filter(d -> !SQL92DBSQLDialect.NAME.equals(d.getDialectFactory().getName())).toArray(DBDialectUI[]::new);
    }

    /**
     * Gets all the available drivers for a database type.
     *
     * @param dbTypeUI database the {@link DBTypeUI} object that contains the database type.
     * @return an array of {@link DBDriverUI} objects that contain the available database drivers.
     */
    public static DBDriverUI[] getDBDrivers(final DBTypeUI dbTypeUI) {
        final List<DBDriverWrapper> drivers = DBDriverRegistry.getInstance().getDrivers(dbTypeUI.getDbType());
        return drivers.stream().map(DBDriverUI::new).sorted().toArray(DBDriverUI[]::new);
    }

    private DBConnectorUIHelper() {
        throw new UnsupportedOperationException();
    }

}
