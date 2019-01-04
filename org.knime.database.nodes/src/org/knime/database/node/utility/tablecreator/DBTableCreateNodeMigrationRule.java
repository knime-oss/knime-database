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
 *   Sep 27, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.utility.tablecreator;

import static org.knime.node.workflow.migration.MigrationNodeMatchResult.NO_MATCH;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.knime.core.node.NodeFactory;
import org.knime.node.workflow.migration.MigrationNodeMatchResult;
import org.knime.node.workflow.migration.NodeMigrationAction;
import org.knime.node.workflow.migration.NodeMigrationRule;
import org.knime.node.workflow.migration.model.MigrationNode;
import org.knime.node.workflow.migration.model.MigrationNodePort;

/**
 * Node migration rule for the <em>table creator</em> node.
 *
 * @author Noemi Balassa
 */
public class DBTableCreateNodeMigrationRule extends NodeMigrationRule {

    @Override
    protected Class<? extends NodeFactory<?>> getReplacementNodeFactoryClass(final MigrationNode migrationNode,
        final MigrationNodeMatchResult matchResult) {
        return DBTableCreateNodeFactory.class;
    }

    @Override
    protected MigrationNodeMatchResult match(final MigrationNode migrationNode) {
        final Class<?> factoryClass = migrationNode.getOriginalNodeFactoryClass();
        if (factoryClass != null && "org.knime.base.node.io.database.tablecreator.DBTableCreatorNodeFactory"
            .equals(factoryClass.getName())) {
            final Map<MigrationNode, NodeMigrationAction> actions =
                Collections.singletonMap(migrationNode, NodeMigrationAction.REPLACE);
            return MigrationNodeMatchResult.of(actions);
        }
        return NO_MATCH;
    }

    @Override
    protected void migrate(final MigrationNode migrationNode, final MigrationNodeMatchResult matchResult) {
        final List<MigrationNodePort> originalInputPorts = migrationNode.getOriginalInputPorts();
        final List<MigrationNodePort> originalOutputPorts = migrationNode.getOriginalOutputPorts();
        final List<MigrationNodePort> newInputPorts = migrationNode.getNewInputPorts();
        final List<MigrationNodePort> newOutputPorts = migrationNode.getNewOutputPorts();
        associateOriginalPortWithNew(originalInputPorts.get(0), newInputPorts.get(0));
        associateOriginalPortWithNew(originalInputPorts.get(1), newInputPorts.get(1));
        associateOriginalPortWithNew(originalInputPorts.get(2), newInputPorts.get(2));
        associateOriginalPortWithNew(originalOutputPorts.get(0), newOutputPorts.get(0));
        associateOriginalPortWithNew(originalOutputPorts.get(1), newOutputPorts.get(1));
    }

}
