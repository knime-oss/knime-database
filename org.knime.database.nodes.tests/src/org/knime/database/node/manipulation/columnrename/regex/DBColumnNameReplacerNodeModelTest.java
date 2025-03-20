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

package org.knime.database.node.manipulation.columnrename.regex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.knime.base.node.util.regex.CaseMatching.CASEINSENSITIVE;
import static org.knime.base.node.util.regex.CaseMatching.CASESENSITIVE;
import static org.knime.base.node.util.regex.PatternType.LITERAL;
import static org.knime.base.node.util.regex.PatternType.REGEX;
import static org.knime.base.node.util.regex.PatternType.WILDCARD;
import static org.knime.base.node.util.regex.ReplacementStrategy.ALL_OCCURRENCES;
import static org.knime.base.node.util.regex.ReplacementStrategy.WHOLE_STRING;
import static org.knime.database.node.TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA;
import static org.knime.database.node.TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA;

import java.sql.JDBCType;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.knime.base.node.util.regex.CaseMatching;
import org.knime.base.node.util.regex.PatternType;
import org.knime.base.node.util.regex.ReplacementStrategy;
import org.knime.core.data.def.DoubleCell.DoubleCellFactory;
import org.knime.core.data.def.IntCell.IntCellFactory;
import org.knime.core.data.def.StringCell.StringCellFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.KNIMEException;
import org.knime.database.DBDataObject;
import org.knime.database.node.TestConstants;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;

@SuppressWarnings("static-method")
final class DBColumnNameReplacerNodeModelTest {

    DBColumnNameReplacerNodeModel m_model;

    DBColumnNameReplacerNodeSettings m_settings;

    DBSession m_session;

    DBDataPortObject[] m_inputPort;

    DBDataPortObjectSpec[] m_inputPortSpec;

    DBDataObject m_dataObject;

    @BeforeEach
    public void setup() throws CanceledExecutionException, SQLException, InvalidSettingsException {
        DBHelper.registerDefaultDBSession();

        DBHelper.execute("CREATE TABLE testtable (COLUMN1 VARCHAR(255), COLUMN2 DECIMAL, COLUMN3 INT)");
        DBHelper.execute("INSERT INTO testtable VALUES ('a', 1.0, 1)");
        m_dataObject = DataHelper.dbDataObjectBuilder("SELECT * FROM testtable") //
            .with("COLUMN1", StringCellFactory.TYPE, JDBCType.VARCHAR) //
            .with("COLUMN2", DoubleCellFactory.TYPE, JDBCType.DECIMAL) //
            .with("COLUMN3", IntCellFactory.TYPE, JDBCType.INTEGER) //
            .build();

        var portObjectSpec = DBDataPortObjectSpec.create(null, TestConstants.TEST_SESSION_ID,
            KNIME_TO_EXTERNAL_MAPPING_DATA, EXTERNAL_TO_KNIME_MAPPING_DATA, () -> m_dataObject);

        m_inputPortSpec = new DBDataPortObjectSpec[]{portObjectSpec};
        m_inputPort = new DBDataPortObject[]{new DBDataPortObject(portObjectSpec, m_dataObject)};

        m_model = new DBColumnNameReplacerNodeModel(DBRenameColumnRegexNodeFactory.CONFIGURATION);
        m_settings = new DBColumnNameReplacerNodeSettings();
    }

    @AfterEach
    void teardown() throws SQLException {
        DBHelper.disposeDatabase();
    }

    @Test
    void testExecutesWithDefaultSettings() throws Exception {
        var outSpec = m_model.configure(m_inputPortSpec, m_settings);

        // configure should return a new spec that's the same as the old one, for default settings
        var columnsSameAfter = Arrays.deepEquals(outSpec[0].getDataTableSpec().getColumnNames(),
            m_inputPortSpec[0].getDataTableSpec().getColumnNames());

        assertTrue(columnsSameAfter, "Columns should be the same after configuration");

        m_model.execute(m_inputPort, m_settings);
    }

    @Test
    void testValidateFailsWithInvalidRegex() {
        m_settings.m_patternType = REGEX;
        m_settings.m_pattern = "[";

        assertThrows(InvalidSettingsException.class, () -> m_model.validateSettings(m_settings));
    }

    @Test
    void testValidatePassesWithValidRegex() throws InvalidSettingsException {
        m_settings.m_patternType = REGEX;
        m_settings.m_pattern = ".*";

        m_model.validateSettings(m_settings);
    }

    @Test
    void testWarnsWhenNoColumnsMatchPattern() throws Exception {
        m_settings.m_pattern = "xyz";

        var warningListener = new AtomicBoolean(false);
        m_model.addWarningListener(w -> warningListener.set(true));

        m_model.execute(m_inputPort, m_settings);

        assertTrue(warningListener.get(), "Expected warning to be issued");
    }

    @Test
    void testWarnsWhenOutputHasDuplicates() throws Exception {
        m_settings.m_pattern = ".*";
        m_settings.m_patternType = REGEX;
        m_settings.m_replacement = "x";

        var warningListener = new AtomicBoolean(false);
        m_model.addWarningListener(w -> warningListener.set(true));

        m_model.execute(m_inputPort, m_settings);

        assertTrue(warningListener.get(), "Expected warning to be issued");
    }

    @Test
    void testErrorsWhenGroupInReplacementButNotInPattern() throws Exception {
        m_settings.m_pattern = ".*";
        m_settings.m_patternType = REGEX;
        m_settings.m_replacement = "$1";

        var thrown =
            assertThrows(KNIMEException.KNIMERuntimeException.class, () -> m_model.execute(m_inputPort, m_settings));
        assertTrue(thrown.getMessage().contains("invalid group"), "Expected error message to contain 'invalid group'");
    }

