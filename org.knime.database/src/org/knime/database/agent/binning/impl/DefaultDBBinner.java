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

package org.knime.database.agent.binning.impl;

import static java.util.Objects.requireNonNull;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLType;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.dmg.pmml.DerivedFieldDocument.DerivedField;
import org.dmg.pmml.DiscretizeBinDocument.DiscretizeBin;
import org.dmg.pmml.IntervalDocument.Interval;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DoubleValue;
import org.knime.core.data.MissingCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.pmml.PMMLPortObject;
import org.knime.core.util.Pair;
import org.knime.database.SQLQuery;
import org.knime.database.agent.binning.DBBinner;
import org.knime.database.agent.binning.DBBinnerMaps;
import org.knime.database.agent.binning.DBBinnerParameters;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.FileStoreFactoryCreator;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Default implementation of {@link DBBinner} interface. The "CASE" keyword is not supported, so only one binned columns
 * could be selected.
 *
 * @author Mor Kalla
 */
public class DefaultDBBinner implements DBBinner {

    // DecimalFormat.DOUBLE_FRACTION_DIGITS = 340
    private static final int DOUBLE_FRACTION_DIGIT = 340;

    private static final DecimalFormat FULL_PRECISION =
        new DecimalFormat("#.#", DecimalFormatSymbols.getInstance(Locale.ENGLISH));

    static {
        FULL_PRECISION.setMaximumFractionDigits(DOUBLE_FRACTION_DIGIT);
    }

    private static final int BOUNDARY_OPEN_CLOSED = 1;

    private static final int BOUNDARY_OPEN_OPEN = 2;

    private static final int BOUNDARY_CLOSED_OPEN = 3;

    private static final int BOUNDARY_CLOSED_CLOSED = 4;

    private final DBSessionReference m_sessionReference;

    private final boolean m_useASOnCase;

    /**
     * Constructs a {@link DefaultDBBinner} object.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public DefaultDBBinner(final DBSessionReference sessionReference) {
        this(sessionReference, false);
    }

    /**
     * Constructs a {@link DefaultDBBinner} object.
     *
     * @param sessionReference the reference to the agent's session.
     * @param useASOnCase use {@code AS} keyword to alias the {@code CASE} statements.
     */
    public DefaultDBBinner(final DBSessionReference sessionReference, final boolean useASOnCase) {
        m_sessionReference = requireNonNull(sessionReference, "sessionReference");
        m_useASOnCase = useASOnCase;
    }

    /**
     * Gets the {@link DBSession} object.
     *
     * @return the session
     */
    protected DBSession getSession() {
        return m_sessionReference.get();
    }

    /**
     * Gets the {@link DBSQLDialect} object.
     *
     * @return the dialect
     */
    protected DBSQLDialect getDialect() {
        return getSession().getDialect();
    }

    @Override
    public SQLQuery createBinnerQuery(final DBBinnerParameters parameters) throws InvalidSettingsException {
        return getSession().getAttributeValues().get(SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_EXPRESSION_CASE)
            ? createBinnerQueryWithCaseSupport(parameters) : createBinnerQueryWithoutCaseSupport(parameters);
    }

    /**
     * Returns a String representation for a given double value. Might be overwritten by subclasses.
     *
     * @param value the double value
     * @return the String representation for the double value
     */
    protected String getDoubleString(final double value) {
        return FULL_PRECISION.format(value);
    }

    private void appendNullValueHandling(final StringBuilder resultQuery, final StringBuilder selectQuery,
        final SQLQuery query, final String delimitedSelectedColumn, final String delimitedAppendColumn) {
        resultQuery.append(selectQuery);
        resultQuery.append("NULL ").append(delimitedAppendColumn).append(" FROM (").append(query)
            .append(getDialect().asTable("\n)", "T") + " WHERE ").append(delimitedSelectedColumn).append(" IS NULL ");
    }

    /**
     * Gets if the boundaries from negative infinity to positive infinity.
     *
     * @param boundaries the list of boundaries
     * @return {@code true} if values go from negative infinity to positive infinity
     */
    protected boolean isFromNegativeInfinityToInfinity(final List<Pair<Double, Double>> boundaries) {
        return boundaries.get(0).getFirst() == Double.NEGATIVE_INFINITY
            && boundaries.get(0).getSecond() == Double.POSITIVE_INFINITY;
    }

