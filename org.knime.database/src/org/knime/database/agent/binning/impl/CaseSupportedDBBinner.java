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

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.util.Pair;
import org.knime.database.SQLQuery;
import org.knime.database.agent.binning.DBBinner;
import org.knime.database.agent.binning.DBBinnerMaps;
import org.knime.database.agent.binning.DBBinnerParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.session.DBSession;

/**
 * Implementation of {@link DBBinner} for databases which support 'CASE'.
 *
 * @author Mor Kalla
 * @author Gal Rubinstein
 */
public class CaseSupportedDBBinner extends DefaultDBBinner {


    private final boolean m_useASOnCase;

    /**
     * Constructs a {@link CaseSupportedDBBinner} object.
     *
     * @param session the {@link DBSession} object.
     */
    public CaseSupportedDBBinner(final DBSession session) {
        super(session);
        m_useASOnCase = false;
    }

    /**
     * Constructs a {@link CaseSupportedDBBinner} object.
     *
     * @param session the {@link DBSession} object.
     * @param useASOnCase us <code>AS</code> keyword to alias the <code>CASE</code> statements.
     */
    public CaseSupportedDBBinner(final DBSession session, final boolean useASOnCase) {
        super(session);
        m_useASOnCase = useASOnCase;
    }

    @Override
    public SQLQuery createBinnerQuery(final DBBinnerParameters parameters) throws InvalidSettingsException {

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
