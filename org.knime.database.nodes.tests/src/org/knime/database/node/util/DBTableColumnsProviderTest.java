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
 */
package org.knime.database.node.util;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.SQLException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.TestConstants;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.webui.dbtableselection.DBTableSelection.SchemaNameValueRef;
import org.knime.database.node.webui.dbtableselection.DBTableSelection.TableNameValueRef;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSessionCache;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.impl.DefaultDBSessionSummary;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.updates.StateProvider.StateProviderInitializer;

/**
 * Tests for {@link DBTableColumnsProvider}.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
class DBTableColumnsProviderTest {

    private static final String TABLE = "COLS_TABLE";

    @BeforeEach
    void setUpDB() throws CanceledExecutionException, SQLException {
        DBHelper.registerDefaultDBSession();
        DBHelper.execute("CREATE TABLE " + TABLE + " (ID INTEGER, NAME VARCHAR(50))");
    }

    @AfterEach
    void tearDownDB() throws SQLException {
        DBHelper.disposeDatabase();
    }

    // -------------------------------------------------------------------------
    // columnChoices: guard conditions
    // -------------------------------------------------------------------------

    @Test
    void columnChoicesReturnsEmptyWhenNoPortSpec() {
        final var provider = providerFor(TABLE, null);
        final var ctx = mock(NodeParametersInput.class);
        when(ctx.getInPortSpecs()).thenReturn(new PortObjectSpec[0]);

        assertThat("no port spec should yield no column choices", provider.columnChoices(ctx), is(empty()));
    }

    @Test
    void columnChoicesReturnsEmptyWhenSessionNotAlive() {
        final var unregistered = new DefaultDBSessionSummary(new DBSessionID(),
            DBSessionCache.getInstance().get(TestConstants.TEST_SESSION_ID).orElseThrow().getSessionInformation()
                .getDBType(),
            DBSessionCache.getInstance().get(TestConstants.TEST_SESSION_ID).orElseThrow().getSessionInformation()
                .getDialectId(),
            DBSessionCache.getInstance().get(TestConstants.TEST_SESSION_ID).orElseThrow().getSessionInformation()
                .getDriverDefinition(),
            DBSessionCache.getInstance().get(TestConstants.TEST_SESSION_ID).orElseThrow().getSessionInformation()
                .getAttributeValues());
        final var spec = new DBSessionPortObjectSpec(unregistered, TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA,
            TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA);

        final var provider = providerFor(TABLE, null);
        assertThat("stale session should yield no column choices", provider.columnChoices(contextWith(spec)),
            is(empty()));
    }

    @Test
    void columnChoicesReturnsEmptyWhenTableNameNull() {
        final var provider = providerFor(null, null);
        assertThat("null table name should yield no column choices", provider.columnChoices(contextWith(liveSpec())),
            is(empty()));
    }

    @Test
    void columnChoicesReturnsEmptyWhenTableNameBlank() {
        final var provider = providerFor("  ", null);
        assertThat("blank table name should yield no column choices", provider.columnChoices(contextWith(liveSpec())),
            is(empty()));
    }

    // -------------------------------------------------------------------------
    // columnChoices: live DB queries
    // -------------------------------------------------------------------------

    @Test
    void columnChoicesReturnsColumnsFromLiveDB() {
        final var provider = providerFor(TABLE, null);
        final var cols = provider.columnChoices(contextWith(liveSpec()));

        assertThat("all table columns should be returned from the live DB", cols, hasSize(2));
    }

    @Test
    void columnChoicesWithBlankSchemaStillFetchesColumns() {
        final var provider = providerFor(TABLE, "  ");
        final var cols = provider.columnChoices(contextWith(liveSpec()));

        assertThat("blank schema should be treated as no schema and still return columns", cols, hasSize(2));
    }

    @Test
    void columnChoicesReturnsEmptyForNonExistentTable() {
        final var provider = providerFor("NO_SUCH_TABLE", null);
        assertThat("non-existent table should yield no column choices (exception caught)",
            provider.columnChoices(contextWith(liveSpec())), is(empty()));
    }

    // -------------------------------------------------------------------------
    // helpers
    // -------------------------------------------------------------------------

    private static DBTableColumnsProvider providerFor(final String tableName, final String schemaName) {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.computeFromValueSupplier(TableNameValueRef.class)).thenReturn(() -> tableName);
        when(initializer.computeFromValueSupplier(SchemaNameValueRef.class)).thenReturn(() -> schemaName);
        final var provider = new DBTableColumnsProvider();
        provider.init(initializer);
        return provider;
    }

    private static DBSessionPortObjectSpec liveSpec() {
        final var info =
            DBSessionCache.getInstance().get(TestConstants.TEST_SESSION_ID).orElseThrow().getSessionInformation();
        return new DBSessionPortObjectSpec(info, TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA,
            TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA);
    }

    private static NodeParametersInput contextWith(final DBSessionPortObjectSpec spec) {
        final var ctx = mock(NodeParametersInput.class);
        when(ctx.getInPortSpecs()).thenReturn(new PortObjectSpec[]{spec});
        return ctx;
    }
}
