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

package org.knime.database.node.io.looping;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelIntegerBounded;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.database.node.DBNodeConfig;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Configuration class for database looping node.
 *
 * @author Zkriya Rakhimberdiyev
 */
public class DBLoopingConfig implements DBNodeConfig {

    /**
     * A default value for the <em>Append input column</em> checkbox.
     */
    private static final boolean DEFAULT_APPEND_INPUT_COLUMNS = true;

    /**
     * A default value value for the <em>Include empty results</em> checkbox.
     */
    private static final boolean DEFAULT_INCLUDE_EMPTY_RESULTS = false;

    /**
     * A default value value for the <em>Retain all columns</em> checkbox.
     */
    private static final boolean DEFAULT_RETAIN_ALL_COLUMNS = false;

    /**
     * A default value value for the <em>Aggregate by row</em> checkbox.
     */
    private static final boolean DEFAULT_AGGREGATE_BY_ROW = false;

    /**
     * A default value value for the <em>Fail on error</em> checkbox.
     */
    private static final boolean DEFAULT_FAIL_IF_EXCEPTION = true;

    /**
     * A default value value for the <em>Read all</em> checkbox.
     */
    private static final boolean DEFAULT_READ_ALL = true;

    private final SettingsModelBoolean m_appendInputColumns =
            new SettingsModelBoolean("append_input_columns", DEFAULT_APPEND_INPUT_COLUMNS);

    private final SettingsModelBoolean m_includeEmptyResults =
            new SettingsModelBoolean("include_empty_results", DEFAULT_INCLUDE_EMPTY_RESULTS);

    private final SettingsModelBoolean m_retainAllColumns =
            new SettingsModelBoolean("retain_all_columns", DEFAULT_RETAIN_ALL_COLUMNS);

    private final SettingsModelBoolean m_failIfException =
            new SettingsModelBoolean("fail_if_exception", DEFAULT_FAIL_IF_EXCEPTION);

    private final SettingsModelBoolean m_readAll =
            new SettingsModelBoolean("read_all", DEFAULT_READ_ALL);

    private final SettingsModelBoolean m_aggregateByRow =
            new SettingsModelBoolean("aggregate_by_row", DEFAULT_AGGREGATE_BY_ROW);

    private final SettingsModelIntegerBounded m_noValuesPerQuery =
            new SettingsModelIntegerBounded("values_per_query",
                DBLoopingNodeModel.DEFAULT_NUMBER_OF_VALUES_PER_QUERY, 1, Integer.MAX_VALUE);

    private final SettingsModelString m_sqlStatement =
            new SettingsModelString("sql_statement", DBLoopingNodeModel.DEFAULT_SQL_STATEMENT);

    private final SettingsModelDatabaseDataTypeMapping m_knimeToExternal =
            new SettingsModelDatabaseDataTypeMapping("knime_to_external_mapping",
                DataTypeMappingDirection.KNIME_TO_EXTERNAL);

    private final SettingsModelDatabaseDataTypeMapping m_externalToKnime =
            new SettingsModelDatabaseDataTypeMapping("external_to_knime_mapping",
                DataTypeMappingDirection.EXTERNAL_TO_KNIME);

    /**
     * Gets the "Append Input Columns" settings model.
     *
     * @return a settings model for the "Append Input Columns" checkbox
     */
    public SettingsModelBoolean getAppendInputColumns() {
        return m_appendInputColumns;
    }

    /**
     * Gets the "Include Empty Results" settings model.
     *
     * @return a settings model for the "Include Empty Results" checkbox
     */
    public SettingsModelBoolean getIncludeEmptyResults() {
        return m_includeEmptyResults;
    }

    /**
     * Gets the "Retain All Columns" settings model.
     *
     * @return a settings model for the "Retain All Columns" checkbox
     */
    public SettingsModelBoolean getRetainAllColumns() {
        return m_retainAllColumns;
    }

    /**
     * Gets the "Fail If Exception" settings model.
     *
     * @return a settings model for the "Fail If Exception" checkbox
     */
    public SettingsModelBoolean getFailIfException() {
        return m_failIfException;
    }

    /**
     * Gets the "Aggregate by row" settings model.
     *
     * @return a settings model for the "Aggregate by row" checkbox
     */
    public SettingsModelBoolean getAggregateByRow() {
        return m_aggregateByRow;
    }

    /**
     * Gets the "Read all" settings model.
     *
     * @return a settings model for the "Read all" checkbox
     */
    public SettingsModelBoolean getReadAll() {
        return m_readAll;
    }

    /**
     * Gets the number of values per query settings model.
     *
     * @return the number of values per query settings
     */
    public SettingsModelIntegerBounded getNoValuesPerQuery() {
        return m_noValuesPerQuery;
    }

    /**
     * Gets the SQL statement settings model.
     *
     * @return the SQL statement settings
     */
    public SettingsModelString getSqlStatement() {
        return m_sqlStatement;
    }

    /**
     * Sets the SQL statement settings model.
     *
     * @param sqlStatement the new SQL statement
     */
    public void setSqlStatement(final String sqlStatement) {
        m_sqlStatement.setStringValue(sqlStatement);
    }


    /**
     * Gets the data type mapping for input settings.
     *
     * @return data type mapping for input settings
     */
    public SettingsModelDatabaseDataTypeMapping getKnimeToExternal() {
        return m_knimeToExternal;
    }

    /**
     * Gets the data type mapping for output settings.
     *
     * @return data type mapping for output settings
     */
    public SettingsModelDatabaseDataTypeMapping getExternalToKnime() {
        return m_externalToKnime;
    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_appendInputColumns.saveSettingsTo(settings);
        m_includeEmptyResults.saveSettingsTo(settings);
        m_retainAllColumns.saveSettingsTo(settings);
        m_failIfException.saveSettingsTo(settings);
        m_readAll.saveSettingsTo(settings);
        m_aggregateByRow.saveSettingsTo(settings);
        m_noValuesPerQuery.saveSettingsTo(settings);
        m_sqlStatement.saveSettingsTo(settings);
        m_knimeToExternal.saveSettingsTo(settings);
        m_externalToKnime.saveSettingsTo(settings);
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_appendInputColumns.validateSettings(settings);
        m_includeEmptyResults.validateSettings(settings);
        m_retainAllColumns.validateSettings(settings);
        m_failIfException.validateSettings(settings);
        m_readAll.validateSettings(settings);
        m_aggregateByRow.validateSettings(settings);
        m_noValuesPerQuery.validateSettings(settings);
        m_sqlStatement.validateSettings(settings);
        m_knimeToExternal.validateSettings(settings);
        m_externalToKnime.validateSettings(settings);
    }

    @Override
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_appendInputColumns.loadSettingsFrom(settings);
        m_includeEmptyResults.loadSettingsFrom(settings);
        m_retainAllColumns.loadSettingsFrom(settings);
        m_failIfException.loadSettingsFrom(settings);
        m_readAll.loadSettingsFrom(settings);
        m_aggregateByRow.loadSettingsFrom(settings);
        m_noValuesPerQuery.loadSettingsFrom(settings);
        m_sqlStatement.loadSettingsFrom(settings);
        m_knimeToExternal.loadSettingsFrom(settings);
        m_externalToKnime.loadSettingsFrom(settings);
    }
}
