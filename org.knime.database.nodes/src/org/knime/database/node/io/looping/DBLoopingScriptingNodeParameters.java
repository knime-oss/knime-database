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
 *   30 Dec 2025 (chaubold): created
 */
package org.knime.database.node.io.looping;

import org.knime.database.node.webui.typemapping.DBInputTypeMappingParameters;
import org.knime.database.node.webui.typemapping.DBOutputTypeMappingParameters;
import org.knime.database.node.webui.typemapping.DBTypeMappingPersistorUtils.DBInputTypeMappingMigration;
import org.knime.database.node.webui.typemapping.DBTypeMappingPersistorUtils.DBOutputTypeMappingMigration;
import org.knime.database.port.DBPortObject;
import org.knime.database.session.DBSession;
import org.knime.node.parameters.Advanced;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.migration.Migration;
import org.knime.node.parameters.persistence.Persist;
import org.knime.node.parameters.widget.number.NumberInputWidget;
import org.knime.node.parameters.widget.number.NumberInputWidgetValidation.MinValidation.IsNonNegativeValidation;

/**
 * Configuration parameters for the DB Looping node.
 *
 * @author Carsten Haubold, KNIME GmbH, Konstanz, Germany
 */
class DBLoopingScriptingNodeParameters implements NodeParameters {

    @Section(title = "Loop Settings")
    interface LoopSettings {
    }

    @Section(title = "Input Type Mapping", sideDrawer = true)
    @After(LoopSettings.class)
    @Advanced
    interface InputTypeMapping {
    }

    @Section(title = "Output Type Mapping", sideDrawer = true)
    @After(InputTypeMapping.class)
    @Advanced
    interface OutputTypeMapping {
    }

    // Needs to be named like this to persist it as "sql_statement"
    String m_sql_statement = "SELECT * FROM #table#";

    @Widget(title = "No of values per query", description = """
            Specifies the number of values sent with each SQL query e.g. 3 will result in using the values of 3 rows
            from the input KNIME data table within each query sent to the database for execution.
            The last query will use <i>NULL</i> for any missing values in the last query e.g. the last query for a
            table with 5 rows and 2 values per query will have the last value from the table and one <i>NULL</i> in
            the last query sent to the database.
            """)
    @NumberInputWidget(minValidation = IsNonNegativeValidation.class)
    @Persist(configKey = "values_per_query")
    @Layout(LoopSettings.class)
    int m_noValuesPerQuery = DBLoopingNodeModel.DEFAULT_NUMBER_OF_VALUES_PER_QUERY;

    @Widget(title = "Read all", description = """
            Execute a single query with all values of the selected columns from the input table.
            """)
    @Persist(configKey = "read_all")
    @Layout(LoopSettings.class)
    boolean m_readAll = true;

    @Widget(title = "Aggregate by row", description = """
            If checked, then the final output table will only contain one row per query.
            If the query returns multiple results each column values are aggregated into a collection.
            """)
    @Persist(configKey = "aggregate_by_row")
    @Layout(LoopSettings.class)
    boolean m_aggregateByRow = false;

    @Widget(title = "Append input columns", description = """
            If checked, then the columns from the input table will be appended to the
            output table. Only columns that are used in the looping SQL statement will be appended.
            """)
    @Persist(configKey = "append_input_columns")
    @Layout(LoopSettings.class)
    boolean m_appendInputColumns = true;

    @Widget(title = "Include empty results", description = """
            If checked, then all empty results will be appended to the output table and represented as Missing Cell.
            All input rows will be retained.
            """)
    @Persist(configKey = "include_empty_results")
    @Layout(LoopSettings.class)
    boolean m_includeEmptyResults = false;

    @Widget(title = "Retain all columns", description = """
            If checked, then all columns including columns that are not used in the looping SQL statement
            will be appended to the output table.
            """)
    @Persist(configKey = "retain_all_columns")
    @Layout(LoopSettings.class)
    boolean m_retainAllColumns = false;

    @Widget(title = "Fail on error", description = """
            If checked, then the node will fail if there is any error. Otherwise, the
            node will continue executing and all errors will be collected in the second output table.
            """)
    @Persist(configKey = "fail_if_exception")
    @Layout(LoopSettings.class)
    boolean m_failIfException = true;

    @Layout(InputTypeMapping.class)
    @Migration(DBInputTypeMappingMigration.class)
    DBInputTypeMappingParameters m_inputTypeMapping = new DBInputTypeMappingParameters();

    @Layout(OutputTypeMapping.class)
    @Migration(DBOutputTypeMappingMigration.class)
    DBOutputTypeMappingParameters m_outputTypeMapping = new DBOutputTypeMappingParameters();

    /**
     * Default constructor if no context is available.
     */
    protected DBLoopingScriptingNodeParameters() {
    }

    /**
     * Determines the default SQL statement based on the provided context and assigns it to {@link #m_sql_statement}.
     *
     * @param context the context containing the input port specifications to determine the default SQL statement
     */
    protected DBLoopingScriptingNodeParameters(final NodeParametersInput context) {
        m_sql_statement = context.getInPortSpec(1) //
            .filter(DBPortObject.class::isInstance) // note: this is the super interface for the spec classes
            .map(DBPortObject.class::cast) //
            .map(DBPortObject::getDBSession) //
            .map(DBSession::getDialect) //
            .map(DBLoopingNodeModel::getDefaultSqlStatementWithAlias) //
            .orElse(DBLoopingNodeModel.DEFAULT_SQL_STATEMENT);
    }
}
