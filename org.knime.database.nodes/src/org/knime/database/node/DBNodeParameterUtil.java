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
 *   19 Sept 2025 (Robin Gerling): created
 */
package org.knime.database.node;

import java.util.Optional;

import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.database.DBType;
import org.knime.database.port.AbstractDBPortObject;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.updates.StateProvider;

/**
 * This utility contains common logic used in class implementing NodeParameters.
 *
 * @author Robin Gerling
 * @since 5.8
 */
public final class DBNodeParameterUtil {

    private DBNodeParameterUtil() {
        // util
    }

    /**
     * Provides the current {@link DBType} of the input database connection or table. If no connection is available,
     * {@link Optional#empty()} is returned.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     * @author David Hickey, TNG Technology Consulting GmbH
     */
    public static class DBTypeProvider implements StateProvider<Optional<DBType>> {

        @Override
        public final void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public final Optional<DBType> computeState(final NodeParametersInput context)
            throws StateComputationFailureException {
            final var spec = getDBPortObjectSpec(context);
            if (spec.isPresent() && spec.get() instanceof AbstractDBPortObject dbSpec && dbSpec.isSessionExists()) {
                return Optional.of(dbSpec.getDBSession().getDBType());
            }
            return Optional.empty();
        }

        /**
         * Determine the spec from which to retrieve the {@link DBType}.
         *
         * @param context
         * @return the db port object spec from which to extract the DBType
         */
        public Optional<PortObjectSpec> getDBPortObjectSpec(final NodeParametersInput context) {
            return context.getInPortSpec(0);
        }
    }

}
