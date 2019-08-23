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
package org.knime.database.connection.transaction;

import java.sql.SQLException;

/**
 * Represents a transaction and lets operations, e.g. completion or status querying, to be performed against the
 * transaction.
 *
 * @author Noemi Balassa
 */
public interface Transaction {
    /**
     * The possible statuses a {@link Transaction} object may report.
     *
     * @author Noemi Balassa
     */
    enum Status {
            /**
             * The transaction is active. A transaction cannot be made active again after it has any of the other
             * statuses.
             */
            ACTIVE,
            /**
             * The transaction is not active. A {@link Transaction} object having this status may indicate that the
             * transaction could not be started for reasons other than an error occurring, e.g. transactions being
             * disabled in the session settings or an active higher-scale transaction being in progress, and the
             * creation of an inactive transaction has been permitted. Otherwise the once active transaction has
             * completed. It is not possible to reactivate a transaction.
             */
            INACTIVE,
    }

    /**
     * Makes all changes made since the the last (auto-)commit/rollback permanent and releases any database locks
     * currently held by this transaction. If this transaction is not {@linkplain Status#ACTIVE active}, this method is
     * a no-op.
     *
     * @throws SQLException if a database error occurs.
     * @see #getStatus()
     * @see #rollback()
     */
    void commit() throws SQLException;

    /**
     * Gets the status of this transaction.
     *
     * @return the status of this transaction.
     * @see Status
     */
    Status getStatus();

    /**
     * Undoes all changes made since the the last (auto-)commit/rollback and releases any database locks currently held
     * by this transaction. If this transaction is not {@linkplain Status#ACTIVE active}, this method is a no-op.
     *
     * @throws SQLException if a database error occurs.
     * @see #getStatus()
     * @see #commit()
     */
    void rollback() throws SQLException;
}
