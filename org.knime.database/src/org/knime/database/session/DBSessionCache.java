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

package org.knime.database.session;

import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.VariableContext;
import org.knime.database.session.impl.DBSessionFactory;

/**
 * Singleton that caches {@link DBSession} based on their unique id that is returned by the
 * {@link DBSessionInformation#getID()} method.
 *
 * @author Tobias Koetter
 */
public final class DBSessionCache {

    private static final DBSessionCache INSTANCE = new DBSessionCache();

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBSessionCache.class);

    private final Map<DBSessionID, CloseableDBSession> m_cache = new ConcurrentHashMap<>();

    private DBSessionCache() {
        // prevent object creation
    }

    /**
     * Gets the singleton {@link DBSessionCache} instance.
     *
     * @return the only {@link DBSessionCache} instance.
     */
    public static DBSessionCache getInstance() {
        return INSTANCE;
    }

    /**
     * Associates a new broad transaction with the session identified by the given ID and gets the new session's ID.
     *
     * @param sessionId the ID of the session to be associated with a transaction.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @return the {@link DBSessionID} that identifies the session associated with the transaction.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if an error occurs during the initialization of the transaction.
     */
    public DBSessionID addTransactionTo(final DBSessionID sessionId, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        final CloseableDBSession session = DBSessionFactory.createWithTransaction(getExisting(sessionId), monitor);
        try {
            final DBSessionID newId = session.getID();
            m_cache.put(newId, session);
            return newId;
        } catch (final Throwable throwable) {
            try (CloseableDBSession sessionToClose = session) {
                throw throwable;
            }
        }
    }

    /**
     * Returns the {@link DBSession} for the given id if available.
     *
     * @param sessionId the unique {@link DBSessionID} that is returned by the {@link DBSessionInformation#getID()}
     *            method.
     * @return {@link Optional} with {@link DBSession} if present or empty if not present
     */
    public Optional<DBSession> get(final DBSessionID sessionId) {
        return Optional.ofNullable(m_cache.get(sessionId));
    }

    /**
     * Returns the {@link DBSession} for the given id or throw an {@link IllegalStateException} if session is not
     * available.
     *
     * @param sessionId the unique {@link DBSessionID} that is returned by the {@link DBSessionInformation#getID()}
     *            method.
     * @return the {@link DBSession} object
     * @throws IllegalStateException if database session is not available
     */
    public DBSession find(final DBSessionID sessionId) {
        return getExisting(sessionId);
    }

    /**
     * This method returns an existing {@link DBSession} or creates a new {@link DBSession} that matches the given
     * {@link DBSessionInformation}.
     *
     * @param sessionInfo {@link DBSessionInformation}
     * @param variableContext the provider of the currently available variables.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @return the {@link DBSession} created from the provided {@link DBSessionInformation}
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if an error occurs during the initialization of the database connection.
     */
    public DBSession getOrCreate(final DBSessionInformation sessionInfo, final VariableContext variableContext,
        final ExecutionMonitor monitor) throws CanceledExecutionException, SQLException {
        final CloseableDBSession existingSession = m_cache.get(sessionInfo.getID());
        if (existingSession != null) {
            return existingSession;
        }
        LOGGER.debugWithFormat("New database session: %s", sessionInfo);
        final CloseableDBSession session = DBSessionFactory.create(sessionInfo, variableContext, monitor);
        m_cache.put(session.getID(), session);
        return session;
    }

    /**
     * Destroys the {@link DBSession} identified by the argument.
     *
     * @param sessionID the {@link DBSessionID} that identifies the {@link DBSession} that is to be destroyed and
     *            removed from this cache
     */
    public void destroy(final DBSessionID sessionID) {
        get(sessionID).ifPresent(session -> {
            final DBSessionInformation sessionInformation = session.getSessionInformation();
            try {
                m_cache.remove(sessionInformation.getID());
                if (session instanceof CloseableDBSession) {
                    ((CloseableDBSession)session).close();
                }
            } catch (Exception e) {
                LOGGER.warn("Exception destroying DB session with id: " + sessionInformation.getID() + " of db type: "
                    + sessionInformation.getDBType() + ". Exception: " + e.getMessage());
            }
        });
    }

    private CloseableDBSession getExisting(final DBSessionID sessionId) {
        final CloseableDBSession session = m_cache.get(sessionId);
        if (session == null) {
            throw new IllegalStateException("DB session with ID: " + sessionId
                + " not found in session cache. Please reset the corresponding connector node.");
        }
        return session;
    }
}
