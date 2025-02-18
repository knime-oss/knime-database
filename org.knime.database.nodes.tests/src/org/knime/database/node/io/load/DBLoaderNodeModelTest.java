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
package org.knime.database.node.io.load;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.knime.database.node.testing.framework.helper.DBHelper.execute;
import static org.knime.database.node.testing.framework.helper.DBHelper.executeQuery;
import static org.knime.database.node.testing.framework.helper.DataHelper.bufferedDataTableBuilder;
import static org.knime.database.node.testing.framework.helper.DataHelper.dataTableSpecBuilder;

import java.sql.SQLException;

import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.extension.h2.H2;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DataHelper.DataTableSpecBuilder;

@SuppressWarnings("javadoc")
public class DBLoaderNodeModelTest extends DBNodeModelTest<DBLoaderNodeModel> {

    private static final String COLUMN_NAME_FIRST_MATCHING = "INT_VAL";

    private static final String COLUMN_NAME_FIRST_NOT_MATCHING = "interger_value";

    private static final String COLUMN_NAME_SECOND_MATCHING = "STR_VAL";

    private static final String MESSAGE_COLUMN_COUNT_IS_DIFFERENT = "The input and database columns do not match."
        + " The input column count is 1, the database column count is 2.";

    private static final String MESSAGE_COLUMN_NAMES_DO_NOT_MATCH = "The input and database columns do not match:"
        + " The input column name at index 1 is \"interger_value\", the database column name is \"INT_VAL\".";

    private static final String MESSAGE_COLUMN_TYPES_DO_NOT_MATCH = "The input and database columns do not match:"
        + " The input column type at index 1 is \"VARCHAR\", the database column type is \"INTEGER\".";

    private static final String MESSAGE_COLUMNS_DO_NOT_MATCH =
        "The input and database columns do not match." + " Please see the 2 differences in the log.";

    private static final String MESSAGE_DATABASE_TYPE_CHANGED_TO_H2 =
        "The database type has been changed to H2. Please confirm the new settings in the dialog.";

    private static void createDatabaseTable(final String tableName) throws SQLException {
        execute("CREATE TABLE \"" + tableName + "\" (int_val integer, str_val varchar(20))");
    }

    private static DataTableSpec createDataTableSpec() {
        return createDataTableSpec(COLUMN_NAME_FIRST_MATCHING, COLUMN_NAME_SECOND_MATCHING);
    }

    private static DataTableSpec createDataTableSpec(final String firstColumnName, final String secondColumnName) {
        return createDataTableSpec(firstColumnName, IntCell.TYPE, secondColumnName, StringCell.TYPE);
    }

    private static DataTableSpec createDataTableSpec(final String firstColumnName, final DataType firstColumnType,
        final String secondColumnName, final DataType secondColumnType) {
        final DataTableSpecBuilder builder = dataTableSpecBuilder().with(firstColumnName, firstColumnType);
        if (secondColumnName != null) {
            builder.with(secondColumnName, secondColumnType);
        }
        return builder.build();
    }

    @Test
    public void canConfigureNode() throws Throwable {
        final String tableName = "loaded_data_0";
        createDatabaseTable(tableName);
        configureNode(tableName, createDataTableSpec());
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        final String tableName = "loaded_data_1";
        createDatabaseTable(tableName);
        final DataTableSpec tableSpecification = createDataTableSpec();
        configureNode(tableName, tableSpecification);
        // when
        final PortObject[] portObjects =
            executeNode(createBufferedDataTable(tableSpecification), createDBSessionPortObject(), null);
        // then
        assertThat(portObjects, is(arrayWithSize(1)));
        final Object[][] result = executeQuery("SELECT * FROM \"loaded_data_1\" ORDER BY int_val");
        assertThat(result, is(Matchers.<Object[]> arrayWithSize(5)));
        assertThat(result[0][0], is(equalTo(0)));
        assertThat(result[0][1], is(equalTo("zero")));
        assertThat(result[1][0], is(equalTo(1)));
        assertThat(result[1][1], is(equalTo("one")));
        assertThat(result[2][0], is(equalTo(2)));
        assertThat(result[2][1], is(equalTo("two")));
        assertThat(result[3][0], is(equalTo(3)));
        assertThat(result[3][1], is(equalTo("three")));
        assertThat(result[4][0], is(equalTo(4)));
        assertThat(result[4][1], is(equalTo("four")));
    }

    @Test
    public void throwException_whenColumnCountIsDifferent() throws Throwable {
        // given
        final String tableName = "loaded_data_2";
        createDatabaseTable(tableName);

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> configureNode(tableName, createDataTableSpec(COLUMN_NAME_FIRST_MATCHING, null)));

