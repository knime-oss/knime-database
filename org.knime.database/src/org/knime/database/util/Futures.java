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
package org.knime.database.util;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;

import java.sql.SQLException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;

/**
 * Static utility methods for working with {@linkplain Future futures}.
 *
 * @author Noemi Balassa
 */
public final class Futures {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(Futures.class);

    /**
     * Interrupts the current thread and then makes the monitor check whether the execution has been canceled, which
     * results in a {@link CanceledExecutionException} being thrown.
     *
     * @param interruptedException the exception caught while waiting to retrieve the result of a task.
     * @param monitor the {@link ExecutionMonitor} for detecting cancellation.
     * @param operationName the name of the interrupted operation.
     * @throws CanceledExecutionException every time.
     * @throws IllegalArgumentException if {@code operationName} is blank.
     * @throws IllegalStateException if the expected {@link CanceledExecutionException} is not thrown by
     *             {@code monitor}.
     * @throws NullPointerException if {@code interruptedException}, {@code monitor}, or {@code operationName} is
     *             {@code null}.
     */
    public static void throwCanceledExecutionException(final InterruptedException interruptedException,
        final ExecutionMonitor monitor, final String operationName) throws CanceledExecutionException {
        requireNonNull(interruptedException, "interruptedException");
        requireNonNull(monitor, "monitor");
        if (isBlank(requireNonNull(operationName, "operationName"))) {
            throw new IllegalArgumentException("operationName must not be blank.");
        }
        LOGGER.debugWithFormat("%s has been interrupted.", operationName);
        Thread.currentThread().interrupt();
        monitor.checkCanceled(); // This throws after the interrupt.
        throw new IllegalStateException("CanceledExecutionException should have been thrown.");
    }

    /**
     * Throws an execution exception caught during a database operation as a recognized exception type.
     *
     * @param exception the exception caught when attempting to retrieve the result of a task that aborted by throwing
     *            an exception.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws NullPointerException if {@code exception} is {@code null}.
     * @throws SQLException if a database or unknown error occurred.
     */
    public static void throwDatabaseExecutionException(final ExecutionException exception)
        throws CanceledExecutionException, SQLException {
        final Throwable cause = requireNonNull(exception, "exception").getCause();
        if (cause == null) {
            throw new SQLException(exception.getMessage(), exception);
        } else if (cause instanceof CanceledExecutionException) {
            throw (CanceledExecutionException)cause;
        } else if (cause instanceof SQLException) {
            throw (SQLException)cause;
        } else {
            throw new SQLException(cause.getMessage(), cause);
        }
    }

    private Futures() {
        throw new UnsupportedOperationException();
    }
}