    /**
     * Gets if the given boundary goes to positive infinity.
     *
     * @param boundary the given boundary
     * @return {@code true} if the given boundary goes to positive infinity
     */
    protected boolean isToPositiveInfinity(final Pair<Double, Double> boundary) {
        return boundary.getSecond() == Double.POSITIVE_INFINITY;
    }

    /**
     * Gets if the given boundary comes from negative infinity.
     *
     * @param boundary the given boundary
     * @return {@code true} if the given boundary comes from negative infinity
     */
    protected boolean isFromNegativeInfinity(final Pair<Double, Double> boundary) {
        return boundary.getFirst() == Double.NEGATIVE_INFINITY;
    }

    /**
     * This method translates a {@link PMMLPortObject} into a {@link DBBinnerMaps} object which holds several Maps
     * needed to create a binner statement.
     *
     * @param pmmlPortObject a {@link PMMLPortObject} containing all necessary information about binning operation
     * @param dataTableSpec incoming {@link DataTableSpec}
     * @return a {@link DBBinnerMaps} object containing required parameters
     */
    protected DBBinnerMaps createBinnerMaps(final PMMLPortObject pmmlPortObject, final DataTableSpec dataTableSpec) {

        final Map<String, List<Pair<Double, Double>>> boundariesMap = new LinkedHashMap<>();
        final Map<String, List<Pair<Boolean, Boolean>>> boundariesOpenMap = new LinkedHashMap<>();
        final Map<String, List<String>> namingMap = new LinkedHashMap<>();
        final Map<String, String> appendMap = new LinkedHashMap<>();

        final DerivedField[] derivedFields = pmmlPortObject.getDerivedFields();
        for (int i = 0; i < derivedFields.length; i++) { // each column has its own derived fields

            final List<Pair<Double, Double>> boundaries = new ArrayList<>();
            final List<String> names = new ArrayList<>();
            final List<Pair<Boolean, Boolean>> boundariesOpen = new ArrayList<>();
            final List<DiscretizeBin> discretizeBinList = derivedFields[i].getDiscretize().getDiscretizeBinList();

            for (DiscretizeBin discBin : discretizeBinList) {
                boundaries.add(getBoundaries(discBin.getInterval()));
                names.add(discBin.getBinValue());
                final int closure = discBin.getInterval().xgetClosure().enumValue().intValue();
                boundariesOpen.add(getBoundariesOpenValues(closure));
            }

            final String replacedColumnName =
                DataTableSpec.getUniqueColumnName(dataTableSpec, derivedFields[i].getName());
            final String originalColumnName = derivedFields[i].getDiscretize().getField();

            boundariesMap.put(originalColumnName, boundaries);
            namingMap.put(originalColumnName, names);
            boundariesOpenMap.put(originalColumnName, boundariesOpen);
            appendMap.put(originalColumnName,
                isInvalidReplaceColumn(replacedColumnName, originalColumnName) ? null : replacedColumnName);

        }
        return new DBBinnerMaps(boundariesMap, boundariesOpenMap, namingMap, appendMap);
    }

    private static boolean isInvalidReplaceColumn(final String replacedColumnName, final String originalColumnName) {
        return replacedColumnName.toUpperCase()
            .matches("(.*)" + Pattern.quote(originalColumnName.toUpperCase()) + "\\*" + "(.*)");
    }

    private static Pair<Double, Double> getBoundaries(final Interval interval) {
        final double left = interval.isSetLeftMargin() ? interval.getLeftMargin() : Double.NEGATIVE_INFINITY;
        final double right = interval.isSetRightMargin() ? interval.getRightMargin() : Double.POSITIVE_INFINITY;
        return new Pair<>(left, right);
    }

    private static Pair<Boolean, Boolean> getBoundariesOpenValues(final int closure) {
        if (closure == BOUNDARY_OPEN_CLOSED) {
            return new Pair<>(true, false);
        } else if (closure == BOUNDARY_OPEN_OPEN) {
            return new Pair<>(true, true);
        } else if (closure == BOUNDARY_CLOSED_OPEN) {
            return new Pair<>(false, true);
        } else if (closure == BOUNDARY_CLOSED_CLOSED) {
            return new Pair<>(false, false);
        } else {
            return new Pair<>(true, false);
        }
    }

