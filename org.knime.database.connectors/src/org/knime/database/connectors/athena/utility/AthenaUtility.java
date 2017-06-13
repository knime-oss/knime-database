/*
 * ------------------------------------------------------------------------
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Jun 6, 2017 (oole): created
 */
package org.knime.database.connectors.athena.utility;

import org.knime.core.node.port.database.DatabaseQueryConnectionSettings;
import org.knime.core.node.port.database.DatabaseUtility;
import org.knime.core.node.port.database.StatementManipulator;
import org.knime.core.node.port.database.aggregation.function.AvgDistinctDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.CorrDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.CountDistinctDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.CovarPopDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.CovarSampDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.MaxDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.MinDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.StdDevPopDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.StdDevSampDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.SumDistinctDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.VarPopDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.VarSampDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.postgresql.ArrayAggDBAggregationFunction;
import org.knime.core.node.port.database.reader.DBReader;
import org.knime.core.node.port.database.tablecreator.DBTableCreator;
import org.knime.core.node.port.database.tablecreator.DBTableCreatorIfNotExistsImpl;

/**
 * The extended {@link DatabaseUtility} for Amazon Athena.
 *
 * @author Ole Ostergaard, KNIME.com
 */
public class AthenaUtility extends DatabaseUtility {
    private static class AthenaStatementManipulator extends StatementManipulator {

        /**
         * Constructor of class {@link AthenaStatementManipulator}.
         */
        public AthenaStatementManipulator() {
            super(true);
        }


        /**
         * {@inheritDoc}
         */
        @Override
        public String unquoteColumn(final String colName) {
            // Athena's JDBC drivers always adds the table name to the column names
            return colName.replaceFirst("^[^\\.]*\\.", "");
        }


        /**
         * {@inheritDoc}
         */
        @Override
        public String getValidColumnName(final String colName) {
            // Athena only allows "_" as special character
            return colName.replaceAll("[^0-9a-zA-Z_]", "_");
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String quoteIdentifier(final String identifier) {
            return getValidColumnName(identifier);
        }

        /**
         * {@inheritDoc}
         * @deprecated
         */
        @Deprecated
        @Override
        public String quoteColumn(final String colName) {
            return getValidColumnName(colName);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String forMetadataOnly(final String sql) {
            return limitRows(sql, 0);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String randomRows(final String sql, final long count) {
            final String tmp = "SELECT * FROM (" + sql + ") " + getTempTableName() + "DISTRIBUTE BY rand() SORT BY rand() LIMIT " + count;
            return tmp;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String[] createTableAsSelect(final String tableName, final String query) {
            return new String[] {"CREATE TABLE " + quoteIdentifier(tableName) + " AS " + query};
        }
    }


    private static final StatementManipulator MANIPULATOR = new AthenaStatementManipulator();

    /** The unique database identifier. */
    public static final String DATABASE_IDENTIFIER = "athena";

    /** The driver's class name. */
    public static final String DRIVER = AthenaDriverFactory.DRIVER;

    /**
     * Constructor.
     */
    public AthenaUtility() {
        super(DATABASE_IDENTIFIER, MANIPULATOR, new AthenaDriverFactory(), new ArrayAggDBAggregationFunction.Factory(),
            new CountDistinctDBAggregationFunction.Factory(), new SumDistinctDBAggregationFunction.Factory(),
            new AvgDistinctDBAggregationFunction.Factory(), new MinDBAggregationFunction.Factory(),
            new MaxDBAggregationFunction.Factory(), new VarPopDBAggregationFunction.Factory(),
            new VarSampDBAggregationFunction.Factory(), new StdDevPopDBAggregationFunction.Factory(),
            new StdDevSampDBAggregationFunction.Factory(), new CovarPopDBAggregationFunction.Factory(),
            new CovarSampDBAggregationFunction.Factory(), new CorrDBAggregationFunction.Factory());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supportsRandomSampling() {
        return true;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supportsCase() {
        return true;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supportsInsert() {
        return false;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supportsUpdate() {
        return false;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supportsDelete() {
        return false;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBTableCreator getTableCreator(final String schema, final String tableName, final boolean isTempTable) {
        return new DBTableCreatorIfNotExistsImpl(getStatementManipulator(), schema, tableName, isTempTable);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBReader getReader(final DatabaseQueryConnectionSettings querySettings) {
        return new AthenaReader(querySettings);
    }
}
