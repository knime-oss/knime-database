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
 *
 * History
 *   Oct 17, 2017 (Tobias): created
 */
package org.knime.database.port;

import java.util.Objects;

import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.impl.DBSessionCache;

/**
 * Abstract class for database session port objects.
 *
 * @author Tobias Koetter, KNIME
 */
public abstract class AbstractDBSessionPortObject {

    private final DBSessionID m_sessionID;

    /**
     * Constructs an {@link AbstractDBSessionPortObject}.
     *
     * @param sessionID the unique {@linkplain DBSessionID database session ID}
     */
    public AbstractDBSessionPortObject(final DBSessionID sessionID) {
        Objects.requireNonNull(sessionID, "sessionID must not be null");
        m_sessionID = sessionID;
    }

    /**
     * Gets a database session ID.
     *
     * @return the {@link DBSessionID}
     */
    public DBSessionID getSessionID() {
        return m_sessionID;
    }

    /**
     * Gets a database session information object.
     *
     * @return the {@link DBSessionInformation}
     */
    public DBSessionInformation getSessionInformation() {
        return getDBSession().getSessionInformation();
    }

    /**
     * Checks if database session exists.
     *
     * @return {@code true} when DB session was created, otherwise {@code false}.
     */
    public boolean isSessionExists() {
        return DBSessionCache.getInstance().get(m_sessionID).isPresent();
    }

    /**
     * Gets an existing database session.
     *
     * @return the {@link DBSession}
     * @throws IllegalStateException if database session couldn't be found by session ID.
     */
    public DBSession getDBSession() {
        return DBSessionCache.getInstance().get(m_sessionID).orElseThrow(
            () -> new IllegalStateException("DBSession with ID: " + m_sessionID + " not found in DBSessionCache"));
    }

    /**
     * Gets a database session information view.
     *
     * @return {@link DBSessionInformationView}
     */
    protected DBSessionInformationView getDBSessionInfoView() {
        return new DBSessionInformationView(getDBSession().getSessionInformation().toHtmlString());
    }
}
