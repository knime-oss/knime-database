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
