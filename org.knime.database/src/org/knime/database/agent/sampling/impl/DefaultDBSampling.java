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
 * ------------------------------------------------------------------------
 */

package org.knime.database.agent.sampling.impl;

import static java.util.Objects.requireNonNull;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.SortedMap;
import java.util.TreeMap;

import org.knime.core.data.DataRow;
import org.knime.core.data.DoubleValue;
import org.knime.core.data.MissingCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.SQLQuery;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.FileStoreFactoryCreator;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.DBSamplingParameters;
import org.knime.database.agent.sampling.DBSamplingResult;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Default implementation of {@link DBSampling}.
 *
 * @author Mor Kalla
 */
public class DefaultDBSampling implements DBSampling {

    /**
     * Attribute that indicates the capability of database random function.
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_RANDOM;

    /**
     * Attribute that indicates the capability of database random function with seed option.
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_RANDOM_SEED;

    /**
     * The {@link AttributeCollection} of this {@link DBSampling}.
     *
     * @see DBAgentFactory#getAttributes(Class)
     */
    public static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder();
        ATTRIBUTE_CAPABILITY_RANDOM = builder.add(Accessibility.READ_ONLY, "knime.db.dialect.sql.capability.random",
            false, "Supports random", "Whether RANDOM sampling are allowed in generated statements.");
        ATTRIBUTE_CAPABILITY_RANDOM_SEED = builder.add(Accessibility.READ_ONLY,
            "knime.db.dialect.sql.capability.random_seed", false, "Supports random seeding",
            "Whether seeding during RANDOM sampling are allowed in generated statements.");
        ATTRIBUTES = builder.build();

    }

    private static final double MAX_RELATIVE_FRACTION = 100.0;

    private static final double STATUS_CALCULATION_NUMBER_OF_ROWS = 0.2;

    private static final double STATUS_CALCULATING_LIMITS = 0.7;

    private static final double STATUS_CREATING_QUERY = 0.9;

    private final DBSessionReference m_sessionReference;

    /**
     * Constructs a DefaultDBSampling object.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public DefaultDBSampling(final DBSessionReference sessionReference) {
        m_sessionReference = requireNonNull(sessionReference, "sessionReference");
    }

    /**
     * Gets the dialect.
     *
     * @return the {@link DBSQLDialect} object
     */
    public DBSQLDialect getDialect() {
        return getSession().getDialect();
    }

    /**
     * Gets the session.
     *
     * @return {@link DBSession} object
     */
    public DBSession getSession() {
        return m_sessionReference.get();
    }

    /**
     * Gets a temporary table name from the {@link DBSQLDialect}.
     *
     * @return the temporary table name
     */
    protected String getTempTableName() {
        return getDialect().getTempTableName();
    }

    @Override
    public DBSamplingResult createSamplingQuery(final ExecutionMonitor exec, final DBSamplingParameters parameters,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException {
        return parameters.isStratified() ? createStratifiedQuery(exec, parameters, externalToKnime)
            : createNormalQuery(exec, parameters, externalToKnime);
    }

    /**
     * Creates a query without the stratified option.
     *
     * @param exec the execution monitor object
     * @param parameters the {@link DBSamplingParameters} object
     * @param externalToKnime the configuration that contains the data type mapping rules
     * @return the {@link SQLQuery} with the new sampling query
     * @throws CanceledExecutionException if the user cancels the execution
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException if a database throws exception
     * @throws IOException if there is a problem while reading from database
     */
    protected DBSamplingResult createNormalQuery(final ExecutionMonitor exec, final DBSamplingParameters parameters,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException {

        final long valueToLimit;

        if (!parameters.isAbsolute()) {
            exec.setProgress(STATUS_CALCULATION_NUMBER_OF_ROWS, "Calculating number of rows.");

            final int totalCount = getTotalCountFromDatabase(exec, parameters, externalToKnime);
            valueToLimit = Math.round(parameters.getRelativeFraction() / MAX_RELATIVE_FRACTION * totalCount);

            exec.setProgress(STATUS_CALCULATING_LIMITS, "Calculating limits.");
            exec.checkCanceled();

            if (valueToLimit >= totalCount) {
                return new DBSamplingResult(parameters.getQuery(),
                    "Input query does not contain more rows than requested. Node returns input query.");
            }

        } else {
            valueToLimit = parameters.getAbsoluteCount();
        }

        if (valueToLimit < 1) {
            return new DBSamplingResult(parameters.getQuery(), "Sampling size is zero. Node returns input query.");
        }

        exec.setProgress(STATUS_CREATING_QUERY, "Creating query.");
        exec.checkCanceled();

        final SQLQuery originalQuery = parameters.getQuery();
        final SQLQuery newQuery;

        if (parameters.isRandom()) {
            newQuery =
                parameters.isSeed() ? getRandomQueryWithSeed(originalQuery, valueToLimit, parameters.getSeedNumber())
                    : getRandomQuery(originalQuery, valueToLimit);
        } else {
            newQuery = getDialect().dataManipulation().createLimitQuery(originalQuery, valueToLimit);
        }

        return new DBSamplingResult(newQuery);
    }

    private int getTotalCountFromDatabase(final ExecutionMonitor exec, final DBSamplingParameters parameters,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException {
        final DBSession session = getSession();
        final DBSQLDialect dialect = session.getDialect();
        final SQLQuery countQuery = new SQLQuery(dialect.asTable(
            dialect.dataManipulation().selectCount().getPart() + " FROM (" + parameters.getQuery() + "\n)",
            dialect.getTempTableName()));

        final ReaderFunction<Integer> counterFunction =
            rowOutput -> rowOutput.hasNext() ? (int)((DoubleValue)rowOutput.next().getCell(0)).getDoubleValue() : 0;

        final FileStoreFactoryCreator fsf = FileStoreFactoryCreator.createNotInWorkflowCreator();
        final int totalCount =
            session.getAgent(DBReader.class).read(exec, fsf, counterFunction, countQuery, externalToKnime);
        return totalCount;
    }

    /**
     * Gets a random query.
     *
     * @param query the input query to limit and randomize
     * @param count the count to limit
     * @return the {@link SQLQuery} object with limited count and random ordering
     */
    protected SQLQuery getRandomQuery(final SQLQuery query, final long count) {
        throw new UnsupportedOperationException("Random sampling is not supported by this database");
    }

    /**
     * Gets a random query with seeding.
     *
     * @param query the input query to limit and randomize
     * @param count the count to limit
     * @param seed the seed value
     * @return the {@link SQLQuery} object with limited count and random ordering with seeding
     */
    protected SQLQuery getRandomQueryWithSeed(final SQLQuery query, final long count, final long seed) {
        throw new UnsupportedOperationException("Random seeding is not supported by this database");
    }

    /**
     * Creates a stratified query.
     *
     * @param exec the execution monitor object
     * @param parameters the {@link DBSamplingParameters} object
     * @param externalToKnime the configuration that contains the data type mapping rules
     * @return the {@link SQLQuery} with the new sampling query
     * @throws CanceledExecutionException if the user cancels the execution
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws IOException if there is a problem while reading from database
     * @throws SQLException if a database throws exception
     */
    protected DBSamplingResult createStratifiedQuery(final ExecutionMonitor exec, final DBSamplingParameters parameters,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, IOException, SQLException {

        exec.setProgress(STATUS_CALCULATION_NUMBER_OF_ROWS,
            "Stratified sampling: calculating number of rows per class.");

        final DBSQLDialect dialect = getDialect();
        final String delimitedClassName = dialect.delimit(parameters.getClassColumnName());
        final String tableName = dialect.getTempTableName();

        final SortedMap<Object, Long> classNamesAndCount = new TreeMap<>(getComparator());

        final ReaderFunction<Integer> classCounterFunction = rowOutput -> {
            int totalCount = 0;
            while (rowOutput.hasNext()) {
                final DataRow row = rowOutput.next();
                final Object classVal = (row.getCell(0) instanceof MissingCell) ? null : row.getCell(0).toString();
                final long countVal = (long)((DoubleValue)row.getCell(1)).getDoubleValue();
                classNamesAndCount.put(classVal, countVal);
                totalCount += countVal;
            }
            return totalCount;
        };

        final int totalCount = getStratifiedTotalCountFromDatabase(exec, parameters.getQuery(), delimitedClassName,
            tableName, classCounterFunction, externalToKnime);

        exec.setProgress(STATUS_CALCULATING_LIMITS, "Stratified sampling: calculating limits.");

        final double fraction;
        final long absoluteCount;
        if (parameters.isAbsolute()) {
            fraction = parameters.getAbsoluteCount() / (double)totalCount;
            absoluteCount = parameters.getAbsoluteCount();
        } else {
            fraction = parameters.getRelativeFraction() / MAX_RELATIVE_FRACTION;
            absoluteCount = (long)(fraction * totalCount);
        }

        if (absoluteCount >= totalCount) {
            return new DBSamplingResult(parameters.getQuery(),
                "Input query does not contain more rows than requested. Node returns input query.");
        }

        final Map<Object, Long> classNamesAndLimits =
            calculatingLimitsForStratifiedQuery(exec, absoluteCount, fraction, classNamesAndCount);

        exec.setProgress(STATUS_CREATING_QUERY, "Stratified sampling: creating query.");

        return createStratifiedQuery(parameters, delimitedClassName, tableName, classNamesAndLimits);
    }

    private DBSamplingResult createStratifiedQuery(final DBSamplingParameters parameters, final String delimitedColumn,
        final String tableName, final Map<Object, Long> classValuesAndLimits) {

        final SQLQuery query = parameters.getQuery();

        if (isAllZeros(classValuesAndLimits)) {
            return new DBSamplingResult(query, "Sampling size is zero. Node returns input query.");
        }

        final DBSQLDialect dialect = getDialect();
        final StringBuilder resultQuery = new StringBuilder(dialect.dataManipulation().selectAll() + "FROM (");
        boolean first = true;

        for (Map.Entry<Object, Long> classes : classValuesAndLimits.entrySet()) {
            final Object className = classes.getKey();
            final long valueToLimit = classes.getValue();

            if (valueToLimit > 0) {

                if (first) {
                    first = false;
                } else {
                    resultQuery.append("\n UNION ALL SELECT * FROM (");
                }

                final String valueEquation = (className == null) ? " is null" : "='" + className + "'";

                final SQLQuery sql = new SQLQuery(
                    dialect.dataManipulation().selectAll() + dialect.asTable("FROM (" + query + "\n)", tableName)
                        + " WHERE " + dialect.delimit(tableName) + "." + delimitedColumn + valueEquation);

                final SQLQuery limitQuery =
                    parameters.isSeed() ? getRandomQueryWithSeed(sql, valueToLimit, parameters.getSeedNumber())
                        : getRandomQuery(sql, valueToLimit);

                resultQuery.append(limitQuery);
                resultQuery.append(") A");
            }
        }
        return new DBSamplingResult(new SQLQuery(resultQuery.toString()));
    }

    private static boolean isAllZeros(final Map<Object, Long> classValuesAndLimits) {
        for (Entry<Object, Long> classes : classValuesAndLimits.entrySet()) {
            if (classes.getValue() > 0) {
                return false;
            }
        }
        return true;
    }

    private int getStratifiedTotalCountFromDatabase(final ExecutionMonitor exec, final SQLQuery query,
        final String delimitedClassName, final String tableName, final ReaderFunction<Integer> classCounterFunction,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException {
        final DBSession session = getSession();
        final DBSQLDialect dialect = session.getDialect();
        final String delimitedTable = dialect.delimit(tableName);
        final StringBuilder builder = new StringBuilder(
            dialect.dataManipulation().selectColumns(delimitedTable + "." + delimitedClassName).getPart());
        builder.append(", " + dialect.dataManipulation().getCountFunction().getPart() + "FROM ");
        builder.append(dialect.asTable("( " + query + "\n )", tableName) + " ");
        builder.append(dialect.dataManipulation().groupBy() + delimitedTable + "." + delimitedClassName);

        final SQLQuery classNamesAndCountQuery = new SQLQuery(builder.toString());

        final FileStoreFactoryCreator fsf = FileStoreFactoryCreator.createNotInWorkflowCreator();
        return session.getAgent(DBReader.class).read(exec, fsf, classCounterFunction, classNamesAndCountQuery,
            externalToKnime);
    }

    private static Comparator<Object> getComparator() {
        return (o1, o2) -> {
            if (o1 == null && o2 == null) {
                return 0;
            } else if (o1 == null) {
                return -1;
            } else if (o2 == null) {
                return 1;
            } else {
                return o1.toString().compareTo(o2.toString());
            }
        };
    }

    private static Map<Object, Long> calculatingLimitsForStratifiedQuery(final ExecutionMonitor exec,
        final long absoluteCount, final double fraction, final Map<Object, Long> classNamesAndCount)
        throws CanceledExecutionException {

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
                final long classLimit = classNamesAndLimits.get(className);
                final long classCount = classNamesAndCount.get(className);
                final long diff = Math.min(addLimit, classCount - classLimit);
                if (diff <= 0) {
                    continue;
                }
                final long newLimit = classLimit + diff;
                classNamesAndLimits.put(className, newLimit);
                addLimit -= diff;
                if (addLimit <= 0) {
                    break;
                }
            }
        }
        return classNamesAndLimits;
    }

}