    @Override
    public Map<String, Pair<Double, Double>> createBinnerMaxMinMap(final ExecutionMonitor exec, final SQLQuery query,
        final String[] includeCols, final DataTypeMappingConfiguration<SQLType> externalToKnimeMapping)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException {
        final DBSession session = getSession();
        final DBSQLDialect dialect = session.getDialect();
        final StringBuilder minMaxQuery = new StringBuilder("SELECT");
        for (int i = 0; i < includeCols.length; i++) {
            minMaxQuery.append(
                " MAX(" + dialect.delimit(includeCols[i]) + ") " + dialect.delimit("max_" + includeCols[i]) + ",");
            minMaxQuery
                .append(" MIN(" + dialect.delimit(includeCols[i]) + ") " + dialect.delimit("min_" + includeCols[i]));
            if (i < includeCols.length - 1) {
                minMaxQuery.append(",");
            }
        }
        minMaxQuery.append(getDialect().asTable(" FROM (" + query.getQuery() + "\n)", "T"));

        final ReaderFunction<Map<String, Pair<Double, Double>>> readerFunction = rowOutput -> {

            double max = 0;
            double min = 0;
            final HashMap<String, Pair<Double, Double>> maxMinMap = new LinkedHashMap<>();

            while (rowOutput.hasNext()) {
                final DataRow row = rowOutput.next();

                for (int i = 0; i < includeCols.length; i++) {

                    int maxIndex = rowOutput.getKNIMETableSpec().findColumnIndex("max_" + includeCols[i]);
                    if (maxIndex < 0) {
                        //undelimited column names might be all upper case
                        maxIndex = rowOutput.getKNIMETableSpec().findColumnIndex("MAX_" + includeCols[i]);
                    }
                    final DataCell maxCell = row.getCell(maxIndex);
                    //int, long and double cell implements DoubleValue
                    max = maxCell instanceof MissingCell ? 0 : ((DoubleValue)maxCell).getDoubleValue();

                    int minIndex = rowOutput.getKNIMETableSpec().findColumnIndex("min_" + includeCols[i]);
                    if (minIndex < 0) {
                        //undelimited column names might be all upper case
                        minIndex = rowOutput.getKNIMETableSpec().findColumnIndex("MIN_" + includeCols[i]);
                    }
                    final DataCell minCell = row.getCell(minIndex);
                    //int, long and double cell implements DoubleValue
                    min = minCell instanceof MissingCell ? 0 : ((DoubleValue)minCell).getDoubleValue();

                    maxMinMap.put(includeCols[i], new Pair<Double, Double>(min, max));
                }
            }

            return maxMinMap;
        };
        final FileStoreFactoryCreator fsf = FileStoreFactoryCreator.createNotInWorkflowCreator();
        return session.getAgent(DBReader.class).read(exec, fsf, readerFunction, new SQLQuery(minMaxQuery.toString()),
            externalToKnimeMapping);
    }

