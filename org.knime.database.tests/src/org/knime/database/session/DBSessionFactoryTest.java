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
package org.knime.database.session;

import static java.util.Collections.emptyMap;
import static java.util.Objects.requireNonNull;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assume.assumeTrue;
import static org.knime.database.testing.framework.DBSessionTestHelper.EMPTY_VARIABLE_CONTEXT;
import static org.knime.database.testing.framework.DatabaseRegistry.getFirstAvailableDatabaseOf;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;

import java.util.Optional;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.util.Version;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.connection.UserDBConnectionController;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverDefinition.Origin;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.session.impl.DBSessionFactory;
import org.knime.database.session.impl.DefaultDBSessionInformation;
import org.knime.database.testing.framework.AbstractTest;
import org.knime.database.testing.framework.Database;

/**
 * Database session creation tests.
 *
 * @author Noemi Balassa
 */
@SuppressWarnings("javadoc")
public class DBSessionFactoryTest extends AbstractTest {
    private static DBSessionInformation createSessionInformation(final Database<?> database,
        final DBDriverDefinition driverDefinition) {
        requireNonNull(database, "database");
        requireNonNull(driverDefinition, "driverDefinition");
        final DBConnectionController connectionController = new UserDBConnectionController(database.getUrl(),
            AuthenticationType.USER_PWD, database.getUser(), database.getPassword(), null, null);
        return new DefaultDBSessionInformation(database.getType(), database.getDialect(), driverDefinition,
            connectionController, emptyMap());
    }

    @Rule
    public final ExpectedException m_expectedException = ExpectedException.none();

    @Test
    public void shouldThrowIllegalArgumentException_whenDriverCannotBeFound() throws Exception {
        // Given
        final Optional<Database<?>> db = getFirstAvailableDatabaseOf(H2.DB_TYPE);
        assumeTrue(db.isPresent());
        final Database<?> database = db.get();
        final DBDriverDefinition driverDefinition = new DBDriverDefinition("missing", "Missing", new Version(1, 0, 0),
            "no.such.ClassExists", H2.DB_TYPE, "", Origin.CONFIG);
        final DBSessionInformation sessionInformation = createSessionInformation(database, driverDefinition);
        // Expect
        m_expectedException.expect(IllegalArgumentException.class);
        m_expectedException.expectMessage(is("Database driver could not be found: \"missing\""));
        // When
        try (CloseableDBSession session =
                DBSessionFactory.create(sessionInformation, EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            // Nothing to do.
        }
    }

    @Test
    public void shouldThrowIllegalArgumentException_whenDriverIsNotCompatible() throws Exception {
        // Given
        final Optional<Database<?>> h2 = getFirstAvailableDatabaseOf(H2.DB_TYPE);
        assumeTrue(h2.isPresent());
        final Optional<Database<?>> sqLite = getFirstAvailableDatabaseOf(SQLite.DB_TYPE);
        assumeTrue(sqLite.isPresent());
        final Database<?> h2Database = h2.get();
        final Database<?> sqLiteDatabase = sqLite.get();
        final DBSessionInformation sessionInformation =
                createSessionInformation(sqLiteDatabase, h2Database.getDriver().getDriverDefinition());
        // Expect
        m_expectedException.expect(IllegalArgumentException.class);
        m_expectedException
        .expectMessage(is("Database driver \"H2\" is not compatible with the database type \"SQLite\"."));
        // When
        try (CloseableDBSession session =
                DBSessionFactory.create(sessionInformation, EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            // Nothing to do.
        }
    }
}
