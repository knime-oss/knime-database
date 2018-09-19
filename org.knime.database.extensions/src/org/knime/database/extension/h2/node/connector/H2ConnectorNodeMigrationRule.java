/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.extension.h2.node.connector;

import static org.knime.node.workflow.migration.NodeMatchResult.NO_MATCH;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.node.connector.DBLocationType;
import org.knime.node.workflow.migration.NodeMatchResult;
import org.knime.node.workflow.migration.NodeMigrationAction;
import org.knime.node.workflow.migration.NodeMigrationRule;
import org.knime.node.workflow.migration.model.Node;
import org.knime.node.workflow.migration.model.NodePort;

/**
 * Node migration rule for the <em>H2 database connector</em> node.
 *
 * @author Noemi Balassa
 */
public class H2ConnectorNodeMigrationRule extends NodeMigrationRule {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(H2ConnectorNodeMigrationRule.class);

    @Override
    public Class<? extends NodeFactory<?>> getReplacementNodeFactoryClass(final Node node,
        final NodeMatchResult matchResult) {
        return H2ConnectorNodeFactory.class;
    }

    @Override
    public NodeMatchResult match(final Node node) {
        final Class<?> factoryClass = node.getOriginalNodeFactoryClass();
        if (factoryClass != null
            && "org.knime.database.connectors.h2.H2ConnectorNodeFactory".equals(factoryClass.getName())) {
            final Map<Node, NodeMigrationAction> actions = Collections.singletonMap(node, NodeMigrationAction.REPLACE);
            return NodeMatchResult.of(actions);
        }
        return NO_MATCH;
    }

    @Override
    public void migrate(final Node node, final NodeMatchResult matchResult) {
        // Input ports
        final NodePort oldVariableInport = node.getOriginalInputPorts().get(0);
        final NodePort newVariableInport = node.getNewInputPorts().get(0);
        associateOriginalPortWithNew(oldVariableInport, newVariableInport);
        // Output ports
        final List<NodePort> originalOutputPorts = node.getOriginalOutputPorts();
        final List<NodePort> newOutputPorts = node.getNewOutputPorts();
        final NodePort oldVariableOutport = originalOutputPorts.get(0);
        final NodePort newVariableOutport = newOutputPorts.get(0);
        final NodePort oldDatabaseJdbcConnectionOutport = originalOutputPorts.get(1);
        final NodePort newDatabaseConnectionOutport = newOutputPorts.get(1);
        associateOriginalPortWithNew(oldVariableOutport, newVariableOutport);
        associateOriginalPortWithNew(oldDatabaseJdbcConnectionOutport, newDatabaseConnectionOutport);
        // Settings
        final NodeSettingsRO oldSettings = node.getOriginalNodeSettings();
        final NodeSettingsWO newSettings = getNewNodeSettings(node);
        final H2ConnectorSettings connectorSettings = new H2ConnectorSettings(null);
        connectorSettings.setLocation(DBLocationType.FILE);
        try {
            connectorSettings.setPath(oldSettings.getConfig("model").getConfig("h2-connection").getString("path", ""));
        } catch (final InvalidSettingsException settingsException) {
            LOGGER.error(settingsException.getMessage(), settingsException);
        }
        connectorSettings.saveSettingsTo((NodeSettingsWO)newSettings.addConfig("model"));
        saveNewNodeSettings(node, newSettings);
    }

}