    record TestCase(String pattern, String replacement, PatternType type, CaseMatching sensitivity,
        ReplacementStrategy strat, String... expectedColumns) {

        DBColumnNameReplacerNodeSettings settings() {
            return settings(new DBColumnNameReplacerNodeSettings());
        }

        DBColumnNameReplacerNodeSettings settings(final DBColumnNameReplacerNodeSettings objectToOverWrite) {
            objectToOverWrite.m_pattern = pattern;
            objectToOverWrite.m_replacement = replacement;
            objectToOverWrite.m_patternType = type;
            objectToOverWrite.m_caseSensitivity = sensitivity;
            objectToOverWrite.m_replacementStrategy = strat;
            return objectToOverWrite;
        }
    }

    static Stream<Arguments> provideTestCases() {
        return Stream.of( //
            // start testing LITERAL matching
            new TestCase("COLUMN1", "x", LITERAL, CASESENSITIVE, WHOLE_STRING, "x", "COLUMN2", "COLUMN3"), //
            new TestCase("column1", "x", LITERAL, CASESENSITIVE, WHOLE_STRING, "COLUMN1", "COLUMN2", "COLUMN3"), //
            new TestCase("column1", "x", LITERAL, CASEINSENSITIVE, WHOLE_STRING, "x", "COLUMN2", "COLUMN3"), //
            new TestCase("COLUMN(1)", "$1", LITERAL, CASESENSITIVE, //
                WHOLE_STRING, "COLUMN1", "COLUMN2", "COLUMN3"), //
            new TestCase("COLUMN1", "$1", LITERAL, CASESENSITIVE, //
                WHOLE_STRING, "$1", "COLUMN2", "COLUMN3"), //
            new TestCase("C", "x", LITERAL, CASESENSITIVE, WHOLE_STRING, "COLUMN1", "COLUMN2", "COLUMN3"), //
            new TestCase("C", "x", LITERAL, CASESENSITIVE, ALL_OCCURRENCES, "xOLUMN1", "xOLUMN2", "xOLUMN3"), //
            // test REGEX matching
            new TestCase("COLUMN(\\d)", "$1COLUMN", REGEX, CASESENSITIVE, WHOLE_STRING, "1COLUMN", "2COLUMN",
                "3COLUMN"), //
            new TestCase("column(\\d)", "$1xyz", REGEX, CASESENSITIVE, WHOLE_STRING, "COLUMN1", "COLUMN2", "COLUMN3"), //
            new TestCase("column(\\d)", "$1column", REGEX, CASEINSENSITIVE, WHOLE_STRING, "1column", "2column",
                "3column"), //
            new TestCase("\\d", "x", REGEX, CASESENSITIVE, WHOLE_STRING, "COLUMN1", "COLUMN2", "COLUMN3"), //
            new TestCase("\\d", "x", REGEX, CASESENSITIVE, ALL_OCCURRENCES, "COLUMNx", "COLUMNx (#1)", "COLUMNx (#2)"), //
            new TestCase("\\d", "&", REGEX, CASESENSITIVE, ALL_OCCURRENCES, "COLUMN&", "COLUMN& (#1)", "COLUMN& (#2)"), //
            // test WILDCARD matching
            new TestCase("COLUMN?", "x", WILDCARD, CASESENSITIVE, WHOLE_STRING, "x", "x (#1)", "x (#2)"), //
            new TestCase("col?", "x", WILDCARD, CASESENSITIVE, WHOLE_STRING, "COLUMN1", "COLUMN2", "COLUMN3"), //
            new TestCase("COL*", "x", WILDCARD, CASESENSITIVE, WHOLE_STRING, "x", "x (#1)", "x (#2)"), //
            new TestCase("col*", "x", WILDCARD, CASESENSITIVE, WHOLE_STRING, "COLUMN1", "COLUMN2", "COLUMN3"), //
            new TestCase("col*", "x", WILDCARD, CASEINSENSITIVE, WHOLE_STRING, "x", "x (#1)", "x (#2)"), //
            new TestCase("COL?", "x", WILDCARD, CASESENSITIVE, ALL_OCCURRENCES, "xMN1", "xMN2", "xMN3"), //
            new TestCase("col?", "x", WILDCARD, CASESENSITIVE, ALL_OCCURRENCES, "COLUMN1", "COLUMN2", "COLUMN3"), //
            new TestCase("col?", "x", WILDCARD, CASEINSENSITIVE, ALL_OCCURRENCES, "xMN1", "xMN2", "xMN3"), //
            new TestCase("COL(?)", "$1", WILDCARD, CASESENSITIVE, ALL_OCCURRENCES, "COLUMN1", "COLUMN2", "COLUMN3"), //
            new TestCase("COL?", "$1", WILDCARD, CASESENSITIVE, ALL_OCCURRENCES, "$1MN1", "$1MN2", "$1MN3") //
        ).map(Arguments::of);
    }

    @ParameterizedTest
    @MethodSource("provideTestCases")
    void doSpecTests(final TestCase tc) throws Exception {
        tc.settings(m_settings);

        var outSpecs = m_model.configure(m_inputPortSpec, m_settings);

        assertEquals(tc.expectedColumns.length, outSpecs[0].getDataTableSpec().getNumColumns(),
            "Expected same number of columns before and after");

        assertTrue(Arrays.equals(tc.expectedColumns, outSpecs[0].getDataTableSpec().getColumnNames()),
            "Expected columns to be in the correct order." //
                + "\n\n" //
                + "Expected: " + Arrays.toString(tc.expectedColumns) //
                + "\n\n" //
                + "But was: " + Arrays.toString(outSpecs[0].getDataTableSpec().getColumnNames()) //
        );
    }
}