    /**
     * Creates the binned statement that may include {@code CASE} statements.
     *
     * @param parameters {@link DBBinnerParameters} object
     * @return the {@link SQLQuery} object.
     * @throws InvalidSettingsException if settings are invalid
     */
    protected SQLQuery createBinnerQueryWithCaseSupport(final DBBinnerParameters parameters)
        throws InvalidSettingsException {

        final SQLQuery query = parameters.getQuery();
        final String[] binnedCols = parameters.getBinnedCols();
        final String[] additionalCols = parameters.getAdditionalCols();

        if (binnedCols.length == 0) {
            return query;
        }

        final DBBinnerMaps binnerMaps = createBinnerMaps(parameters.getPmmlPortObject(), parameters.getDataTableSpec());
        final Map<String, List<Pair<Double, Double>>> boundariesMap = binnerMaps.getBoundariesMap();
        final Map<String, List<Pair<Boolean, Boolean>>> boundariesOpenMap = binnerMaps.getBoundariesOpenMap();
        final Map<String, List<String>> namingMap = binnerMaps.getNamingMap();
        final Map<String, String> appendMap = binnerMaps.getAppendMap();

        final DBSQLDialect dialect = getDialect();
        final boolean hasAdditionalColumns = additionalCols.length > 0;

        final String delimitedColumns = hasAdditionalColumns
            ? Arrays.stream(additionalCols).map(dialect::delimit).collect(Collectors.joining(", ")) : "";

        final StringBuilder selectQuery = new StringBuilder(
            dialect.dataManipulation().selectColumns(delimitedColumns).getPart() + (hasAdditionalColumns ? ", " : ""));

        final StringBuilder caseQuery = new StringBuilder();
        int counter = 0;

        for (Entry<String, List<Pair<Double, Double>>> entrySet : boundariesMap.entrySet()) {
            final String selectedColumn = entrySet.getKey();
            final List<Pair<Double, Double>> boundaries = entrySet.getValue();
            final List<Pair<Boolean, Boolean>> boundariesOpen = boundariesOpenMap.get(selectedColumn);
            final List<String> naming = namingMap.get(selectedColumn);
            final String appendColumn = appendMap.get(selectedColumn);

            final boolean append = appendColumn != null;

            final String delimitedSelectedColumn = dialect.delimit(selectedColumn);

            if (append) {
                selectQuery.append(delimitedSelectedColumn + ", ");
            }

            caseQuery.append(" (CASE");

            appendCases(caseQuery, boundaries, boundariesOpen, naming, delimitedSelectedColumn);

            caseQuery.append("\n");
            caseQuery.append(m_useASOnCase ? " END) AS " : " END) ");
            caseQuery.append(append ? dialect.delimit(appendColumn) : delimitedSelectedColumn);

            counter++;
            if (counter < boundariesMap.size()) {
                caseQuery.append(", ");
            }

        }

        selectQuery.append(caseQuery);
        selectQuery.append(getDialect().asTable(" FROM (" + query + "\n)", "T"));
        return new SQLQuery(selectQuery.toString());
    }

