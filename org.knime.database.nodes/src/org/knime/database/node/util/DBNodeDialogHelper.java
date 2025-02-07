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

package org.knime.database.node.util;

import java.util.Optional;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.NodeContext;
import org.knime.database.DBType;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionSummary;

/**
 * Helper methods for database node dialogs.
 *
 * @author Viktor Buria
 * @since 4.3
 */
public final class DBNodeDialogHelper {

    /**
     * Message to display in dialog components that require the DB session which is not available in remote job view.
     */
    public static final String MSG_NO_CONNECTION_REMOTE = "DB connection not availabe in remote job view";

    /**
     * Message to display in dialog components that require the DB session but which is not available locally.
     */
    public static final String MSG_NO_CONNECTION_LOCAL = "Please provide a valid input connection";

    /**
     * Validates and casts the given port object specification to the {@linkplain DataTableSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @return the {@linkplain DataTableSpec} object
     * @throws NotConfigurableException if validation of the port object specification has failed
     */
    public static DataTableSpec asDataTableSpec(final PortObjectSpec spec) throws NotConfigurableException {
        try {
            return PortObjectSpecHelper.asDataTableSpec(spec);
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage());
        }
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBPortObject}.
     *
     * @param spec {@link PortObjectSpec} that implements the DBPortObject interface.
     * @return the input PortObjectSpec casted to {@link DBPortObject} or throws an Exception
     * @throws NotConfigurableException if validation of the port object specification has failed
     */
    public static DBPortObject asDBPortObject(final PortObjectSpec spec) throws NotConfigurableException {
        return asDBPortObject(spec, true);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBPortObject}.
     *
     * @param spec {@link PortObjectSpec} that implements the DBPortObject interface.
     * @param notNull when {@code true} DO NOT allow an empty port object specification AND missing db session,
     * otherwise {@code false}.
     * @return the input PortObjectSpec casted to {@link DBPortObject} or throws an Exception
     * @throws NotConfigurableException if validation of the port object specification has failed
     * @since 4.4
     */
    public static DBPortObject asDBPortObject(final PortObjectSpec spec, final boolean notNull)
            throws NotConfigurableException {
        return asDBPortObject(spec, notNull, true);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBPortObject}.
     *
     * @param spec {@link PortObjectSpec} that implements the DBPortObject interface.
     * @param notNull when {@code true} DO NOT allow an empty port object specification AND missing db session,
     * otherwise {@code false}.
     * @param notMissing when {@code true} DO NOT allow a missing db session, otherwise {@code false}.
     * @return the input PortObjectSpec casted to {@link DBPortObject} or throws an Exception
     * @throws NotConfigurableException if validation of the port object specification has failed
     * @since 4.4
     */
    public static DBPortObject asDBPortObject(final PortObjectSpec spec, final boolean notNull,
        final boolean notMissing)
            throws NotConfigurableException {
        try {
            return PortObjectSpecHelper.asDBPortObject(spec, notNull, notMissing,
                getNoSessionMsg(PortObjectSpecHelper.MSG_MISSING_CONNECTION));
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage());
        }
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBSessionPortObjectSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @return the {@linkplain DBSessionPortObjectSpec} object
     * @throws NotConfigurableException if validation of port object specification has failed
     */
    public static DBSessionPortObjectSpec asDBSessionPortObjectSpec(final PortObjectSpec spec)
        throws NotConfigurableException {
        return asDBSessionPortObjectSpec(spec, true);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBSessionPortObjectSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @param notNull when {@code true} DO NOT allow an empty port object specification AND missing db session,
     * otherwise {@code false}.
     * @return the {@linkplain DBSessionPortObjectSpec} object
     * @throws NotConfigurableException if validation of port object specification has failed
     */
    public static DBSessionPortObjectSpec asDBSessionPortObjectSpec(final PortObjectSpec spec, final boolean notNull)
        throws NotConfigurableException {
        return asDBSessionPortObjectSpec(spec, notNull, true);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBSessionPortObjectSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @param notNull when {@code true} DO NOT allow an empty port object specification, otherwise {@code false}.
     * @param notMissing when {@code true} DO NOT allow a missing db session, otherwise {@code false}.
     * @return the {@linkplain DBSessionPortObjectSpec} object
     * @throws NotConfigurableException if validation of port object specification has failed
     */
    public static DBSessionPortObjectSpec asDBSessionPortObjectSpec(final PortObjectSpec spec, final boolean notNull,
        final boolean notMissing) throws NotConfigurableException {
        try {
            return PortObjectSpecHelper.asDBSessionPortObjectSpec(spec, notNull, notMissing,
                getNoSessionMsg(PortObjectSpecHelper.MSG_MISSING_CONNECTION));
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage());
        }
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBDataPortObjectSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @return the {@linkplain DBDataPortObjectSpec} object
     * @throws NotConfigurableException if validation of port object specification has failed
     */
    public static DBDataPortObjectSpec asDBDataPortObjectSpec(final PortObjectSpec spec)
        throws NotConfigurableException {
        return asDBDataPortObjectSpec(spec, true);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBDataPortObjectSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @param notNull when {@code true} DO NOT allow an empty port object specification AND missing db session,
     * otherwise {@code false}.
     * @return the {@linkplain DBDataPortObjectSpec} object
     * @throws NotConfigurableException if validation of port object specification has failed
     */
    public static DBDataPortObjectSpec asDBDataPortObjectSpec(final PortObjectSpec spec, final boolean notNull)
        throws NotConfigurableException {
        return asDBDataPortObjectSpec(spec, notNull, true);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBDataPortObjectSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @param notNull when {@code true} DO NOT allow an empty port object specification, otherwise {@code false}.
     * @param notMissing when {@code true} DO NOT allow a missing db session, otherwise {@code false}.
     * @return the {@linkplain DBDataPortObjectSpec} object
     * @throws NotConfigurableException if validation of port object specification has failed
     */
    public static DBDataPortObjectSpec asDBDataPortObjectSpec(final PortObjectSpec spec, final boolean notNull,
        final boolean notMissing) throws NotConfigurableException {
        try {
            return PortObjectSpecHelper.asDBDataPortObjectSpec(spec, notNull, notMissing,
                getNoSessionMsg(PortObjectSpecHelper.MSG_MISSING_CONNECTION));
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage());
        }
    }

    private DBNodeDialogHelper() {
        throw new UnsupportedOperationException();
    }

    /**
     * Checks whether the node is executed in the remote job view or not.
     *
     * @return {@code true} if the workflow is executed via the remote job view and thus the DB session is not available
     * in the client
     */
    public static boolean isRemoteContext() {
        return NodeContext.getContext() != null && NodeContext.getContext().getNodeContainer() == null;
    }

    /**
     * Returns the {@link DBSession} for the given {@link DBPortObject} if available otherwise it returns an empty
     * {@link Optional}. It also checks if the workflow is executed via remote job view in which case it also returns
     * an empty {@link Optional}.
     *
     * @param dbPortObject the {@link DBPortObject} to get the {@link DBSession}
     * @return the {@link DBSession} or an empty {@link Optional} if the object is null, or the session is not
     * available or invalid
     * @see #getDBSessionSummary(DBPortObject)
     */
    public static Optional<DBSession> getDBSession(final DBPortObject dbPortObject) {
        if (dbPortObject == null || !dbPortObject.isSessionExists() || isRemoteContext()) {
            return Optional.empty();
        }
        return Optional.of(dbPortObject.getDBSession());
    }

    /**
     * Returns the {@link DBSession} for the given {@link DBPortObject} if available otherwise it throws a
     * {@link NotConfigurableException}.
     *
     * @param dbPortObject the {@link DBPortObject} to get the {@link DBSession}
     * @param notNull when {@code true} DO NOT allow a missing db session, otherwise {@code false}.
     * @return the {@link DBSession}
     * @throws NotConfigurableException if validation of port object specification has failed
     * @see #getDBSessionSummary(DBPortObject, boolean)
     */
    public static DBSession getDBSession(final DBPortObject dbPortObject, final boolean notNull)
            throws NotConfigurableException {
        final Optional<DBSession> sessionOptional = getDBSession(dbPortObject);
        if (sessionOptional.isPresent()) {
            return sessionOptional.get();
        }
        if (notNull) {
            final String errorMessage;
            errorMessage = getNoSessionMsg("No input connection available");
            throw new NotConfigurableException(errorMessage);
        }
        return null;
    }

    /**
     *  Returns the {@link DBSessionSummary} for the given {@link DBPortObject} if available otherwise it returns
     *  an empty {@link Optional}.
     *
     * @param dbPortObject the {@link DBPortObject} to get the {@link DBType}
     * @return {@link DBSessionSummary} of the given {@link DBPortObject}
     * @since 4.4
     */
    public static Optional<DBSessionSummary> getDBSessionSummary(final DBPortObject dbPortObject) {
        if (dbPortObject != null) {
            final Optional<DBSessionSummary> sessionSummary = dbPortObject.getSessionSummary();
            if (sessionSummary.isPresent()) {
                return sessionSummary;
            }
            final Optional<DBSession> dbSession = getDBSession(dbPortObject);
            if (dbSession.isPresent()) {
                return Optional.of(dbSession.get().getSessionInformation());
            }
        }
        return Optional.empty();
    }

    /**
     *  Returns the {@link DBSessionSummary} for the given {@link DBPortObject} if available otherwise it throws a
     * {@link NotConfigurableException}.
     *
     * @param dbPortObject the {@link DBPortObject} to get the {@link DBType}
     * @param notNull when {@code true} DO NOT allow a missing db session, otherwise {@code false}.
     * @return {@link DBSessionSummary} of the given {@link DBPortObject}
     * @throws NotConfigurableException if validation of port object specification has failed
     * @since 4.4
     */
    public static DBSessionSummary getDBSessionSummary(final DBPortObject dbPortObject, final boolean notNull)
            throws NotConfigurableException {
        final Optional<DBSessionSummary> typeOptional = getDBSessionSummary(dbPortObject);
        if (typeOptional.isPresent()) {
            return typeOptional.get();
        }
        if (notNull) {
            final String errorMessage;
            errorMessage = getNoSessionMsg("No input connection available");
            throw new NotConfigurableException(errorMessage);
        }
        return null;
    }

    /**
     * Utility method that returns the standard missing connection message either for local or remote execution.
     *
     * @return the String to display when the session is not available
     * @see #getDBSession(DBPortObject)
     */
    public static String getNoSessionMsg() {
        return getNoSessionMsg(MSG_NO_CONNECTION_LOCAL);
    }

    /**
     * Utility method that either returns the standard missing connection message if the dialog is opened in
     * the remote job view or the given message.
     *
     * @param localMsg the message to show in the case the dialog is opened in local view
     * @return the String to display when the session is not available
     * @see #getDBSession(DBPortObject)
     */
    public static String getNoSessionMsg(final String localMsg) {
        return getNoSessionMsg(localMsg, MSG_NO_CONNECTION_REMOTE);
    }

    /**
     * Utility method checks if the dialog is opened in remote job view or locally and then returns the appropriate
     * message.
     *
     * @param localMsg the message to show in the case the dialog is opened in local view
     * @param remoteMsg the message to show in case the dialog is opened in remote job view
     * @return the String to display when the session is not available
     * @see #getDBSession(DBPortObject)
     */
    public static String getNoSessionMsg(final String localMsg, final String remoteMsg) {
        final String errorMessage;
        if (isRemoteContext()) {
            errorMessage = remoteMsg;
        } else {
            errorMessage = localMsg;
        }
        return errorMessage;
    }

    /**
     * Utility method that checks if the dialog is opened in remote job view or locally and then returns the appropriate
     * message for the type mapping tab if the session is disabled.
     *
     * @return the message to show on type mapping tabs that are disabled due to a missing DB session
     */
    public static String getNoSessionTypeMappingMsg() {
        return getNoSessionMsg("Type mapping information not available due to missing input connection",
            "Type mapping information not available in remote job view");
    }
}
