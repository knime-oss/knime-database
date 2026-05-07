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
import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.DataValue;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.KNIMEException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.agent.rowfilter.DBOperators;
import org.knime.database.node.TestConstants;
import org.knime.database.node.io.delete.filter2.DBRowDeleterNodeParameters.Criteria;
import org.knime.database.node.io.delete.filter2.DBRowDeleterNodeParameters.DeleteMode;
import org.knime.database.node.io.delete.filter2.DBRowDeleterNodeParameters.FilterCriterion;
import org.knime.database.node.manipulation.filter.DBFilterOperatorRegistry;
import org.knime.database.node.manipulation.filter.parameters.DBFilterValueParameters;
import org.knime.database.node.manipulation.filter.parameters.LongValueParameters.IntValueParameters;
import org.knime.database.node.manipulation.filter.parameters.StringValueParameters;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.webui.dbtableselection.DBTableSelection;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSessionCache;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.impl.DefaultDBSessionSummary;
import org.knime.node.DefaultModel.ConfigureInput;
import org.knime.node.DefaultModel.ConfigureOutput;
import org.knime.node.DefaultModel.ExecuteInput;
import org.knime.node.DefaultModel.ExecuteOutput;
import org.knime.testing.core.ExecutionContextExtension;

/**
 * Tests {@link DBRowDeleterNodeFactory#configure} and {@link DBRowDeleterNodeFactory#execute} by calling those static
 * methods directly with mocked inputs/outputs.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
class DBRowDeleterNodeFactoryTest {

    @RegisterExtension
    static final ExecutionContextExtension EXEC_EXT = ExecutionContextExtension.create();

    private static final String TABLE = "USER_TABLE";

    private static final String COL_ID = "USER_ID";

    private static final String COL_NAME = "USER_NAME";

    private static final String EQUALS_ID = DBFilterOperatorRegistry.toParamId(DBOperators.EQUAL).orElseThrow();

    private static final String GREATER_ID = DBFilterOperatorRegistry.toParamId(DBOperators.GREATER).orElseThrow();

    @BeforeEach
    void setUpDB() throws CanceledExecutionException, SQLException {
        DBHelper.registerDefaultDBSession();
        DBHelper.execute("CREATE TABLE " + TABLE + " (" + COL_ID + " INTEGER, " + COL_NAME + " varchar(20))");
    }

    @AfterEach
    void tearDownDB() throws SQLException {
        DBHelper.disposeDatabase();
    }

    // -------------------------------------------------------------------------
    // configure
    // -------------------------------------------------------------------------

    @Test
    void configureWithNoInputSpecReturnsEarlyWithNoOutputSpecs() throws InvalidSettingsException {
        final var input = mock(ConfigureInput.class);
        when(input.<DBSessionPortObjectSpec> getInPortSpec(0)).thenReturn(null);
        when(input.<DBRowDeleterNodeParameters> getParameters()).thenReturn(new DBRowDeleterNodeParameters());
        final var output = mock(ConfigureOutput.class);

        DBRowDeleterNodeFactory.configure(input, output);

        verify(output, never()).setOutSpec(anyInt(), any());
    }

    @Test
    void validateWithBlankTableNameThrows() {
        final var settings = new DBRowDeleterNodeParameters(); // table name is blank by default

        assertThrows(InvalidSettingsException.class, settings::validate,
            "Expected InvalidSettingsException for blank table name");
    }

    @Test
    void configureWithoutLiveSessionSetsOutputSpecs() throws InvalidSettingsException {
        final var spec = buildUnconnectedSessionPortObjectSpec();
        // Include a criterion so we reach the session check (not the no-predicates warning)
        final var settings = settingsFor(TABLE, criterion(COL_ID, IntCell.TYPE, EQUALS_ID, intParams(1)));
        final var input = configureInputWith(spec, settings);
        final var output = mock(ConfigureOutput.class);

        DBRowDeleterNodeFactory.configure(input, output);

        verify(output).setOutSpec(eq(0), any(DataTableSpec.class));
        verify(output).setOutSpec(1, spec);
        verify(output, never()).setWarningMessage(anyString());
    }

    @Test
    void configureWithNoPredicatesSkipsMetadataValidation() throws InvalidSettingsException {
        // No-predicates + MATCHING_ROWS: configure completes without warning (validation catches this at apply-time)
        final var spec = buildUnconnectedSessionPortObjectSpec();
        final var settings = settingsFor(TABLE);
        final var input = configureInputWith(spec, settings);
        final var output = mock(ConfigureOutput.class);

        DBRowDeleterNodeFactory.configure(input, output);

        verify(output, never()).setWarningMessage(anyString());
    }

    @Test
    void configureWithAllRowsModeSetsNoWarning() throws InvalidSettingsException {
        final var spec = buildUnconnectedSessionPortObjectSpec();
        final var settings = settingsFor(TABLE);
        settings.m_deleteMode = DeleteMode.ALL_ROWS;
        final var input = configureInputWith(spec, settings);
        final var output = mock(ConfigureOutput.class);

        DBRowDeleterNodeFactory.configure(input, output);

        verify(output, never()).setWarningMessage(anyString());
    }

    @Test
    void configureWithLiveSessionAndMissingColumnThrows() {
        final var spec = buildSessionPortObjectSpec();
        final var settings = settingsFor(TABLE, criterion("MISSING_COL", IntCell.TYPE, EQUALS_ID, intParams(1)));
        final var input = configureInputWith(spec, settings);
        final var output = mock(ConfigureOutput.class);

        final var ex =
            assertThrows(InvalidSettingsException.class, () -> DBRowDeleterNodeFactory.configure(input, output),
                "Expected InvalidSettingsException for unknown column");
        assertThat(ex.getMessage(), containsString("MISSING_COL"));
        assertThat(ex.getMessage(), containsString(TABLE));
    }

    @Test
    void configureOutputSpecReflectsAppendSettings() throws InvalidSettingsException {
        final var spec = buildUnconnectedSessionPortObjectSpec();

        // default: both status and error columns
        assertThat(captureOutSpec0(spec, settingsFor(TABLE)).getNumColumns(), equalTo(2));

        // status only
        final var statusOnly = settingsFor(TABLE);
        statusOnly.m_appendError = false;
        final var statusOnlySpec = captureOutSpec0(spec, statusOnly);
        assertThat(statusOnlySpec.getNumColumns(), equalTo(1));
        assertThat(statusOnlySpec.getColumnSpec(0).getName(), equalTo("Delete Status"));

        // neither
        final var neither = settingsFor(TABLE);
        neither.m_appendStatus = false;
        neither.m_appendError = false;
        assertThat(captureOutSpec0(spec, neither).getNumColumns(), equalTo(0));
    }

    // -------------------------------------------------------------------------
    // execute
    // -------------------------------------------------------------------------

    @Test
    void executeWithNoPredicatesInMatchingRowsModeThrows() throws KNIMEException, CanceledExecutionException {
        assertThrows(IllegalStateException.class,
            () -> DBRowDeleterNodeFactory.execute(executeInputWith(buildSessionPortObject(), settingsFor(TABLE)),
                executeOutputIgnoring()),
            "Expected IllegalStateException when MATCHING_ROWS has no criteria");
    }

    @Test
    void executeWithAllRowsModeDeletesAllRowsWithoutWarning()
        throws KNIMEException, CanceledExecutionException, SQLException {
        DBHelper.execute("INSERT INTO " + TABLE + " VALUES (1, 'alice'), (2, 'bob')");

        final var warningRef = new AtomicReference<String>();
        final var settings = settingsFor(TABLE);
        settings.m_deleteMode = DeleteMode.ALL_ROWS;

        DBRowDeleterNodeFactory.execute(executeInputWith(buildSessionPortObject(), settings),
            executeOutputCapturing(new AtomicReference<>(), warningRef));

        assertThat(warningRef.get(), is(nullValue()));
        assertThat(DBHelper.executeQuery("SELECT * FROM PUBLIC." + TABLE), arrayWithSize(0));
    }

    @Test
    void executeWithEqualsFilterDeletesOnlyMatchingRows()
        throws KNIMEException, CanceledExecutionException, SQLException {
        DBHelper.execute("INSERT INTO " + TABLE + " VALUES (1, 'alice'), (2, 'bob'), (3, 'carol')");

        DBRowDeleterNodeFactory.execute(executeInputWith(buildSessionPortObject(),
            settingsFor(TABLE, criterion(COL_ID, IntCell.TYPE, EQUALS_ID, intParams(2)))), executeOutputIgnoring());

        final Object[][] rows = DBHelper.executeQuery("SELECT * FROM PUBLIC." + TABLE + " ORDER BY " + COL_ID);
        assertThat(rows, arrayWithSize(2));
        assertThat(rows[0][0], equalTo(1));
        assertThat(rows[1][0], equalTo(3));
    }

    @Test
    void executeWithAndCriteriaDeletesOnlyRowsMatchingAll()
        throws KNIMEException, CanceledExecutionException, SQLException {
        DBHelper.execute("INSERT INTO " + TABLE + " VALUES (1, 'alice'), (2, 'bob'), (3, 'carol')");

        final var settings = settingsFor(TABLE, criterion(COL_ID, IntCell.TYPE, GREATER_ID, intParams(1)),
            criterion(COL_NAME, StringCell.TYPE, EQUALS_ID, stringParams("carol")));
        settings.m_matchCriteria = Criteria.AND;

        DBRowDeleterNodeFactory.execute(executeInputWith(buildSessionPortObject(), settings), executeOutputIgnoring());

        // only (3, 'carol') matches both criteria; (1,'alice') and (2,'bob') remain
        final Object[][] rows = DBHelper.executeQuery("SELECT * FROM PUBLIC." + TABLE + " ORDER BY " + COL_ID);
        assertThat(rows, arrayWithSize(2));
        assertThat(rows[0][0], equalTo(1));
        assertThat(rows[1][0], equalTo(2));
    }

    @Test
    void executeWithOrCriteriaDeletesRowsMatchingAny() throws KNIMEException, CanceledExecutionException, SQLException {
        DBHelper.execute("INSERT INTO " + TABLE + " VALUES (1, 'alice'), (2, 'bob'), (3, 'carol')");

        final var settings = settingsFor(TABLE, criterion(COL_ID, IntCell.TYPE, EQUALS_ID, intParams(1)),
            criterion(COL_NAME, StringCell.TYPE, EQUALS_ID, stringParams("carol")));
        settings.m_matchCriteria = Criteria.OR;

        DBRowDeleterNodeFactory.execute(executeInputWith(buildSessionPortObject(), settings), executeOutputIgnoring());

        // (1,'alice') and (3,'carol') deleted; only (2,'bob') remains
        final Object[][] rows = DBHelper.executeQuery("SELECT * FROM PUBLIC." + TABLE);
        assertThat(rows, arrayWithSize(1));
        assertThat(rows[0][1], equalTo("bob"));
    }

    @Test
    void executeStatusTableHasDefaultColumnNames() throws KNIMEException, CanceledExecutionException {
        final var statusRef = new AtomicReference<BufferedDataTable>();

        DBRowDeleterNodeFactory.execute(executeInputWith(buildSessionPortObject(), settingsForAllRows(TABLE)),
            executeOutputCapturing(statusRef, new AtomicReference<>()));

        final var spec = statusRef.get().getSpec();
        assertThat(spec.getNumColumns(), equalTo(2));
        assertThat(spec.getColumnSpec(0).getName(), equalTo("Delete Status"));
        assertThat(spec.getColumnSpec(1).getName(), equalTo("Delete Error"));
    }

    @Test
    void executeStatusTableUsesConfiguredColumnNames() throws KNIMEException, CanceledExecutionException {
        final var settings = settingsForAllRows(TABLE);
        settings.m_statusColumn = "MyStatus";
        settings.m_errorColumn = "MyError";

        final var statusRef = new AtomicReference<BufferedDataTable>();
        DBRowDeleterNodeFactory.execute(executeInputWith(buildSessionPortObject(), settings),
            executeOutputCapturing(statusRef, new AtomicReference<>()));

        final var spec = statusRef.get().getSpec();
        assertThat(spec.getColumnSpec(0).getName(), equalTo("MyStatus"));
        assertThat(spec.getColumnSpec(1).getName(), equalTo("MyError"));
    }

    @Test
    void executeStatusTableOmitsDisabledColumns() throws KNIMEException, CanceledExecutionException {
        final var settings = settingsForAllRows(TABLE);
        settings.m_appendStatus = false;
        settings.m_appendError = false;

        final var statusRef = new AtomicReference<BufferedDataTable>();
        DBRowDeleterNodeFactory.execute(executeInputWith(buildSessionPortObject(), settings),
            executeOutputCapturing(statusRef, new AtomicReference<>()));

        assertThat(statusRef.get().getSpec().getNumColumns(), equalTo(0));
    }

    // -------------------------------------------------------------------------
    // helpers - port objects
    // -------------------------------------------------------------------------

    private static DBSessionPortObject buildSessionPortObject() {
        final var info =
            DBSessionCache.getInstance().get(TestConstants.TEST_SESSION_ID).orElseThrow().getSessionInformation();
        return new DBSessionPortObject(info, TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA,
            TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA);
    }

    private static DBSessionPortObjectSpec buildSessionPortObjectSpec() {
        final var info =
            DBSessionCache.getInstance().get(TestConstants.TEST_SESSION_ID).orElseThrow().getSessionInformation();
        return new DBSessionPortObjectSpec(info, TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA,
            TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA);
    }

    private static DBSessionPortObjectSpec buildUnconnectedSessionPortObjectSpec() {
        // Use a unique UUID-based session ID guaranteed not to be in the cache, regardless of test order
        final var info =
            DBSessionCache.getInstance().get(TestConstants.TEST_SESSION_ID).orElseThrow().getSessionInformation();
        final var unregistered = new DefaultDBSessionSummary(new DBSessionID(), info.getDBType(), info.getDialectId(),
            info.getDriverDefinition(), info.getAttributeValues());
        return new DBSessionPortObjectSpec(unregistered, TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA,
            TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA);
    }

    // -------------------------------------------------------------------------
    // helpers - mock wiring
    // -------------------------------------------------------------------------

    private static ConfigureInput configureInputWith(final DBSessionPortObjectSpec spec,
        final DBRowDeleterNodeParameters settings) {
        final var input = mock(ConfigureInput.class);
        doReturn(spec).when(input).getInPortSpec(0);
        when(input.getInPortSpecs()).thenReturn(new PortObjectSpec[]{spec});
        when(input.<DBRowDeleterNodeParameters> getParameters()).thenReturn(settings);
        return input;
    }

    private static ExecuteInput executeInputWith(final DBSessionPortObject dbPort,
        final DBRowDeleterNodeParameters settings) {
        final var input = mock(ExecuteInput.class);
        when(input.<DBSessionPortObject> getInPortObject(0)).thenReturn(dbPort);
        when(input.<DBRowDeleterNodeParameters> getParameters()).thenReturn(settings);
        when(input.getExecutionContext()).thenReturn(EXEC_EXT.getExecutionContext());
        return input;
    }

    private static ExecuteOutput executeOutputCapturing(final AtomicReference<BufferedDataTable> statusRef,
        final AtomicReference<String> warningRef) {
        final var output = mock(ExecuteOutput.class);
        doAnswer(inv -> {
            if ((int)inv.getArgument(0) == 0) {
                statusRef.set(inv.getArgument(1));
            }
            return null;
        }).when(output).setOutData(anyInt(), any());
        doAnswer(inv -> {
            warningRef.set(inv.getArgument(0));
            return null;
        }).when(output).setWarningMessage(anyString());
        return output;
    }

    private static ExecuteOutput executeOutputIgnoring() {
        return mock(ExecuteOutput.class);
    }

    private static DataTableSpec captureOutSpec0(final DBSessionPortObjectSpec spec,
        final DBRowDeleterNodeParameters settings) throws InvalidSettingsException {
        final var input = configureInputWith(spec, settings);
        final var output = mock(ConfigureOutput.class);
        final var specRef = new AtomicReference<DataTableSpec>();
        doAnswer(inv -> {
            if ((int)inv.getArgument(0) == 0) {
                specRef.set(inv.getArgument(1));
            }
            return null;
        }).when(output).setOutSpec(anyInt(), any());
        DBRowDeleterNodeFactory.configure(input, output);
        return specRef.get();
    }

    // -------------------------------------------------------------------------
    // helpers - parameters
    // -------------------------------------------------------------------------

    private static DBRowDeleterNodeParameters settingsFor(final String tableName, final FilterCriterion... criteria) {
        final var settings = new DBRowDeleterNodeParameters();
        settings.m_tableSelection = new DBTableSelection(tableName);
        settings.m_predicates = criteria;
        return settings;
    }

    private static DBRowDeleterNodeParameters settingsForAllRows(final String tableName) {
        final var settings = new DBRowDeleterNodeParameters();
        settings.m_tableSelection = new DBTableSelection(tableName);
        settings.m_deleteMode = DeleteMode.ALL_ROWS;
        return settings;
    }

    private static FilterCriterion criterion(final String column, final DataType type, final String operatorId,
        final DBFilterValueParameters params) {
        final var c = new FilterCriterion();
        c.m_column = column;
        c.m_columnType = type;
        c.m_operator = operatorId;
        c.m_parameters = params;
        return c;
    }

    private static IntValueParameters intParams(final int value) {
        final var p = new IntValueParameters();
        p.applyStash(new DataValue[]{new StringCell(Integer.toString(value))});
        return p;
    }

    private static StringValueParameters stringParams(final String value) {
        final var p = new StringValueParameters();
        p.applyStash(new DataValue[]{new StringCell(value)});
        return p;
    }
}