    /**
     * Creates the binned statement that does not include any {@code CASE} statements.
     *
     * @param parameters {@link DBBinnerParameters} object
     * @return the {@link SQLQuery} object.
     * @throws InvalidSettingsException if settings are invalid
     */
    protected SQLQuery createBinnerQueryWithoutCaseSupport(final DBBinnerParameters parameters)
        throws InvalidSettingsException {

        final SQLQuery query = parameters.getQuery();
        final String[] binnedCols = parameters.getBinnedCols();
        final String[] additionalCols = parameters.getAdditionalCols();

        if (binnedCols.length == 0) {
            return query;
        }

        final DBBinnerMaps binnerMaps = createBinnerMaps(parameters.getPmmlPortObject(), parameters.getDataTableSpec());
        final Map<String, List<Pair<Double, Double>>> boundariesMap = binnerMaps.getBoundariesMap();
        final Map<String, List<Pair<Boolean, Boolean>>> boundariesOpenMap = binnerMaps.getBoundariesOpenMap();
        final Map<String, List<String>> namingMap = binnerMaps.getNamingMap();
        final Map<String, String> appendMap = binnerMaps.getAppendMap();

        if (boundariesMap.size() > 1) {
            throw new InvalidSettingsException("Database does not support \"CASE\". Please choose only one column.");
        }

        final DBSQLDialect dialect = getDialect();
        final StringBuilder resultQuery = new StringBuilder();

        for (Entry<String, List<Pair<Double, Double>>> entry : boundariesMap.entrySet()) {
            final String selectedColumn = entry.getKey();
            final List<Pair<Double, Double>> boundaries = entry.getValue();
            final List<Pair<Boolean, Boolean>> boundariesOpen = boundariesOpenMap.get(selectedColumn);
            final List<String> naming = namingMap.get(selectedColumn);

            final boolean hasAdditionalColumns = additionalCols.length > 0;

            final String delimitedColumns = hasAdditionalColumns
                ? Arrays.stream(additionalCols).map(dialect::delimit).collect(Collectors.joining(", ")) : "";

            final StringBuilder selectQuery =
                new StringBuilder(dialect.dataManipulation().selectColumns(delimitedColumns).getPart()
                    + (hasAdditionalColumns ? ", " : ""));

            String append = appendMap.get(selectedColumn);
            if (append != null) {
                selectQuery.append(Arrays.stream(binnedCols).map(dialect::delimit).collect(Collectors.joining(", ")));
                selectQuery.append(", ");
            } else {
                append = selectedColumn;
            }

            final String delimitedSelectedColumn = dialect.delimit(selectedColumn);
            final String delimitedAppendColumn = dialect.delimit(append);

            if (isFromNegativeInfinityToInfinity(boundaries)) {
                selectQuery.append("'" + naming.get(0) + "' " + dialect.delimit(append)
                    + dialect.asTable(" FROM (" + query + "\n)", "T") + " WHERE " + delimitedSelectedColumn + "= "
                    + delimitedSelectedColumn);
                return new SQLQuery(selectQuery.toString());
            }

            for (int i = 0; i < boundaries.size(); i++) {
                final String leftBorder = boundariesOpen.get(i).getFirst() ? " > " : " >= ";
                final String rightBorder = boundariesOpen.get(i).getSecond() ? " < " : " <= ";
                final StringBuilder wherePart = new StringBuilder();

                wherePart.append("'" + naming.get(i) + "' " + delimitedAppendColumn
                    + dialect.asTable(" FROM (" + query + ")", "T") + " WHERE ");

                if (isFromNegativeInfinity(boundaries.get(i))) {
                    wherePart
                        .append(delimitedSelectedColumn + rightBorder + getDoubleString(boundaries.get(i).getSecond()));
                } else if (isToPositiveInfinity(boundaries.get(i))) {
                    wherePart
                        .append(delimitedSelectedColumn + leftBorder + getDoubleString(boundaries.get(i).getFirst()));
                } else {
                    wherePart.append(
                        delimitedSelectedColumn + leftBorder + getDoubleString(boundaries.get(i).getFirst()) + " AND "
                            + delimitedSelectedColumn + rightBorder + getDoubleString(boundaries.get(i).getSecond()));
                }

                wherePart.append("\n UNION ALL \n");
                resultQuery.append(selectQuery);
                resultQuery.append(wherePart);
            }

            appendNullValueHandling(resultQuery, selectQuery, query, delimitedSelectedColumn, delimitedAppendColumn);
        }
        return new SQLQuery(resultQuery.toString());
    }

    private void appendCases(final StringBuilder caseQuery, final List<Pair<Double, Double>> boundaries,
        final List<Pair<Boolean, Boolean>> boundariesOpen, final List<String> naming,
        final String delimitedSelectedColumn) {
        for (int i = 0; i < boundaries.size(); i++) {
            caseQuery.append("\n");
            final String leftBorder = (boundariesOpen.get(i).getFirst()) ? " > " : " >= ";
            final String rightBorder = (boundariesOpen.get(i).getSecond()) ? " < " : " <= ";

            if (isFromNegativeInfinityToInfinity(boundaries)) {
                caseQuery.append(" WHEN " + delimitedSelectedColumn + " = " + delimitedSelectedColumn + " THEN '"
                    + naming.get(0) + "'");
            } else if (isFromNegativeInfinity(boundaries.get(i))) {
                caseQuery.append(" WHEN " + delimitedSelectedColumn + rightBorder
                    + getDoubleString(boundaries.get(i).getSecond()) + " THEN '" + naming.get(i) + "'");
            } else if (isToPositiveInfinity(boundaries.get(i))) {
                caseQuery.append(" WHEN " + delimitedSelectedColumn + leftBorder
                    + getDoubleString(boundaries.get(i).getFirst()) + " THEN '" + naming.get(i) + "'");
            } else {
                caseQuery.append(" WHEN " + delimitedSelectedColumn + leftBorder
                    + getDoubleString(boundaries.get(i).getFirst()) + " AND " + delimitedSelectedColumn + rightBorder
                    + getDoubleString(boundaries.get(i).getSecond()) + " THEN '" + naming.get(i) + "'");
            }
        }
    }

}
