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
 *   Apr 13, 2018 (Viktor Buria): created
 */
package org.knime.database.node.io.parameterizedquery;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.database.DatabaseQueryConnectionSettings;
import org.knime.core.util.Pair;
import org.knime.database.SQLQuery;

/**
 * SQL string parser.
 *
 * Instance of this class can parse the given SQL query and resolves the table placeholder and variables.
 *
 * @author Viktor Buria
 */
public class SQLStatementParser {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(SQLStatementParser.class);

    private final FlowVariableProvider m_variableProvider;

    /**
     * Constructs the SQL statement parser.
     *
     * @param variableProvider the {@link FlowVariableProvider} instance to provides access to flow variables
     */
    public SQLStatementParser(final FlowVariableProvider variableProvider) {
        m_variableProvider = variableProvider;
    }

    /**
     * Parses the given SQL query and resolves the table placeholder and variables.
     *
     * @param sqlStatement the query used to replace the table placeholder (the incoming query from the Database
     *            Connector)
     * @param dataSpec the input data specification
     * @param inputQuery the initial query from the input port
     * @return the parsed SQL statement wrapped into the {@link SQLQuery} and the list of data columns for substitution
     */
    public Pair<SQLQuery, List<String>> parseSQLStatement(final String sqlStatement, final DataTableSpec dataSpec,
        final String inputQuery) {

        // Replace the "#table#" placeholder with the input query
        String resultQuery =
            sqlStatement.replaceAll(DatabaseQueryConnectionSettings.TABLE_PLACEHOLDER, "(" + inputQuery + ")");

        // Replace the flowVariable placeholder with the actual value
        resultQuery = FlowVariableResolver.parse(resultQuery, m_variableProvider);

        // Parse the data column and replace with "?"
        final Pair<String, List<String>> r = parseDataColumns(dataSpec, resultQuery);

        return new Pair<>(new SQLQuery(r.getFirst()), r.getSecond());

    }

    /**
     * Parsed the given SQL query and resolves the column placeholder.
     *
     * @param dataSpec the input {@link DataTableSpec}
     * @param query the query to parse
     * @return the parsed query and list of data columns for substitution
     */
    private static Pair<String, List<String>> parseDataColumns(final DataTableSpec dataSpec, final String query) {
        final List<String> dataColumns = new ArrayList<>();
        String command = query;
        int currentIndex = 0;
        do {
            currentIndex = command.indexOf("$", currentIndex);
            if (currentIndex < 0) {
                break;
            }

            // Not a special character
            if (currentIndex > 0 && command.charAt(currentIndex - 1) == '\\') {
                currentIndex++;
                continue;
            }

            int endIndex = command.indexOf("$", currentIndex + 1);
            if (endIndex < 0) {
                final String badVarName = command.substring(currentIndex + 1);
                throw new IllegalArgumentException("Variable identifier \"" + badVarName + "\" is not closed.");
            }

            // Find the endIndex
            while (command.charAt(endIndex - 1) == '\\') {
                endIndex = command.indexOf("$", endIndex + 1);
                if (endIndex < 0) {
                    final String badVarName = command.substring(currentIndex + 1);
                    throw new IllegalArgumentException("Variable identifier \"" + badVarName + "\" is not closed.");
                }
            }

            final String column = command.substring(currentIndex + 1, endIndex).replace("\\$", "$");
            if (dataSpec.containsName(column)) {
                dataColumns.add(column);
            } else {
                throw new IllegalArgumentException("Column " + column + " doesn't exist in the input table.");
            }

            final String var = command.substring(currentIndex, endIndex + 1);
            command = command.replace(var, "?");

        } while (true);

        LOGGER.debug("Query after resolving data columns: " + command);

        return new Pair<>(command, Collections.unmodifiableList(dataColumns));
    }

}
