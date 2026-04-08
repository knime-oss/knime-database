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
 * History
 *   10 Mar 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.filter.row2;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.JDBCType;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.knime.core.data.DataType;
import org.knime.core.data.DataValue;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.KNIMEException;
import org.knime.database.DBDataObject;
import org.knime.database.agent.rowfilter.DBOperators;
import org.knime.database.node.TestConstants;
import org.knime.database.node.manipulation.filter.row2.DBFilterRow2NodeParameters.Criteria;
import org.knime.database.node.manipulation.filter.row2.DBFilterRow2NodeParameters.FilterCriterion;
import org.knime.database.node.manipulation.filter.DBFilterOperatorRegistry;
import org.knime.database.node.manipulation.filter.parameters.DBFilterValueParameters;
import org.knime.database.node.manipulation.filter.parameters.LikeParameters;
import org.knime.database.node.manipulation.filter.parameters.LongValueParameters.IntValueParameters;
import org.knime.database.node.manipulation.filter.parameters.StringValueParameters;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSessionCache;
import org.knime.node.DefaultModel.ConfigureInput;
import org.knime.node.DefaultModel.ConfigureOutput;
import org.knime.node.DefaultModel.ExecuteInput;
import org.knime.node.DefaultModel.ExecuteOutput;
import org.knime.testing.core.ExecutionContextExtension;

