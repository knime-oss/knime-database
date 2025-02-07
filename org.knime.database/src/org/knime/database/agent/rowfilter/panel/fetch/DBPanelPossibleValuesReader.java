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

package org.knime.database.agent.rowfilter.panel.fetch;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import org.knime.base.data.filter.row.dialog.model.ColumnSpec;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.FileStoreFactoryCreator;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.agent.rowfilter.DBRowFilter;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Read possible values from a database.
 *
 * @author Viktor Buria
 */
public final class DBPanelPossibleValuesReader {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBPanelPossibleValuesReader.class);

    private final Map<ColumnSpec, List<String>> m_fetchedValues = new ConcurrentHashMap<>();

    private final DBSession m_session;

    private final SQLQuery m_query;

    private final int m_maxSize;

    private DataTypeMappingConfiguration<SQLType> m_externalToKnime;

    /**
     * Constructs a {@link DBPanelPossibleValuesReader}.
     *
     * @param session the {@linkplain DBSession database session}
     * @param query the {@link SQLQuery} to construct a column fetching request to database.
     * @param externalToKnime the configuration that contains the data type mapping rules
     * @param maxSize the maximum amount of values to read; ignored when less then 1.
     */
    public DBPanelPossibleValuesReader(final DBSession session, final SQLQuery query,
        final DataTypeMappingConfiguration<SQLType> externalToKnime, final int maxSize) {
        m_session = session;
        m_query = query;
        m_externalToKnime = externalToKnime;
        m_maxSize = maxSize;
    }

    /**
     * Gets the fetched values by data column.
     *
     * @param column the {@link ColumnSpec} as a key
     * @return the {@link List} of cached values
     */
    public List<String> getFetchedValues(final ColumnSpec column) {
        return m_fetchedValues.getOrDefault(column, Collections.emptyList());
    }

    /**
     * Gets "fresh" possible values from a database.
     *
     * @param exec the {@link ExecutionMonitor} for cancellation of database request if requested.
     * @param column the {@link ColumnSpec} as a key
     * @return the {@link PossibleValues} container object
     */
    public PossibleValues fetchPossibleValues(final ExecutionMonitor exec, final ColumnSpec column) {
        final PossibleValues values = fetchValues(exec, Objects.requireNonNull(column));
        values.getValues().ifPresent(v -> m_fetchedValues.put(column, v));
        return values;
    }

    private PossibleValues fetchValues(final ExecutionMonitor exec, final ColumnSpec column) {
        final ReaderFunction<PossibleValues> readerFunction = rowOutput -> {

            final List<String> values = new ArrayList<>();
            while (rowOutput.hasNext()) {
                if (m_maxSize > 0 && values.size() >= m_maxSize) {
                    LOGGER.warn("Too many values for the \"" + column.getName() + "\" column.");
                    return PossibleValues.withError("Too many values");
                } else {
                    final DataRow row = rowOutput.next();
                    final DataCell dataCell = row.getCell(0);
                    values.add(dataCell.toString());
                }
            }
            return PossibleValues.withValues(values);
        };

        final DBRowFilter rowFilter = m_session.getAgent(DBRowFilter.class);

        final DBReader dbReader = m_session.getAgent(DBReader.class);

        final SQLQuery possibleValuesQuery = rowFilter.createPossibleValuesQuery(m_query, column);

        PossibleValues result;
        try {
            final FileStoreFactoryCreator fsf = FileStoreFactoryCreator.createNotInWorkflowCreator();
            result = dbReader.read(exec, fsf, readerFunction, possibleValuesQuery, m_externalToKnime);
        } catch (CanceledExecutionException e) {
            LOGGER.warn("Fetching the \"" + column.getName() + "\" column values has been canceled.", e);
            result = PossibleValues.canceled();
        } catch (SQLException | InvalidSettingsException | IOException e) {
            LOGGER.warn("Cannot fetch the \"" + column.getName() + "\" column values from a database.", e);
            result = PossibleValues.withError(e.getMessage());
        }
        return result;
    }
}
