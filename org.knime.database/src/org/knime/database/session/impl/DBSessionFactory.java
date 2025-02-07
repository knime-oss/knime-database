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

package org.knime.database.session.impl;

import java.sql.SQLException;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.VariableContext;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionInformation;

/**
 * Factory class to create new {@link DBSession}s.
 *
 * @author Tobias Koetter
 */
public final class DBSessionFactory {

    private DBSessionFactory() {
        throw new UnsupportedOperationException();
    }

    /**
     * Creates a new {@link DBSession}.
     *
     * @param sessionInfo {@link DBSessionInformation}
     * @param variableContext the provider of the currently available variables.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @return a {@link DBSession} object.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if an error occurs during the initialization of the database connection.
     */
    public static CloseableDBSession create(final DBSessionInformation sessionInfo,
        final VariableContext variableContext, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        return new DefaultDBSession(sessionInfo, variableContext, monitor);
    }

    /**
     * Creates a {@link DefaultDBSession} with an associated transaction, based on an existing instance.
     *
     * @param session the session to be associated with a transaction.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @return a {@link DefaultDBSession} object with its own unique identifier.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if an error occurs during the initialization of the transaction.
     */
    public static CloseableDBSession createWithTransaction(final CloseableDBSession session,
        final ExecutionMonitor monitor) throws CanceledExecutionException, SQLException {
        return DefaultDBSession.createWithTransaction((DefaultDBSession)session, monitor);
    }

}
