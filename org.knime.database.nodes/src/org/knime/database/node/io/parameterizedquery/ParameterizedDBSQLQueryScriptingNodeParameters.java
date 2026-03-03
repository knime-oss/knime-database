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
 *   Dec 23, 2025 (Marc Lehner): created
 */
package org.knime.database.node.io.parameterizedquery;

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

/**
 * Settings for the Parameterized DB Query Reader node.
 *
 * @author Marc Lehner
 */
public class ParameterizedDBSQLQueryScriptingNodeParameters implements NodeParameters {

    @Section(title = "Output Options")
    interface OutputOptionsSection {
    }

    @Section(title = "Input Type Mapping", sideDrawer = true)
    @After(OutputOptionsSection.class)
    @Advanced
    interface InputTypeMapping {
    }

    @Section(title = "Output Type Mapping", sideDrawer = true)
    @After(InputTypeMapping.class)
    @Advanced
    interface OutputTypeMapping {
    }

    // Needs to be named like this to persist it as "sql_statement"
    String m_sql_statement = ParameterizedDBSQLQueryNodeModel.DEFAULT_SQL_STATEMENT;

    @Widget(title = "Append input columns", description = """
            If selected, the columns from the input table will be appended to the output table.
            Only columns that are used in the looping SQL statement will be appended.
            """)
    @Persist(configKey = "append_input_columns")
    @Layout(OutputOptionsSection.class)
    boolean m_appendInputColumns = ParameterizedDBSQLQueryNodeModel.DEFAULT_APPEND_INPUT_COLUMNS;

    @Widget(title = "Include empty results", description = """
            If selected, all empty results will be appended to the output table and represented as
            missing cells. All input rows will be retained.
            """)
    @Persist(configKey = "include_empty_results")
    @Layout(OutputOptionsSection.class)
    boolean m_includeEmptyResults = ParameterizedDBSQLQueryNodeModel.DEFAULT_INCLUDE_EMPTY_RESULTS;

    @Widget(title = "Retain all columns", description = """
            If selected, all columns including columns that are not used in the looping SQL statement
            will be appended to the output table.
            """)
    @Persist(configKey = "retain_all_columns")
    @Layout(OutputOptionsSection.class)
    boolean m_retainAllColumns = ParameterizedDBSQLQueryNodeModel.DEFAULT_RETAIN_ALL_COLUMNS;

    @Widget(title = "Fail on error", description = """
            If selected, the node will fail if there is any error. Otherwise, the node will continue
            executing and all errors will be collected in the second output table.
            """)
    @Persist(configKey = "fail_if_exception")
    @Layout(OutputOptionsSection.class)
    boolean m_failIfException = ParameterizedDBSQLQueryNodeModel.DEFAULT_FAIL_IF_EXCEPTION;

    @Layout(InputTypeMapping.class)
    @Migration(DBInputTypeMappingMigration.class)
    DBInputTypeMappingParameters m_inputTypeMapping = new DBInputTypeMappingParameters();

    @Layout(OutputTypeMapping.class)
    @Migration(DBOutputTypeMappingMigration.class)
    DBOutputTypeMappingParameters m_outputTypeMapping = new DBOutputTypeMappingParameters();

    /**
     * Default constructor if no context is available.
     */
    protected ParameterizedDBSQLQueryScriptingNodeParameters() {
    }

    /**
     * Determines the default SQL statement based on the provided context and assigns it to {@link #m_sql_statement}.
     *
     * @param context the context containing the input port specifications to determine the default SQL statement
     */
    protected ParameterizedDBSQLQueryScriptingNodeParameters(final NodeParametersInput context) {
        m_sql_statement = context.getInPortSpec(1) //
            .filter(DBPortObject.class::isInstance) // note: this is the super interface for the spec classes
            .map(DBPortObject.class::cast) //
            .map(DBPortObject::getDBSession) //
            .map(DBSession::getDialect) //
            .map(ParameterizedDBSQLQueryNodeModel::getDefaultSqlStatementWithAlias) //
            .orElse(ParameterizedDBSQLQueryNodeModel.DEFAULT_SQL_STATEMENT);
    }
}