/**
 * Tests {@link DBFilterRow2NodeFactory#configure} and {@link DBFilterRow2NodeFactory#execute} by calling those static
 * methods directly with mocked inputs/outputs.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
class DBFilterRow2NodeModelTest {

    @RegisterExtension
    static final ExecutionContextExtension EXEC_EXT = ExecutionContextExtension.create();

    private static final String TABLE = "USER_TABLE";

    private static final String COL_ID = "USER_ID";

    private static final String COL_NAME = "USER_NAME";

    private static final String EQUALS_ID = DBFilterOperatorRegistry.toParamId(DBOperators.EQUAL).orElseThrow();

    private static final String LIKE_ID = DBFilterOperatorRegistry.toParamId(DBOperators.LIKE).orElseThrow();

    private static final String RLIKE_ID = DBFilterOperatorRegistry.toParamId(DBOperators.RLIKE).orElseThrow();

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
    void configureWithNoInputSpecDoesNotSetOutputSpec() throws InvalidSettingsException {
        final var input = mock(ConfigureInput.class);
        when(input.<DBDataPortObjectSpec> getInPortSpec(0)).thenReturn(null);
        when(input.<DBFilterRow2NodeParameters> getParameters()).thenReturn(new DBFilterRow2NodeParameters());
        final var output = mock(ConfigureOutput.class);

        DBFilterRow2NodeFactory.configure(input, output);

        // early return -> setOutSpec never called
        verify(output, never()).setOutSpec(anyInt(), any());
    }

    @Test
    void configureWithValidSpecSetsOutputSpecEqualToInput() throws InvalidSettingsException {
        final var spec = buildDataPortObjectSpec();
        final var params = emptyPredicates();
        final var input = configureInputWith(spec, params);
        final var output = mock(ConfigureOutput.class);

        DBFilterRow2NodeFactory.configure(input, output);

        verify(output).setOutSpec(0, spec);
    }

    @Test
    void configureColumnNotInSpecThrowsInvalidSettings() throws InvalidSettingsException {
        final var spec = buildDataPortObjectSpec();
        final var params = parametersFor(criterion("MISSING_COL", IntCell.TYPE, EQUALS_ID, intParams(1)));
        final var input = configureInputWith(spec, params);
        final var output = mock(ConfigureOutput.class);

        assertThrows(InvalidSettingsException.class, () -> DBFilterRow2NodeFactory.configure(input, output),
            "missing column should cause exception");
    }

    @Test
    void configureColumnTypeMismatchThrowsInvalidSettings() throws InvalidSettingsException {
        final var spec = buildDataPortObjectSpec();
        // COL_ID is IntCell.TYPE in the spec, but we configure with StringCell.TYPE
        final var params = parametersFor(criterion(COL_ID, StringCell.TYPE, EQUALS_ID, stringParams("1")));
        final var input = configureInputWith(spec, params);
        final var output = mock(ConfigureOutput.class);

        final var ex = assertThrows(InvalidSettingsException.class,
            () -> DBFilterRow2NodeFactory.configure(input, output), "type mismatch should cause exception");
        assertThat(ex.getMessage(), containsString("unsupported data type"));
        assertThat(ex.getMessage(), containsString(COL_ID));
        assertThat(ex.getMessage(), containsString(StringCell.TYPE.getName())); // stored type
        assertThat(ex.getMessage(), containsString(IntCell.TYPE.getName())); // live type
        assertThat(ex.getMessage(), containsString("Re-open the dialog"));
    }

    @Test
    void configureUnsupportedOperatorForTypeThrowsInvalidSettings() throws InvalidSettingsException {
        final var spec = buildDataPortObjectSpec();
        final var params = parametersFor(criterion(COL_ID, IntCell.TYPE, LIKE_ID, null));
        final var input = configureInputWith(spec, params);
        final var output = mock(ConfigureOutput.class);

        final var ex =
            assertThrows(InvalidSettingsException.class, () -> DBFilterRow2NodeFactory.configure(input, output),
                "unsupported operator for type should throw");
        assertThat(ex.getMessage(), containsString("not supported"));
        assertThat(ex.getMessage(), containsString(COL_ID));
    }

    @Test
    void configureUnsupportedOperatorForDatabaseThrowsInvalidSettings() throws InvalidSettingsException {
        final var spec = buildDataPortObjectSpec();
        final var params = parametersFor(criterion(COL_NAME, StringCell.TYPE, RLIKE_ID, stringParams("a.*")));
        final var input = configureInputWith(spec, params);
        final var output = mock(ConfigureOutput.class);

        final var ex =
            assertThrows(InvalidSettingsException.class, () -> DBFilterRow2NodeFactory.configure(input, output),
                "unsupported operator for database should throw");
        assertThat(ex.getMessage(), containsString("connected database"));
        assertThat(ex.getMessage(), containsString(COL_NAME));
    }

    // -------------------------------------------------------------------------
    // execute
    // -------------------------------------------------------------------------

    @Test
    void executeWithEmptyPredicatesReturnsOriginalObjectWithWarning()
        throws KNIMEException, CanceledExecutionException {
        final var portObject = buildDataPortObject();
        final var warningRef = new AtomicReference<String>();
        final var input = executeInputWith(portObject, emptyPredicates());
        final var output = executeOutputCapturingWarning(warningRef);

        DBFilterRow2NodeFactory.execute(input, output);

        assertThat(warningRef.get(), containsString("not specified"));
        verify(output).setOutData(0, portObject);
    }

    @Test
    void executeWithSingleEqualsFilterReturnsMatchingRows()
        throws KNIMEException, CanceledExecutionException, SQLException {
        DBHelper.execute("INSERT INTO " + TABLE + " VALUES (1, 'alice'), (2, 'bob'), (3, 'carol')");

        final var outObjectRef = new AtomicReference<DBDataPortObject>();
        DBFilterRow2NodeFactory.execute(
            executeInputWith(buildDataPortObject(),
                parametersFor(criterion(COL_ID, IntCell.TYPE, EQUALS_ID, intParams(2)))),
            executeOutputCapturing(outObjectRef));

        final Object[][] rows = DBHelper.executeQuery(outObjectRef.get().getData().getQuery().getQuery());
        assertThat(rows, arrayWithSize(1));
        assertThat(rows[0][0], equalTo(2));
        assertThat(rows[0][1], equalTo("bob"));
    }

    @Test
    void executeWithLikeFilterReturnsMatchingRows() throws KNIMEException, CanceledExecutionException, SQLException {
        DBHelper.execute("INSERT INTO " + TABLE + " VALUES (1, 'alice'), (2, 'bob'), (3, 'carol'), (4, 'olivia')");

        final var outObjectRef = new AtomicReference<DBDataPortObject>();
        DBFilterRow2NodeFactory.execute(
            executeInputWith(buildDataPortObject(),
                parametersFor(criterion(COL_NAME, StringCell.TYPE, LIKE_ID, likeParams("%li%")))),
            executeOutputCapturing(outObjectRef));

        // 'alice' and 'olivia' match '%li%'
        final Object[][] rows = DBHelper.executeQuery(outObjectRef.get().getData().getQuery().getQuery());
        assertThat(rows, arrayWithSize(2));
    }

    @Test
    void executeWithAndCriteriaReturnsOnlyRowsMatchingAll()
        throws KNIMEException, CanceledExecutionException, SQLException {
        DBHelper.execute("INSERT INTO " + TABLE + " VALUES (1, 'alice'), (2, 'bob'), (3, 'carol')");

        final var outObjectRef = new AtomicReference<DBDataPortObject>();
        DBFilterRow2NodeFactory.execute(
            executeInputWith(buildDataPortObject(),
                parametersFor(Criteria.AND, criterion(COL_ID, IntCell.TYPE, GREATER_ID, intParams(1)),
                    criterion(COL_NAME, StringCell.TYPE, EQUALS_ID, stringParams("carol")))),
            executeOutputCapturing(outObjectRef));

        // only (3, 'carol') matches both
        final Object[][] rows = DBHelper.executeQuery(outObjectRef.get().getData().getQuery().getQuery());
        assertThat(rows, arrayWithSize(1));
        assertThat(rows[0][0], equalTo(3));
    }

    @Test
    void executeWithOrCriteriaReturnsRowsMatchingAny() throws KNIMEException, CanceledExecutionException, SQLException {
        DBHelper.execute("INSERT INTO " + TABLE + " VALUES (1, 'alice'), (2, 'bob'), (3, 'carol')");

        final var outObjectRef = new AtomicReference<DBDataPortObject>();
        DBFilterRow2NodeFactory.execute(
            executeInputWith(buildDataPortObject(),
                parametersFor(Criteria.OR, criterion(COL_ID, IntCell.TYPE, EQUALS_ID, intParams(1)),
                    criterion(COL_NAME, StringCell.TYPE, EQUALS_ID, stringParams("carol")))),
            executeOutputCapturing(outObjectRef));

        // (1, 'alice') and (3, 'carol') match
        final Object[][] rows = DBHelper.executeQuery(outObjectRef.get().getData().getQuery().getQuery());
        assertThat(rows, arrayWithSize(2));
    }

    // -------------------------------------------------------------------------
    // helpers - port objects
    // -------------------------------------------------------------------------

    private static DBDataPortObjectSpec buildDataPortObjectSpec() throws InvalidSettingsException {
        return DBDataPortObjectSpec.create(null, TestConstants.TEST_SESSION_ID,
            TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA, TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA,
            () -> buildDataObject());
    }

    private static DBDataPortObject buildDataPortObject() {
        final var session = DBSessionCache.getInstance().find(TestConstants.TEST_SESSION_ID);
        return new DBDataPortObject(session.getSessionInformation(), TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA,
            TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA, buildDataObject());
    }

    private static DBDataObject buildDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC." + TABLE)
            .with(COL_ID, IntCell.TYPE, JDBCType.INTEGER).with(COL_NAME, StringCell.TYPE, JDBCType.VARCHAR).build();
    }

    // -------------------------------------------------------------------------
    // helpers - mock wiring
    // -------------------------------------------------------------------------

    private static ConfigureInput configureInputWith(final DBDataPortObjectSpec spec,
        final DBFilterRow2NodeParameters params) {
        final var input = mock(ConfigureInput.class);
        when(input.<DBDataPortObjectSpec> getInPortSpec(0)).thenReturn(spec);
        when(input.<DBFilterRow2NodeParameters> getParameters()).thenReturn(params);
        return input;
    }

    private static ExecuteInput executeInputWith(final DBDataPortObject portObject,
        final DBFilterRow2NodeParameters params) {
        final var input = mock(ExecuteInput.class);
        when(input.<DBDataPortObject> getInPortObject(0)).thenReturn(portObject);
        when(input.<DBFilterRow2NodeParameters> getParameters()).thenReturn(params);
        when(input.getExecutionContext()).thenReturn(EXEC_EXT.getExecutionContext());
        return input;
    }

    private static ExecuteOutput executeOutputCapturing(final AtomicReference<DBDataPortObject> ref) {
        final var output = mock(ExecuteOutput.class);
        doAnswer(inv -> {
            ref.set(inv.getArgument(1));
            return null;
        }).when(output).setOutData(eq(0), any());
        return output;
    }

    private static ExecuteOutput executeOutputCapturingWarning(final AtomicReference<String> warningRef) {
        final var output = mock(ExecuteOutput.class);
        doAnswer(inv -> {
            warningRef.set(inv.getArgument(0));
            return null;
        }).when(output).setWarningMessage(anyString());
        return output;
    }

    // -------------------------------------------------------------------------
    // helpers - parameters
    // -------------------------------------------------------------------------

    private static DBFilterRow2NodeParameters emptyPredicates() {
        final var params = new DBFilterRow2NodeParameters();
        params.m_predicates = null;
        return params;
    }

    private static DBFilterRow2NodeParameters parametersFor(final FilterCriterion... criteria) {
        return parametersFor(Criteria.AND, criteria);
    }

    private static DBFilterRow2NodeParameters parametersFor(final Criteria matchCriteria,
        final FilterCriterion... criteria) {
        final var params = new DBFilterRow2NodeParameters();
        params.m_matchCriteria = matchCriteria;
        params.m_predicates = criteria;
        return params;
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

    private static LikeParameters likeParams(final String pattern) {
        final var p = new LikeParameters();
        p.applyStash(new DataValue[]{new StringCell(pattern)});
        return p;
    }
}
