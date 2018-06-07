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
package org.knime.database.session;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;

/**
 * ID that identifies a {@link DBSession}.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBSessionID {

    private static final String CFG_CONTEXT_ID = "dbSessionID";

    private final String m_sessionID;

    /**
     * Constructor that creates a new unique session id.
     */
    public DBSessionID() {
        this(createID());
    }

    /**
     * Constructs a {@link DBSessionID}.
     *
     * @param sessionID the unique {@link DBSession} id
     */
    public DBSessionID(final String sessionID) {
        if (StringUtils.isBlank(sessionID)) {
            throw new IllegalArgumentException("DB session ID must not be empty");
        }
        m_sessionID = sessionID;
    }

    /**
     * Gets the session id.
     *
     * @return the session id
     */
    public String getID() {
        return m_sessionID;
    }

    /**
     * Creates a new session id.
     *
     * @return a unique id
     */
    private static String createID() {
        return java.util.UUID.randomUUID().toString();
    }

    @Override
    public int hashCode() {
        return m_sessionID.hashCode();
    }

    @Override
    public boolean equals(final Object obj) {
        if (obj == this) {
            return true;
        }
        if (obj == null || obj.getClass() != getClass()) {
            return false;
        }
        return ((DBSessionID)obj).m_sessionID.equals(m_sessionID);
    }

    @Override
    public String toString() {
        return m_sessionID;
    }

    /**
     * Creates a new {@link DBSessionID} from the {@link ConfigRO}.
     *
     * @param conf {@link ConfigRO} to read from
     * @return {@link DBSessionID}
     * @throws InvalidSettingsException if the {@link ConfigRO} does not contain a {@link DBSessionID}
     */
    public static DBSessionID fromConfigRO(final ConfigRO conf) throws InvalidSettingsException {
        return new DBSessionID(conf.getString(CFG_CONTEXT_ID));
    }

    /**
     * Saves the session id to the given {@link ConfigWO}.
     *
     * @param configWO {@link ConfigWO} to save the {@link DBSessionID}
     */
    public void saveToConfigWO(final ConfigWO configWO) {
        configWO.addString(CFG_CONTEXT_ID, m_sessionID);
    }
}
