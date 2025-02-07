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

import java.util.Objects;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;

/**
 * Helper methods for the port object specifications used in the new database framework.
 *
 * @author Viktor Buria
 * @since 4.3
 */
public final class PortObjectSpecHelper {

    /**
     * The default message if the input object is null.
     */
    static final String NULL_MESSAGE = "Database connection is not available. If the input port is connected either "
        + "execute its predecessor node or enable the 'Retrieve in configure' option in the Advanced tab of "
        + "the DB connector node.";

    /**
     * The default missing db connection message.
     */
    static final String MSG_MISSING_CONNECTION = "Database connection does not exist."
            + " Please reset the corresponding connector node.";

    /**
     * Validates and casts the given port object specification to the {@linkplain DataTableSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @return the {@linkplain DataTableSpec} object
     * @throws InvalidSettingsException if validation of the port object specification has failed
     */
    public static DataTableSpec asDataTableSpec(final PortObjectSpec spec) throws InvalidSettingsException {

        checkTypeOfPortSpec(spec, DataTableSpec.class);

        final DataTableSpec tableSpec = (DataTableSpec)spec;

        if (tableSpec == null) {
            throw new InvalidSettingsException("Data table specification is not available.");
        } else if (tableSpec.getNumColumns() == 0) {
            throw new InvalidSettingsException("Data table specification does not contain columns.");
        }
        return tableSpec;
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBPortObject}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @return the {@linkplain DBPortObject} object
     * @throws InvalidSettingsException if validation of port object specification has failed
     * @since 4.4
     */
    public static DBPortObject asDBPortObject(final PortObjectSpec spec)
            throws InvalidSettingsException {
        return asDBPortObject(spec, true);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBPortObject}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @param notNull when {@code true} DO NOT allow an empty port object specification AND missing db session,
     * otherwise {@code false}.
     * @return the {@linkplain DBPortObject} object
     * @throws InvalidSettingsException if validation of port object specification has failed
     */
    public static DBPortObject asDBPortObject(final PortObjectSpec spec, final boolean notNull)
            throws InvalidSettingsException {
        return asDBPortObject(spec, notNull, true);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBPortObject}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @param notNull when {@code true} DO NOT allow an empty port object specification AND missing db session,
     * otherwise {@code false}.
     * @param notMissing when {@code true} DO NOT allow a missing db session, otherwise {@code false}.
     * @return the {@linkplain DBPortObject} object
     * @throws InvalidSettingsException if validation of port object specification has failed
     * @since 4.4
     */
    public static DBPortObject asDBPortObject(final PortObjectSpec spec, final boolean notNull,
        final boolean notMissing)
            throws InvalidSettingsException {
        return asDBPortObject(spec, notNull, notMissing, MSG_MISSING_CONNECTION);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBPortObject}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @param notNull when {@code true} DO NOT allow an empty port object specification AND missing db session,
     * otherwise {@code false}.
     * @param notMissing when {@code true} DO NOT allow a missing db session, otherwise {@code false}.
     * @param missingMsg message to display if the session is missing.
     * @return the {@linkplain DBPortObject} object
     * @throws InvalidSettingsException if validation of port object specification has failed
     * @since 4.4
     */
    public static DBPortObject asDBPortObject(final PortObjectSpec spec, final boolean notNull,
        final boolean notMissing, final String missingMsg)
            throws InvalidSettingsException {
        if (spec instanceof DBPortObject) {
            final DBPortObject dbSpec = (DBPortObject)spec;
            checkSpec(dbSpec, notNull, notMissing, MSG_MISSING_CONNECTION);
            return dbSpec;
        }
        final String msg;
        if (spec == null) {
            if (!notNull) {
                return null;
            }
            msg = NULL_MESSAGE;
        } else {
            msg = spec.getClass().getSimpleName() + " is invalid port type, "
                    + "DBPortObject is required.";
        }
        throw new InvalidSettingsException(msg);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBSessionPortObjectSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @param notNull when {@code true} DO NOT allow an empty port object specification AND missing db session,
     * otherwise {@code false}.
     * @return the {@linkplain DBSessionPortObjectSpec} object
     * @throws InvalidSettingsException if validation of port object specification has failed
     */
    public static DBSessionPortObjectSpec asDBSessionPortObjectSpec(final PortObjectSpec spec, final boolean notNull)
        throws InvalidSettingsException {
        return asDBSessionPortObjectSpec(spec, notNull, true);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBSessionPortObjectSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @param notNull when {@code true} DO NOT allow an empty port object specification, otherwise {@code false}.
     * @param notMissing when {@code true} DO NOT allow a missing db session, otherwise {@code false}.
     * @return the {@linkplain DBSessionPortObjectSpec} object
     * @throws InvalidSettingsException if validation of port object specification has failed
     */
    public static DBSessionPortObjectSpec asDBSessionPortObjectSpec(final PortObjectSpec spec, final boolean notNull,
        final boolean notMissing) throws InvalidSettingsException {
        return asDBSessionPortObjectSpec(spec, notNull, notMissing, MSG_MISSING_CONNECTION);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBSessionPortObjectSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @param notNull when {@code true} DO NOT allow an empty port object specification, otherwise {@code false}.
     * @param notMissing when {@code true} DO NOT allow a missing db session, otherwise {@code false}.
     * @param missingMsg message to display if the session is missing.
     * @return the {@linkplain DBSessionPortObjectSpec} object
     * @throws InvalidSettingsException if validation of port object specification has failed
     */
    public static DBSessionPortObjectSpec asDBSessionPortObjectSpec(final PortObjectSpec spec, final boolean notNull,
        final boolean notMissing, final String missingMsg) throws InvalidSettingsException {
        checkTypeOfPortSpec(spec, DBSessionPortObjectSpec.class);
        final DBSessionPortObjectSpec sessionSpec = (DBSessionPortObjectSpec)spec;
        checkSpec(sessionSpec, notNull, notMissing, missingMsg);
        return sessionSpec;
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBDataPortObjectSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @param notNull when {@code true} DO NOT allow an empty port object specification AND missing db session,
     * otherwise {@code false}.
     * @return the {@linkplain DBDataPortObjectSpec} object
     * @throws InvalidSettingsException if validation of port object specification has failed
     */
    public static DBDataPortObjectSpec asDBDataPortObjectSpec(final PortObjectSpec spec, final boolean notNull)
        throws InvalidSettingsException {
        return asDBDataPortObjectSpec(spec, notNull, true);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBDataPortObjectSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @param notNull when {@code true} DO NOT allow an empty port object specification, otherwise {@code false}.
     * @param notMissing when {@code true} DO NOT allow a missing db session, otherwise {@code false}.
     * @return the {@linkplain DBDataPortObjectSpec} object
     * @throws InvalidSettingsException if validation of port object specification has failed
     */
    public static DBDataPortObjectSpec asDBDataPortObjectSpec(final PortObjectSpec spec, final boolean notNull,
        final boolean notMissing) throws InvalidSettingsException {
        return asDBDataPortObjectSpec(spec, notNull, notMissing, MSG_MISSING_CONNECTION);
    }

    /**
     * Validates and casts the given port object specification to the {@linkplain DBDataPortObjectSpec}.
     *
     * @param spec the {@linkplain PortObjectSpec} object
     * @param notNull when {@code true} DO NOT allow an empty port object specification, otherwise {@code false}.
     * @param notMissing when {@code true} DO NOT allow a missing db session, otherwise {@code false}.
     * @param missingMsg message to display if the session is missing.
     * @return the {@linkplain DBDataPortObjectSpec} object
     * @throws InvalidSettingsException if validation of port object specification has failed
     */
    public static DBDataPortObjectSpec asDBDataPortObjectSpec(final PortObjectSpec spec, final boolean notNull,
        final boolean notMissing, final String missingMsg) throws InvalidSettingsException {
        checkTypeOfPortSpec(spec, DBDataPortObjectSpec.class);
        final DBDataPortObjectSpec dbPortSpec = (DBDataPortObjectSpec)spec;
        checkSpec(dbPortSpec, notNull, notMissing, missingMsg);
        return dbPortSpec;
    }

    private static void checkSpec(final DBPortObject dbPortSpec, final boolean notNull,
        final boolean notMissing, final String missingMsg) throws InvalidSettingsException {
        if (dbPortSpec == null) {
            if (notNull) {
                throw new InvalidSettingsException(NULL_MESSAGE);
            }
        } else if (notMissing && !dbPortSpec.isSessionExists()) {
            throw new InvalidSettingsException(missingMsg);
        }
    }

    private static void checkTypeOfPortSpec(final PortObjectSpec portSpec,
        final Class<? extends PortObjectSpec> portClass) throws InvalidSettingsException {

        if (portSpec != null && Objects.requireNonNull(portClass, "portClass") != portSpec.getClass()) {
            throw new InvalidSettingsException(portSpec.getClass().getSimpleName() + " is invalid port type, "
                + portClass.getSimpleName() + " is required.");
        }
    }

    private PortObjectSpecHelper() {
        throw new UnsupportedOperationException();
    }

}
