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

package org.knime.database.node.io;

import static org.knime.core.data.DataTableSpec.getUniqueColumnName;

import java.util.Objects;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.RowKey;
import org.knime.core.data.append.AppendedColumnRow;
import org.knime.core.data.container.BlobSupportDataRow;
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
public abstract class StreamingDMLStatusListener implements DMLStatusListener {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(StreamingDMLStatusListener.class);

    /**
     * Creates the {@link DataTableSpec} for the status and error column.
     *
     * @param columnPrefix the prefix to use for the status columns
     * @param dataSpec the input {@link DataTableSpec} to check for existing column names
     * @return the {@link DataTableSpec} with the status and error column spec
     */
    public static DataTableSpec createStatusAndErrorTableSpec(final String columnPrefix, final DataTableSpec dataSpec) {
        return new DataTableSpec(
            new DataColumnSpecCreator(getUniqueColumnName(dataSpec, columnPrefix + "Status"), IntCell.TYPE)
                .createSpec(),
            new DataColumnSpecCreator(getUniqueColumnName(dataSpec, columnPrefix + "Error"), StringCell.TYPE)
                .createSpec());
    }

    /**
     * Creates the {@link DataTableSpec} with only the status column.
     *
     * @param statusColumnName name of the status column
     * @param dataSpec the input {@link DataTableSpec} to check for existing column names
     * @return the {@link DataTableSpec} with the status column spec
     */
    public static DataTableSpec createStatusTableSpec(final String statusColumnName, final DataTableSpec dataSpec) {
        return new DataTableSpec(createStatusColumnSpec(dataSpec, statusColumnName));

    }

    /**
     * Creates the {@link DataTableSpec} with only the error column.
     *
     * @param errorColumnName name of the error column
     * @param dataSpec the input {@link DataTableSpec} to check for existing column names
     * @return the {@link DataTableSpec} with the error column spec
     */
    public static DataTableSpec createErrorTableSpec(final String errorColumnName, final DataTableSpec dataSpec) {
        return new DataTableSpec(createErrorColumnSpec(dataSpec, errorColumnName));

    }

    /**
     * Creates the {@link DataTableSpec} for the status and error column.
     *
     * @param statusColumnName name of the status column
     * @param errorColumnName name of the error column
     * @param dataSpec the input {@link DataTableSpec} to check for existing column names
     * @return the {@link DataTableSpec} with the status and error column spec
     */
    public static DataTableSpec createStatusAndErrorTableSpec(final String statusColumnName,
        final String errorColumnName, final DataTableSpec dataSpec) {
        return new DataTableSpec(createStatusColumnSpec(dataSpec, statusColumnName),
            createErrorColumnSpec(dataSpec, errorColumnName));

    }

    private static DataColumnSpec createStatusColumnSpec(final DataTableSpec dataSpec, final String statusColumnName) {
        return new DataColumnSpecCreator(getUniqueColumnName(dataSpec, statusColumnName), IntCell.TYPE).createSpec();
    }

    private static DataColumnSpec createErrorColumnSpec(final DataTableSpec dataSpec, final String errorColumnName) {
        return new DataColumnSpecCreator(getUniqueColumnName(dataSpec, errorColumnName), StringCell.TYPE).createSpec();
    }

    /**
     * Returns a {@link DMLStatusListener} object for streaming the input rows with additional operation status cells
     * appended to them.
     *
     * @param rowOutput the output to push data rows to.
     * @return a {@link DMLStatusListener} object.
     */
    public static DMLStatusListener forStreamingInputWithStatus(final RowOutput rowOutput) {
        return new StreamingDMLStatusListener(rowOutput) {
            @Override
            DataRow createOutputRow(final DataRow inputRow, final IntCell statusCell, final DataCell warningCell) {
                return new AppendedColumnRow(inputRow, statusCell, warningCell);
            }
        };
    }

    /**
     * Returns a {@link DMLStatusListener} object for streaming the input rows with additional operation status cells
     * appended to them.
     *
     * @param rowOutput the output to push data rows to.
     * @return a {@link DMLStatusListener} object.
     */
    public static DMLStatusListener forStreamingInputWithStatusWithoutError(final RowOutput rowOutput) {
        return new StreamingDMLStatusListener(rowOutput) {
            @Override
            DataRow createOutputRow(final DataRow inputRow, final IntCell statusCell, final DataCell warningCell) {
                return new AppendedColumnRow(inputRow, statusCell);
            }
        };
    }

