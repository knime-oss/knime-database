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
 *   Jan 20, 2026 (paulbaernreuther): created
 */
package org.knime.database.node.webui.dbtableselection;

import java.util.Optional;

import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.port.DBPortObject;
import org.knime.database.session.DBSession;
import org.knime.node.parameters.NodeParametersInput;

/**
 * Utility methods for the {@link DBTableSelectionWidget} and related providers that need access to a live DB session
 * from node parameters context or port object specs.
 *
 * @since 5.12
 * @author KNIME GmbH, Konstanz, Germany
 */
public final class DBTableSelectionWidgetUtil {

    static final NodeLogger LOGGER = NodeLogger.getLogger(DBTableSelectionWidgetUtil.class);

    private DBTableSelectionWidgetUtil() {
        // prevent instantiation
    }

    static boolean isCatalogsSupported(final Optional<DBSession> session) {
        if (session.isPresent()) {
            return session.get().getAgent(DBMetadataReader.class).supportsCatalogs();
        }
        return false;
    }

    static Optional<String> getDBConnectionError(final Optional<DBSession> session) {
        if (session.isPresent()) {
            return Optional.empty();
        }
        return Optional.of("Currently, there exists no open database session. "
            + "To proceed, connect a database to the input port, or re-execute any upstream connector nodes.");
    }

    static Optional<DBSession> getDBSession(final NodeParametersInput parametersInput) {
        final var inSpecs = parametersInput.getInPortSpecs();
        final var dbInSpec = findDBInSpec(inSpecs);
        if (dbInSpec.isPresent() && dbInSpec.get().isSessionExists()) {
            return Optional.of(dbInSpec.get().getDBSession());
        }
        return Optional.empty();
    }

    /**
     * Get the first DBPortObject from the given array of PortObjectSpecs.
     *
     * @param inSpecs the array of PortObjectSpecs to search
     * @return an Optional containing the first DBPortObject found, or an empty Optional if none is found
     */
    public static Optional<DBPortObject> findDBInSpec(final PortObjectSpec[] inSpecs) {
        for (final var spec : inSpecs) {
            if (spec instanceof DBPortObject dbPortObject) {
                return Optional.of(dbPortObject);
            }
        }
        return Optional.empty();
    }

}
