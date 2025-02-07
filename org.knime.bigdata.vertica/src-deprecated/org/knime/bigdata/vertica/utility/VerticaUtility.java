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

package org.knime.bigdata.vertica.utility;

import org.knime.bigdata.vertica.aggregation.SumFloatDistinctDBAggregationFunction;
import org.knime.core.node.port.database.DatabaseUtility;
import org.knime.core.node.port.database.StatementManipulator;
import org.knime.core.node.port.database.aggregation.function.AvgDistinctDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.CorrDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.CountDistinctDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.CovarPopDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.CovarSampDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.MaxDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.MinDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.RegrAvgXDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.RegrAvgYDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.RegrCountDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.RegrInterceptDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.RegrR2DBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.RegrSXXDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.RegrSXYDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.RegrSYYDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.RegrSlopeDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.StdDevPopDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.StdDevSampDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.SumDistinctDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.VarPopDBAggregationFunction;
import org.knime.core.node.port.database.aggregation.function.VarSampDBAggregationFunction;
import org.knime.core.node.port.database.tablecreator.DBTableCreator;
import org.knime.core.node.port.database.tablecreator.DBTableCreatorIfNotExistsImpl;


/**
 * Database utility for Impala.
 *
 * @author Tobias Koetter, KNIME AG, Zurich, Switzerland
 */
@Deprecated
public class VerticaUtility extends DatabaseUtility {
    /**The unique database identifier.*/
    public static final String DATABASE_IDENTIFIER = "vertica";

    /** The driver's class name. */
    public static final String DRIVER = VerticaDriverFactory.DRIVER;

    private static final StatementManipulator MANIPULATOR = new VerticaStatementManipulator();

    /**
     * Constructor.
     */
    public VerticaUtility() {
        super(DATABASE_IDENTIFIER, MANIPULATOR, new VerticaDriverFactory(),
            new AvgDistinctDBAggregationFunction.Factory(), new CorrDBAggregationFunction.Factory(),
            new  CountDistinctDBAggregationFunction.Factory(), new CovarPopDBAggregationFunction.Factory(),
            new CovarSampDBAggregationFunction.Factory(), new MaxDBAggregationFunction.Factory(),
            new MinDBAggregationFunction.Factory(), new RegrAvgXDBAggregationFunction.Factory(),
            new RegrAvgYDBAggregationFunction.Factory(), new RegrCountDBAggregationFunction.Factory(),
            new RegrInterceptDBAggregationFunction.Factory(), new RegrR2DBAggregationFunction.Factory(),
            new RegrSlopeDBAggregationFunction.Factory(), new RegrSXXDBAggregationFunction.Factory(),
            new RegrSXYDBAggregationFunction.Factory(), new RegrSYYDBAggregationFunction.Factory(),
            new StdDevPopDBAggregationFunction.Factory(), new StdDevSampDBAggregationFunction.Factory(),
            new SumDistinctDBAggregationFunction.Factory(), new SumFloatDistinctDBAggregationFunction.Factory(),
            new VarPopDBAggregationFunction.Factory(), new VarSampDBAggregationFunction.Factory());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supportsDelete() {
        return true;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supportsUpdate() {
        return true;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supportsInsert() {
        return true;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supportsCase() {
        return true;
    }

    @Override
    public boolean supportsRandomSampling() {
        return true;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBTableCreator getTableCreator(final String schema, final String tableName, final boolean isTempTable) {
        return new DBTableCreatorIfNotExistsImpl(getStatementManipulator(), schema, tableName, isTempTable);
    }
}