    /**
     * Returns a {@link DMLStatusListener} object for streaming the input rows with additional operation warning/error
     * cells appended to them.
     *
     * @param rowOutput the output to push data rows to.
     * @return a {@link DMLStatusListener} object.
     */
    public static DMLStatusListener forStreamingInputWithErrorWithoutStatus(final RowOutput rowOutput) {
        return new StreamingDMLStatusListener(rowOutput) {
            @Override
            DataRow createOutputRow(final DataRow inputRow, final IntCell statusCell, final DataCell warningCell) {
                return new AppendedColumnRow(inputRow, warningCell);
            }
        };
    }

    /**
     * Returns a {@link DMLStatusListener} object for streaming rows that contain only the operation status cells for
     * each input row identifier in order.
     *
     * @param rowOutput the output to push data rows to.
     * @return a {@link DMLStatusListener} object.
     */
    public static DMLStatusListener forStreamingStatusOnly(final RowOutput rowOutput) {
        return new StreamingDMLStatusListener(rowOutput) {
            @Override
            DataRow createOutputRow(final DataRow inputRow, final IntCell statusCell, final DataCell warningCell) {
                return createRow(inputRow.getKey(), statusCell, warningCell);
            }
        };
    }

    /**
     * Returns a {@link DMLStatusListener} object for streaming rows that contain only the operation status cell for
     * each input row identifier in order (without the warning/error column).
     *
     * @param rowOutput the output to push data rows to.
     * @return a {@link DMLStatusListener} object.
     */
    public static DMLStatusListener forStreamingStatusOnlyWithoutError(final RowOutput rowOutput) {
        return new StreamingDMLStatusListener(rowOutput) {
            @Override
            DataRow createOutputRow(final DataRow inputRow, final IntCell statusCell, final DataCell warningCell) {
                return createRow(inputRow.getKey(), statusCell);
            }
        };
    }

    /**
     * Returns a {@link DMLStatusListener} object for streaming rows that contain only the operation warning/error cell
     * for each input row identifier in order (without the status column).
     *
     * @param rowOutput the output to push data rows to.
     * @return a {@link DMLStatusListener} object.
     */
    public static DMLStatusListener forStreamingErrorOnlyWithoutStatus(final RowOutput rowOutput) {
        return new StreamingDMLStatusListener(rowOutput) {
            @Override
            DataRow createOutputRow(final DataRow inputRow, final IntCell statusCell, final DataCell warningCell) {
                return createRow(inputRow.getKey(), warningCell);
            }
        };
    }

    /**
     * Returns a {@link DMLStatusListener} object for streaming the input rows without any change.
     *
     * @param rowOutput the output to push data rows to.
     * @return a {@link DMLStatusListener} object.
     */
    public static DMLStatusListener forStreamingUnchangedInput(final RowOutput rowOutput) {
        return new StreamingDMLStatusListener(rowOutput) {
            @Override
            DataRow createOutputRow(final DataRow inputRow, final IntCell statusCell, final DataCell warningCell) {
                throw new UnsupportedOperationException();
            }

            @Override
            DataRow getOutputRow(final DMLStatus status) {
                return status.getRow();
            }
        };
    }

    private static DataRow createRow(final RowKey key, final DataCell... cells) {
        return new BlobSupportDataRow(key, cells); // The cell array is not copied, unlike with DefaultRow.
    }

    private final RowOutput m_rowOutput;

    /**
     * Constructs the {@link StreamingDMLStatusListener} object.
     *
     * @param rowOutput the instance of {@link RowOutput} to push data rows to.
     */
    private StreamingDMLStatusListener(final RowOutput rowOutput) {
        m_rowOutput = Objects.requireNonNull(rowOutput, "rowOutput");
    }

    @Override
    public void accept(final DMLStatus[] executionStatuses) {
        for (DMLStatus status : executionStatuses) {
            try {
                m_rowOutput.push(getOutputRow(status));
            } catch (InterruptedException e) {
                final DataRow inputRow = status == null ? null : status.getRow();
                LOGGER.warn(
                    "Cannot push the " + (inputRow == null ? null : inputRow.getKey()) + " DataRow to an output table.",
                    e);
            }
        }
    }

    /**
     * Creates a new output row based on the input row and status cells.
     *
     * @param inputRow the input row.
     * @param statusCell the status cell containing the number of affected database rows.
     * @param warningCell the optional cell that may contain an additional description message.
     * @return a {@link DataRow} object.
     */
    abstract DataRow createOutputRow(DataRow inputRow, IntCell statusCell, DataCell warningCell);

    /**
     * Gets the output row from an input row's operation status.
     *
     * @param status the operation status of an input row.
     * @return a {@link DataRow} object.
     */
    DataRow getOutputRow(final DMLStatus status) {
        final IntCell statusCell = new IntCell(status.getNoOfRowsAffected());
        final DataCell warningCell =
            status.hasWarning() ? new StringCell(status.getWarning().getMessage()) : DataType.getMissingCell();
        return createOutputRow(status.getRow(), statusCell, warningCell);
    }
}
