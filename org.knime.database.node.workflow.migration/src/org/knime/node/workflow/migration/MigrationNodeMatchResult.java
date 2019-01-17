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
 *   Sep 21, 2018 (Noemi_Balassa): created
 */
package org.knime.node.workflow.migration;

import static java.util.Collections.emptyMap;
import static java.util.Collections.singletonMap;
import static java.util.Objects.requireNonNull;

import java.util.Map;

import org.knime.node.workflow.migration.model.MigrationNode;

/**
 * The result of a match operation against nodes from a workflow migration model.
 *
 * @author Noemi Balassa
 */
public interface MigrationNodeMatchResult {

    /**
     * Singleton instance with the meaning of <em>no node has been matched</em>.
     */
    MigrationNodeMatchResult NO_MATCH = new MigrationNodeMatchResult() {

        @Override
        public Map<MigrationNode, NodeMigrationAction> getNodeActions() {
            return emptyMap();
        }

    };

    /**
     * Obtains an instance that reports the specified actions.
     *
     * @param actions a mapping of migration actions associated with the matched nodes. Allowed to be {@code null}.
     * @return a {@link MigrationNodeMatchResult} object with the actions to perform if {@code actions} is neither
     *         {@code null} nor empty, otherwise that <em>{@linkplain #NO_MATCH no node has been matched}</em>.
     */
    static MigrationNodeMatchResult of(final Map<MigrationNode, NodeMigrationAction> actions) {
        if (actions == null || actions.isEmpty()) {
            return NO_MATCH;
        }
        return new MigrationNodeMatchResult() {
            @Override
            public Map<MigrationNode, NodeMigrationAction> getNodeActions() {
                return actions;
            }
        };
    }

    /**
     * Obtains an instance that reports the specified action for a single migration node.
     *
     * @param migrationNode the only matched node.
     * @param action the action to be performed on the matched node. {@code null} indicates that the node has not been
     *            matched.
     * @return a {@link MigrationNodeMatchResult} object with the action to perform if {@code action} is not
     *         {@code null}, otherwise that <em>{@linkplain #NO_MATCH no node has been matched}</em>.
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     */
    static MigrationNodeMatchResult of(final MigrationNode migrationNode, final NodeMigrationAction action) {
        requireNonNull(migrationNode, "migrationNode");
        if (action == null) {
            return NO_MATCH;
        }
        final Map<MigrationNode, NodeMigrationAction> actions = singletonMap(migrationNode, action);
        return new MigrationNodeMatchResult() {
            @Override
            public Map<MigrationNode, NodeMigrationAction> getNodeActions() {
                return actions;
            }
        };
    }

    /**
     * Gets the actions to be performed on the matched nodes.
     *
     * @return a mapping of migration actions associated with the matched nodes.
     */
    Map<MigrationNode, NodeMigrationAction> getNodeActions();

}
