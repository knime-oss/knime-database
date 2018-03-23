/*
 * ------------------------------------------------------------------------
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
 * -------------------------------------------------------------------
 *
 */
package org.knime.database.node.manipulation.sampling;

import java.io.IOException;
import java.sql.JDBCType;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.MissingCell;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.datatype.converter.registry.impl.DefaultDBTypeConverterRegistry;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.node.DBDataNodeModel;
import org.knime.database.node.manipulation.sampling.method.CountMethod;
import org.knime.database.node.manipulation.sampling.method.SamplingMethod;
import org.knime.database.session.DBSession;

/**
 * Node model class for database sampling node.
 *
 * @author Mor Kalla
 */
final class DBSamplingNodeModel extends DBDataNodeModel {

    private static final double MAX_RELATIVE_FRACTION = 100.0;

    private static final double STATUS_CALCULATION_NUMBER_OF_ROWS = 0.2;

    private static final double STATUS_CALCULATING_LIMITS = 0.7;

    private static final double STATUS_CREATING_QUERY = 0.9;

    private final DBSamplingNodeConfig m_config = new DBSamplingNodeConfig();

    /**
     * {@inheritDoc}
     */
    @Override
    protected DBDataObject configure(final DBSession session, final DBDataObject dbDataObject)
        throws InvalidSettingsException {
        if (m_config.getStratified().getBooleanValue()) {
            final DataTableSpec tableSpec = dbDataObject.getKNIMETableSpec();
            if (!tableSpec.containsName(m_config.getClassColumnName().getStringValue())) {
                throw new InvalidSettingsException("Please choose a suitable column for stratified sampling.");
            }
        }
        return dbDataObject;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected DBDataObject execute(final ExecutionContext exec, final DBSession session, final DBDataObject data)
        throws Exception {
        return createDBDataObject(exec, session, data);

    }

    private DBDataObject createDBDataObject(final ExecutionMonitor exec, final DBSession session,
        final DBDataObject data)
        throws CanceledExecutionException, SQLException, InvalidSettingsException, IOException {

        final SamplingMethod samplingMethod = SamplingMethod.getMethod(m_config.getSamplingMethod().getStringValue());
        final boolean useRandomSampling = SamplingMethod.RANDOM.equals(samplingMethod);

        final CountMethod countMethod = CountMethod.getMethod(m_config.getCountMethod().getStringValue());
        final boolean absolute = CountMethod.ABSOLUTE.equals(countMethod);

        final SQLQuery newQuery = m_config.getStratified().getBooleanValue()
            ? createStratifiedQuery(exec, session, data, useRandomSampling, absolute)
            : createQuery(exec, session, data, useRandomSampling, absolute);

        exec.setMessage("Retrieving result specification.");
        return session.getAgent().getDBMetaDataReader().getDBDataObject(exec, newQuery);
    }

    private SQLQuery createQuery(final ExecutionMonitor exec, final DBSession session, final DBDataObject data,
        final boolean useRandomSampling, final boolean absolute)
        throws CanceledExecutionException, SQLException, IOException {

        long valueToLimit;
        final DBSQLDialect dialect = session.getAgent().getDialect();
        final DBSQLDialectParameters dialectParameters = session.getAgent().getDialectParameters();

        if (!absolute) {
            exec.setProgress(STATUS_CALCULATION_NUMBER_OF_ROWS, "Calculating number of rows.");

            final SQLQuery countQuery =
                dialect.dataManipulation().createCountFromQuery(data.getQuery(), dialectParameters);

            final ReaderFunction<Integer> counterFunction = rowOutput -> {
                return rowOutput.hasNext() ? Integer.parseInt(rowOutput.next().getCell(0).toString()) : 0;
            };

            final int totalCount = session.getAgent().getDBReader().readTable(counterFunction, exec, countQuery,
                new BinaryObjectCellFactory(),
                DefaultDBTypeConverterRegistry.getInstance().getDB2KnimeDefaultConverter(JDBCType.INTEGER));

            valueToLimit =
                Math.round(m_config.getRelativeFraction().getDoubleValue() / MAX_RELATIVE_FRACTION * totalCount);

            exec.setProgress(STATUS_CALCULATING_LIMITS, "Calculating limits.");
            exec.checkCanceled();

            if (valueToLimit >= totalCount) {
                setWarningMessage("Input query does not contain more rows than requested. Node returns input query.");
                return data.getQuery();
            }
        } else {
            valueToLimit = m_config.getAbsoluteCount().getIntValue();
        }

        exec.setProgress(STATUS_CREATING_QUERY, "Creating query.");
        exec.checkCanceled();

        return createSamplingStatement(data.getQuery(), useRandomSampling, valueToLimit, dialect, dialectParameters);
    }

    private SQLQuery createSamplingStatement(final SQLQuery query, final boolean useRandomSampling, final long count,
        final DBSQLDialect dialect, final DBSQLDialectParameters dialectParameters) {
        return useRandomSampling ? dialect.dataManipulation().randomRows(query, count, dialectParameters)
            : dialect.dataManipulation().limitRows(query, count, dialectParameters);
    }

    private SQLQuery createStratifiedQuery(final ExecutionMonitor exec, final DBSession session,
        final DBDataObject data, final boolean useRandomSampling, final boolean absolute)
        throws SQLException, InvalidSettingsException, CanceledExecutionException, IOException {

        exec.setProgress(STATUS_CALCULATION_NUMBER_OF_ROWS,
            "Stratified sampling: calculating number of rows per class.");

        final DBSQLDialect dialect = session.getAgent().getDialect();
        final DBSQLDialectParameters dialectParameters = session.getAgent().getDialectParameters();

        final SQLQuery classNamesAndCountQuery = dialect.dataManipulation().createStratifiedCountQuery(data.getQuery(),
            m_config.getClassColumnName().getStringValue(), dialectParameters);

        final SortedMap<Object, Long> classNamesAndCount = new TreeMap<>(getComparator());

        final ReaderFunction<Integer> classCounterFunction = rowOutput -> {
            int totalCount = 0;
            while (rowOutput.hasNext()) {
                DataRow row = rowOutput.next();
                final Object classVal = (row.getCell(0) instanceof MissingCell) ? null : row.getCell(0).toString();
                final long countVal = Long.parseLong(row.getCell(1).toString());
                classNamesAndCount.put(classVal, countVal);
                totalCount += countVal;
            }
            return totalCount;
        };

        final int totalCount = getTotalCount(exec, session, classNamesAndCountQuery, classCounterFunction);

        exec.setProgress(STATUS_CALCULATING_LIMITS, "Stratified sampling: calculating limits.");

        final double fraction;
        final long absoluteCount;
        if (absolute) {
            fraction = m_config.getAbsoluteCount().getIntValue() / (double)totalCount;
            absoluteCount = m_config.getAbsoluteCount().getIntValue();
        } else {
            fraction = m_config.getRelativeFraction().getDoubleValue() / MAX_RELATIVE_FRACTION;
            absoluteCount = (long)(fraction * totalCount);
        }

        if (absoluteCount >= totalCount) {
            setWarningMessage("Input query does not contain more rows than requested. Node returns input query.");
            return data.getQuery();
        }

        final Map<Object, Long> classNamesAndLimits =
            calculatingLimitsForStratifiedQuery(exec, absoluteCount, fraction, classNamesAndCount);

        exec.setProgress(STATUS_CREATING_QUERY, "Stratified sampling: creating query.");

        return dialect.dataManipulation().createStratifiedQuery(data.getQuery(),
            m_config.getClassColumnName().getStringValue(), useRandomSampling, classNamesAndLimits, dialectParameters);
    }

    private int getTotalCount(final ExecutionMonitor exec, final DBSession session,
        final SQLQuery classNamesAndCountQuery, final ReaderFunction<Integer> classCounterFunction)
        throws CanceledExecutionException, SQLException, IOException {

        return session.getAgent().getDBReader().readTable(classCounterFunction, exec, classNamesAndCountQuery,
            new BinaryObjectCellFactory(),
            DefaultDBTypeConverterRegistry.getInstance().getDB2KnimeDefaultConverter(JDBCType.VARCHAR),
            DefaultDBTypeConverterRegistry.getInstance().getDB2KnimeDefaultConverter(JDBCType.INTEGER));
    }

    //TODO decide if null should be the first or the last value (different order different outcome)
    private Comparator<Object> getComparator() {
        return (o1, o2) -> {
            if (o1 == null) {
                return -1;
            } else if (o2 == null) {
                return 1;
            } else {
                return o1.toString().compareTo(o2.toString());
            }
        };
    }

    private Map<Object, Long> calculatingLimitsForStratifiedQuery(final ExecutionMonitor exec, final long absoluteCount,
        final double fraction, final Map<Object, Long> classNamesAndCount) throws CanceledExecutionException {

        final List<Object> classNames = new ArrayList<>(classNamesAndCount.keySet());

        long sum = 0;
        final Map<Object, Long> classNamesAndLimits = new LinkedHashMap<>(classNamesAndCount);
        for (Object className : classNames) {
            exec.checkCanceled();
            final long classCount = classNamesAndCount.get(className);
            final long valueToLimit = Math.min(Math.round(fraction * classCount), absoluteCount - sum);
            sum += valueToLimit;
            classNamesAndLimits.put(className, valueToLimit);
        }

        if (sum < absoluteCount) {
            long addLimit = absoluteCount - sum;
            for (Object className : classNames) {
                exec.checkCanceled();
                long classLimit = classNamesAndLimits.get(className);
                long classCount = classNamesAndCount.get(className);
                long diff = Math.min(addLimit, classCount - classLimit);
                if (diff <= 0) {
                    continue;
                }
                long newLimit = classLimit + diff;
                classNamesAndLimits.put(className, newLimit);
                addLimit -= diff;
                if (addLimit <= 0) {
                    break;
                }
            }
        }
        return classNamesAndLimits;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_config.saveSettingsTo(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadValidatedSettingsFrom(settings);
    }

}
