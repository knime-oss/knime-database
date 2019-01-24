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

package org.knime.database.node.io;

import java.util.Objects;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.MissingCell;
import org.knime.core.data.append.AppendedColumnRow;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.streamable.RowOutput;
import org.knime.database.agent.writer.dml.DMLStatus;
import org.knime.database.agent.writer.dml.DMLStatusListener;

/**
 * This class describes the behavior of {@link DMLStatusListener} for execution.
 *
 * @author Viktor Buria
 */
public class StreamingDMLStatusListener implements DMLStatusListener {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(StreamingDMLStatusListener.class);

    private final RowOutput m_rowOutput;

    private final boolean m_addStatus;

    /**
     * Constructs the {@link StreamingDMLStatusListener} object.
     *
     * @param rowOutput the instance of {@link RowOutput} to push data rows
     * @param addStatus a boolean flag to define when Status column should be added to output data row.
     */
    public StreamingDMLStatusListener(final RowOutput rowOutput, final boolean addStatus) {
        m_rowOutput = Objects.requireNonNull(rowOutput, "rowOutput");
        m_addStatus = addStatus;
    }

    @Override
    public void accept(final DMLStatus[] executionStatuses) {
        for (DMLStatus status : executionStatuses) {

            final DataRow inputRow = status.getRow();

            DataRow outputRow = inputRow;
            if (m_addStatus) {
                final IntCell statusCell = new IntCell(status.getNoOfRowsAffected());

                final DataCell warningCell =
                    status.hasWarning() ? new StringCell(status.getWarning().getMessage()) : new MissingCell(null);

                outputRow = new AppendedColumnRow(inputRow, statusCell, warningCell);
            }

            try {
                m_rowOutput.push(outputRow);
            } catch (InterruptedException e) {
                LOGGER.warn("Cannot push the " + outputRow.getKey() + " DataRow to an output table.", e);
            }
        }
    }
}
