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
 *   17.06.2014 (thor): created
 */
package org.knime.database.connectors.sqlserver.utility;

import java.io.IOException;

import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.database.DatabaseUtility;
import org.knime.core.node.port.database.StatementManipulator;
import org.knime.core.node.port.database.aggregation.function.AvgDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.AvgDistinctDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.CountDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.CountDistinctDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.MaxDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.MinDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.SumDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.SumDistinctDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.sqlserver.ChecksumDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.sqlserver.CountBigDistinctDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.sqlserver.StdDevDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.sqlserver.StdDevPDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.sqlserver.VarDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.sqlserver.VarPDBAggregationFunction;
import org.knime.core.node.port.database.connection.DBDriverFactory;
import org.knime.core.node.port.database.connection.DefaultDBDriverFactory;
import org.knime.core.node.port.database.tablecreator.DBTableCreator;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;


/**
 * Database utility for MS SQL Server.
 *
 * @author Thorsten Meinl, KNIME AG, Zurich, Switzerland
 * @author David Kolb, KNIME GmbH, Konstanz, Germany
 */
public class SQLServerUtility extends DatabaseUtility {
    private static class SQLServerStatementManipulator extends StatementManipulator {
        /**
         * Constructor of class {@link SQLServerStatementManipulator}.
         */
        public SQLServerStatementManipulator() {
            super(true);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String limitRows(final String sql, final long count) {
            return "SELECT TOP " + count + " * FROM (" + sql + ") " + getTempTableName();
        }


        @Override
        public String randomRows(final String sql, final long count) {
            return "SELECT TOP " + count + " * FROM (" + sql + ") " + getTempTableName() + " ORDER BY NEWID()";
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String[] createTableAsSelect(final String tableName, final String query) {
            return new String[] {"SELECT * INTO " + tableName + " FROM (" + query + ") as "
                    + getTempTableName()};
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String dropTable(final String tableName, final boolean cascade) {
            //sql server does not support the cascade option
            return super.dropTable(tableName, false);
        }
    }

    private static final StatementManipulator MANIPULATOR = new SQLServerStatementManipulator();

    /** The unique database identifier */
    private static final String DATABASE_IDENTIFIER = "sqlserver";

    private static final NodeLogger LOGGER = NodeLogger.getLogger(SQLServerUtility.class);

    /**
     * Constructor.
     */
    public SQLServerUtility() {
        this(DATABASE_IDENTIFIER, getFactory());
    }

    /**
     * Constructor, allowing extension of {@link SQLServerUtility}.
     * @param databaseIdentifier The database identifier for the ServerUtility.
     * @param driverFactory The driver factory creating the driver corresponding to this ServerUtility.
     */
    protected SQLServerUtility(final String databaseIdentifier, final DBDriverFactory driverFactory) {
        super(databaseIdentifier, MANIPULATOR, driverFactory,
            new AvgDBAggregationFunction.Factory(), new AvgDistinctDBAggregationFunction.Factory(),
            new ChecksumDBAggregationFunction.Factory(), new CountDBAggregationFunction.Factory(),
            new CountBigDistinctDBAggregationFunction.Factory(), new CountDistinctDBAggregationFunction.Factory(),
            new MaxDBAggregationFunction.Factory(), new MinDBAggregationFunction.Factory(),
            new SumDBAggregationFunction.Factory(), new SumDistinctDBAggregationFunction.Factory(),
            new StdDevDBAggregationFunction.Factory(), new StdDevPDBAggregationFunction.Factory(),
            new VarDBAggregationFunction.Factory(), new VarPDBAggregationFunction.Factory());
    }

    /**
     * Try to load the Microsoft JDBC driver ({@link SQLServerDriverFactory#DRIVER_NAME}) and create the
     * driver factory. If the fragment containing the Microsoft driver is not installed,
     * {@link SQLServerJTDSDriverFactory#DRIVER_NAME} will be used.
     */
    private static DefaultDBDriverFactory getFactory() {
        DefaultDBDriverFactory driverFactory = null;
        Bundle bundle = FrameworkUtil.getBundle(SQLServerUtility.class);
        try {
            bundle.loadClass(SQLServerDriverFactory.DRIVER_NAME);
            driverFactory = new SQLServerDriverFactory(bundle);
        } catch (ClassNotFoundException | IOException ex) {
            // driver fragment not installed
            LOGGER.debug("Microsoft JDBC Driver For SQL Server seems not to be installed", ex);
        }
        return driverFactory;
    }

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
    public DBTableCreator getTableCreator(final String schema, final String tableName, final boolean isTempTable) {
        return new SQLServerTableCreator(getStatementManipulator(), schema, tableName, isTempTable);
    }
}
