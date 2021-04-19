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

package org.knime.database.port;

import java.util.Objects;
import java.util.Optional;

import org.knime.core.node.port.PortObject;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionCache;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.DBSessionSummary;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * Abstract class for database session port objects.
 *
 * @author Tobias Koetter, KNIME
 */
public abstract class AbstractDBPortObject implements DBPortObject {

    private final DBSessionID m_sessionID;

    private Optional<DBSessionSummary> m_sessionSummary;

    private final DataTypeMappingConfigurationData m_knimeToExternalTypeMapping;

    private final DataTypeMappingConfigurationData m_externalToKnimeTypeMapping;

    /**
     * Constructs an new {@link AbstractDBPortObject} object by copying data from another.
     *
     * @param portObject the {@link DBPortObject} object to copy data
     */
    public AbstractDBPortObject(final DBPortObject portObject) {
        this(portObject.getSessionID(), portObject.getSessionSummary(), portObject.getKnimeToExternalTypeMapping(),
            portObject.getExternalToKnimeTypeMapping());
    }

    /**
     * Constructs an {@link AbstractDBPortObject}.
     *
     * @param sessionID the unique {@linkplain DBSessionID database session ID}
     * @param knimeToExternal configuration that contains the KNIME to external data type mapping rules
     * @param externalToKnime configuration that contains the external to KNIME data type mapping rules
     */
    public AbstractDBPortObject(final DBSessionID sessionID, final DataTypeMappingConfigurationData knimeToExternal,
        final DataTypeMappingConfigurationData externalToKnime) {
        this(sessionID, Optional.empty(), knimeToExternal, externalToKnime);
    }

    /**
     * Constructs an {@link AbstractDBPortObject}.
     *
     * @param session {@link DBSessionSummary}
     * @param knimeToExternal configuration that contains the KNIME to external data type mapping rules
     * @param externalToKnime configuration that contains the external to KNIME data type mapping rules
     * @since 4.4
     */
    public AbstractDBPortObject(final DBSessionSummary session, final DataTypeMappingConfigurationData knimeToExternal,
        final DataTypeMappingConfigurationData externalToKnime) {
        this(session.getID(), Optional.of(session), knimeToExternal, externalToKnime);
    }

    /**
     * Constructs an {@link AbstractDBPortObject}.
     *
     * @param sessionID the unique {@linkplain DBSessionID database session ID}
     * @param sessionSummary {@link DBSessionSummary}
     * @param knimeToExternal configuration that contains the KNIME to external data type mapping rules
     * @param externalToKnime configuration that contains the external to KNIME data type mapping rules
     * @since 4.4
     */
    private AbstractDBPortObject(final DBSessionID sessionID, final Optional<DBSessionSummary> sessionSummary,
        final DataTypeMappingConfigurationData knimeToExternal,
        final DataTypeMappingConfigurationData externalToKnime) {
        m_sessionID = Objects.requireNonNull(sessionID, "sessionID");
        if (Objects.requireNonNull(sessionSummary, "sessionSummary").isPresent()) {
            m_sessionSummary = sessionSummary;
        } else {
            final Optional<DBSession> sessionOpt = DBSessionCache.getInstance().get(sessionID);
            if (sessionOpt.isPresent()) {
                m_sessionSummary = Optional.of(sessionOpt.get().getSessionInformation());
            } else {
                m_sessionSummary = Optional.empty();
            }
        }
        m_knimeToExternalTypeMapping = Objects.requireNonNull(knimeToExternal, "knimeToExternal");
        m_externalToKnimeTypeMapping = Objects.requireNonNull(externalToKnime, "externalToKnime");
    }

    @Override
    public DBSessionID getSessionID() {
        return m_sessionID;
    }

    @Override
    public Optional<DBSessionSummary> getSessionSummary() {
        if (m_sessionSummary.isEmpty()) {
            final Optional<DBSession> dbSession = DBSessionCache.getInstance().get(m_sessionID);
            if (dbSession.isPresent()) {
                m_sessionSummary = Optional.of(dbSession.get().getSessionInformation());
            }
        }
        return m_sessionSummary;
    }

    @Override
    public DBSessionInformation getSessionInformation() {
        return getDBSession().getSessionInformation();
    }

    @Override
    public boolean isSessionExists() {
        return DBSessionCache.getInstance().get(m_sessionID).isPresent();
    }

    @Override
    public DBSession getDBSession() {
        return DBSessionCache.getInstance().find(m_sessionID);
    }

    @Override
    public DataTypeMappingConfigurationData getKnimeToExternalTypeMapping() {
        return m_knimeToExternalTypeMapping;
    }

    @Override
    public DataTypeMappingConfigurationData getExternalToKnimeTypeMapping() {
        return m_externalToKnimeTypeMapping;
    }

    /**
     * Gets a database session information view.
     *
     * @return {@link DBSessionInformationView}
     */
    protected DBSessionInformationView getDBSessionInfoView() {
        return new DBSessionInformationView(isSessionExists()
            ? getDBSession().getSessionInformation().toHtmlString() : null);
    }


    /** Get a short summary of this <code>PortObject</code>.
     * The return value will be shown in a node port's tooltip, for instance.
     * @return Summary of the object's content, suitable for a tooltip. Empty
     * strings and null result values are ok (though not encouraged).
     * @see PortObject#getSummary()
     */
    public String getSummary() {
        if (isSessionExists()) {
            final DBSessionInformation sessionInformation = getSessionInformation();
            return sessionInformation.getDBType().getName() + " " + getSessionID();
        }
        return "Session id " + getSessionID();
    }
}