        // then
        MatcherAssert.assertThat("Should have the correct exception message", exception.getMessage(),
            is(equalTo(MESSAGE_COLUMN_COUNT_IS_DIFFERENT)));
    }

    @Test
    public void throwException_whenColumnNamesAreDifferent() throws Throwable {
        // given
        final String tableName = "loaded_data_3";
        createDatabaseTable(tableName);

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class, () -> configureNode(tableName,
            createDataTableSpec(COLUMN_NAME_FIRST_NOT_MATCHING, COLUMN_NAME_SECOND_MATCHING)));

        // then
        MatcherAssert.assertThat("Should have the correct exception message", exception.getMessage(),
            is(equalTo(MESSAGE_COLUMN_NAMES_DO_NOT_MATCH)));
    }

    @Test
    public void throwException_whenColumnTypesAreDifferent() throws Throwable {
        // given
        final String tableName = "loaded_data_4";
        createDatabaseTable(tableName);

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> configureNode(tableName, createDataTableSpec(COLUMN_NAME_FIRST_MATCHING, StringCell.TYPE,
                COLUMN_NAME_SECOND_MATCHING, StringCell.TYPE)));

        // then
        MatcherAssert.assertThat("Should have the correct exception message", exception.getMessage(),
            is(equalTo(MESSAGE_COLUMN_TYPES_DO_NOT_MATCH)));
    }

    @Test
    public void throwException_whenMultipleColumnsAreDifferent() throws Throwable {
        // given
        final String tableName = "loaded_data_4";
        createDatabaseTable(tableName);

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> configureNode(tableName, createDataTableSpec(COLUMN_NAME_FIRST_NOT_MATCHING, StringCell.TYPE,
                COLUMN_NAME_SECOND_MATCHING, IntCell.TYPE)));

        // then
        MatcherAssert.assertThat("Should have the correct exception message", exception.getMessage(),
            is(equalTo(MESSAGE_COLUMNS_DO_NOT_MATCH)));
    }

    @Test
    public void throwException_whenNewNodeReceivesDatabaseType() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> connectToInPorts(createDataTableSpec(), createDBSessionPortObjectSpec(), null));

        // then
        MatcherAssert.assertThat("Should have the correct exception message", exception.getMessage(),
            is(equalTo(MESSAGE_DATABASE_TYPE_CHANGED_TO_H2)));
    }

    @Test
    public void throwException_whenSessionDoesNotExist() throws Throwable {
        // given
        createNodeWithInputPorts();

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> connectToInPorts(createDataTableSpec(), createDBSessionPortObjectSpec(), null));

        // then
        assertEquals("Database connection does not exist. Please reset the corresponding connector node.",
            exception.getMessage(), "Should have the correct exception message");
    }

    @Override
    protected NodeFactory<DBLoaderNodeModel> createNodeFactory() {
        return new DBLoaderNodeFactory();
    }

    private void configureNode(final String tableName, final DataTableSpec tableSpecification) throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        try {
            connectToInPorts(tableSpecification, createDBSessionPortObjectSpec(), null);
        } catch (final InvalidSettingsException exception) {
            if (!MESSAGE_DATABASE_TYPE_CHANGED_TO_H2.equals(exception.getMessage())) {
                throw exception;
            }
        }
        final NodeSettings settings = new NodeSettings("");
        openConfigureDialog(settings);
        // when
        settings.addString("dbType", H2.DB_TYPE.getId());
        final NodeSettingsWO tableNameSettings = settings.addNodeSettings("tableName");
        tableNameSettings.addString("schema", "PUBLIC");
        tableNameSettings.addString("table", tableName);
        final NodeSettingsWO fileFormatSettings = settings.addNodeSettings("fileFormat");
        fileFormatSettings.addString("colSeparator", ",");
        fileFormatSettings.addString("missing", "");
        fileFormatSettings.addString("quoteBegin", "\"");
        fileFormatSettings.addString("quoteEnd", "\"");
        fileFormatSettings.addString("quoteMode", "STRINGS");
        fileFormatSettings.addString("quoteReplacement", "");
        fileFormatSettings.addString("sepReplacePattern", "");
        fileFormatSettings.addBoolean("ReplSepInStrings", false);
        fileFormatSettings.addBoolean("writeColHeader", true);
        fileFormatSettings.addBoolean("writeRowHeader", false);
        fileFormatSettings.addChar("decimalSeparator", '.');
        fileFormatSettings.addString("lineEndingMode", "SYST");
        fileFormatSettings.addString("charSet", UTF_8.name());
        fileFormatSettings.addBoolean("scientificExtrema", true);
        final PortObjectSpec[] portObjectSpecs =
            closeConfigureDialog(settings, tableSpecification, createDBSessionPortObjectSpec(), null);
        // then
        assertThat(portObjectSpecs, is(arrayWithSize(1)));
    }

    private BufferedDataTable createBufferedDataTable(final DataTableSpec tableSpecification) {
        return bufferedDataTableBuilder(tableSpecification, getContext())
            .withRow(new IntCell(0), new StringCell("zero")).withRow(new IntCell(1), new StringCell("one"))
            .withRow(new IntCell(2), new StringCell("two")).withRow(new IntCell(3), new StringCell("three"))
            .withRow(new IntCell(4), new StringCell("four")).build();
    }

}
