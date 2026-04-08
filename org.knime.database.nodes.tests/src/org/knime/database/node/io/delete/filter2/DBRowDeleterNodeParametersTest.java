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
package org.knime.database.node.io.delete.filter2;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.util.Optional;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.TestConstants;
import org.knime.database.node.io.delete.filter2.DBRowDeleterNodeParameters.FilterCriterion;
import org.knime.database.node.io.delete.filter2.DBRowDeleterNodeParameters.FilterCriterion.DataTypeProvider;
import org.knime.database.node.manipulation.filter.parameters.StringValueParameters;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSessionCache;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.impl.DefaultDBSessionSummary;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.testing.node.dialog.DefaultNodeSettingsSnapshotTest;
import org.knime.testing.node.dialog.SnapshotTestConfiguration;

/**
 * Snapshot and unit tests for {@code DBRowDeleterNodeParameters} covering {@link DataTypeProvider#columnToDataType}
 * and the {@code FilterCriterion#FilterCriterion(NodeParametersInput, String, String)} auto-configure constructor.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction")
class DBRowDeleterNodeParametersTest extends DefaultNodeSettingsSnapshotTest {

    private static final String TABLE = "PARAM_TABLE";

    private static final String COL_ID = "ID";

    private static final String COL_NAME = "NAME";

    private static final DBSessionPortObjectSpec TEST_SESSION_SPEC;
    static {
        try {
            DBHelper.registerDefaultDBSession();
            final var info = DBSessionCache.getInstance().get(TestConstants.TEST_SESSION_ID).orElseThrow()
                .getSessionInformation();
            TEST_SESSION_SPEC = new DBSessionPortObjectSpec(info, TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA,
                TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA);
        } catch (CanceledExecutionException | SQLException ex) {
            throw new IllegalStateException("Failed to initialise test DB session", ex);
        }
    }

    DBRowDeleterNodeParametersTest() {
        super(getConfig());
    }

    private static SnapshotTestConfiguration getConfig() {
        return SnapshotTestConfiguration.builder() //
            .withInputPortObjectSpecs(new PortObjectSpec[]{TEST_SESSION_SPEC}) //
            .testJsonFormsForModel(DBRowDeleterNodeParameters.class) //
            .build();
    }

    @BeforeEach
    void setUpDB() throws SQLException {
        DBHelper.execute("CREATE TABLE " + TABLE + " (" + COL_ID + " INTEGER, " + COL_NAME + " VARCHAR(50))");
    }

    @AfterEach
    void tearDownDB() throws SQLException {
        DBHelper.execute("DROP TABLE IF EXISTS " + TABLE);
    }

    @AfterAll
    static void disposeDB() throws SQLException {
        DBHelper.disposeDatabase();
    }

    // -------------------------------------------------------------------------
    // DataTypeProvider.columnToDataType: guard conditions
    // -------------------------------------------------------------------------

    @Test
    void columnToDataTypeReturnsEmptyForNullColumn() {
        assertThat("null column should yield empty",
            DataTypeProvider.columnToDataType(contextWith(liveSpec()), null, TABLE, null), is(Optional.empty()));
    }

    @Test
    void columnToDataTypeReturnsEmptyForNullTable() {
        assertThat("null table name should yield empty",
            DataTypeProvider.columnToDataType(contextWith(liveSpec()), COL_ID, null, null), is(Optional.empty()));
    }

    @Test
    void columnToDataTypeReturnsEmptyForBlankTable() {
        assertThat("blank table name should yield empty",
            DataTypeProvider.columnToDataType(contextWith(liveSpec()), COL_ID, "  ", null), is(Optional.empty()));
    }

    @Test
    void columnToDataTypeReturnsEmptyWithNoPortSpec() {
        final var ctx = mock(NodeParametersInput.class);
        when(ctx.getInPortSpecs()).thenReturn(new PortObjectSpec[0]);

        assertThat("missing port spec should yield empty", DataTypeProvider.columnToDataType(ctx, COL_ID, TABLE, null),
            is(Optional.empty()));
    }

    @Test
    void columnToDataTypeReturnsEmptyForStaleSession() {
        assertThat("stale session should yield empty",
            DataTypeProvider.columnToDataType(contextWith(staleSpec()), COL_ID, TABLE, null), is(Optional.empty()));
    }

    // -------------------------------------------------------------------------
    // DataTypeProvider.columnToDataType: live DB queries
    // -------------------------------------------------------------------------

    @Test
    void columnToDataTypeReturnsTypeForKnownColumn() {
        final var result = DataTypeProvider.columnToDataType(contextWith(liveSpec()), COL_ID, TABLE, null);

        assertThat("known column should resolve to integer type", result, is(Optional.of(IntCell.TYPE)));
    }

    @Test
    void columnToDataTypeReturnsEmptyForUnknownColumn() {
        final var result = DataTypeProvider.columnToDataType(contextWith(liveSpec()), "NO_SUCH_COL", TABLE, null);

        assertThat("unknown column should yield empty", result, is(Optional.empty()));
    }

    @Test
    void columnToDataTypeReturnsEmptyForNonExistentTable() {
        final var result = DataTypeProvider.columnToDataType(contextWith(liveSpec()), COL_ID, "NO_SUCH_TABLE", null);

        assertThat("non-existent table should yield empty (exception caught)", result, is(Optional.empty()));
    }

    @Test
    void columnToDataTypeWithBlankSchemaStillResolvesColumn() {
        final var result = DataTypeProvider.columnToDataType(contextWith(liveSpec()), COL_NAME, TABLE, "  ");

        assertThat("blank schema should be treated as no schema", result, is(Optional.of(StringCell.TYPE)));
    }

    @Test
    void columnToDataTypeWithSchemaResolvesColumn() {
        final var result = DataTypeProvider.columnToDataType(contextWith(liveSpec()), COL_NAME, TABLE, null);

        assertThat("null schema should resolve column without schema", result, is(Optional.of(StringCell.TYPE)));
    }

    // -------------------------------------------------------------------------
    // FilterCriterion auto-configure constructor: guard conditions
    // -------------------------------------------------------------------------

    @Test
    void filterCriterionConstructorDefaultsWhenNoPortSpec() {
        final var ctx = mock(NodeParametersInput.class);
        when(ctx.getInPortSpecs()).thenReturn(new PortObjectSpec[0]);

        final var criterion = new FilterCriterion(ctx, TABLE, null);

        assertThat("no port spec leaves column name unconfigured", criterion.column(), is(nullValue()));
    }

    @Test
    void filterCriterionConstructorDefaultsForStaleSession() {
        final var criterion = new FilterCriterion(contextWith(staleSpec()), TABLE, null);

        assertThat("stale session leaves column name unconfigured", criterion.column(), is(nullValue()));
    }

    @Test
    void filterCriterionConstructorDefaultsForNullTable() {
        final var criterion = new FilterCriterion(contextWith(liveSpec()), null, null);

        assertThat("null table name leaves column unconfigured", criterion.column(), is(nullValue()));
    }

    @Test
    void filterCriterionConstructorDefaultsForBlankTable() {
        final var criterion = new FilterCriterion(contextWith(liveSpec()), "  ", null);

        assertThat("blank table name leaves column unconfigured", criterion.column(), is(nullValue()));
    }

    // -------------------------------------------------------------------------
    // FilterCriterion auto-configure constructor: live DB queries
    // -------------------------------------------------------------------------

    @Test
    void filterCriterionConstructorAutoConfiguresFromLiveDB() {
        final var criterion = new FilterCriterion(contextWith(liveSpec()), TABLE, null);

        // constructor picks the LAST column (NAME) as the default
        assertThat("auto-configure picks last column from live DB", criterion.column(), is(COL_NAME));
        assertThat("auto-configure resolves column type", criterion.columnType(), is(StringCell.TYPE));
        assertThat("auto-configure sets default filter parameters", criterion.parameters(), is(notNullValue()));
    }

    @Test
    void filterCriterionConstructorSetsStringParametersForStringColumn() {
        final var criterion = new FilterCriterion(contextWith(liveSpec()), TABLE, null);

        assertThat("string column should produce StringValueParameters",
            criterion.parameters() instanceof StringValueParameters, is(true));
    }

    @Test
    void filterCriterionConstructorDefaultsForNonExistentTable() {
        final var criterion = new FilterCriterion(contextWith(liveSpec()), "NO_SUCH_TABLE", null);

        assertThat("non-existent table exception is caught, column stays unconfigured", criterion.column(),
            is(nullValue()));
    }

    @Test
    void filterCriterionDefaultConstructorLeavesFieldsAtDefaults() {
        final var criterion = new FilterCriterion();

        assertThat("default constructor leaves column unconfigured", criterion.column(), is(nullValue()));
        assertThat("default constructor leaves column type unconfigured", criterion.columnType(), is(nullValue()));
        assertThat("default constructor leaves parameters unconfigured", criterion.parameters(), is(nullValue()));
    }

    // -------------------------------------------------------------------------
    // helpers
    // -------------------------------------------------------------------------

    private static DBSessionPortObjectSpec liveSpec() {
        final var info =
            DBSessionCache.getInstance().get(TestConstants.TEST_SESSION_ID).orElseThrow().getSessionInformation();
        return new DBSessionPortObjectSpec(info, TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA,
            TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA);
    }

    private static DBSessionPortObjectSpec staleSpec() {
        final var info =
            DBSessionCache.getInstance().get(TestConstants.TEST_SESSION_ID).orElseThrow().getSessionInformation();
        final var unregistered = new DefaultDBSessionSummary(new DBSessionID(), info.getDBType(), info.getDialectId(),
            info.getDriverDefinition(), info.getAttributeValues());
        return new DBSessionPortObjectSpec(unregistered, TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA,
            TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA);
    }

    private static NodeParametersInput contextWith(final DBSessionPortObjectSpec spec) {
        final var ctx = mock(NodeParametersInput.class);
        when(ctx.getInPortSpecs()).thenReturn(new PortObjectSpec[]{spec});
        return ctx;
    }
}
