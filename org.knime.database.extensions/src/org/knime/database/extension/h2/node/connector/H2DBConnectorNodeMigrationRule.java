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
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.database.node.connector.DBLocationType;
import org.knime.node.workflow.migration.MigrationException;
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
public class H2DBConnectorNodeMigrationRule extends NodeMigrationRule {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(H2DBConnectorNodeMigrationRule.class);

    @Override
    protected Class<? extends NodeFactory<?>> getReplacementNodeFactoryClass(final Node node,
        final NodeMatchResult matchResult) {
        return H2DBConnectorNodeFactory.class;
    }

    @Override
    protected NodeMatchResult match(final Node node) {
        final Class<?> factoryClass = node.getOriginalNodeFactoryClass();
        if (factoryClass != null
            && "org.knime.database.connectors.h2.H2ConnectorNodeFactory".equals(factoryClass.getName())) {
            final Map<Node, NodeMigrationAction> actions = Collections.singletonMap(node, NodeMigrationAction.REPLACE);
            return NodeMatchResult.of(actions);
        }
        return NO_MATCH;
    }

    @Override
    protected void migrate(final Node node, final NodeMatchResult matchResult) throws MigrationException {
        // Input ports
        final NodePort oldVariableInport = node.getOriginalInputPorts().get(0);
        final NodePort newVariableInport = node.getNewInputPorts().get(0);
        associateOriginalPortWithNew(oldVariableInport, newVariableInport);
        // Output ports
        final List<NodePort> originalOutputPorts = node.getOriginalOutputPorts();
        final List<NodePort> newOutputPorts = node.getNewOutputPorts();
        // Variable ports
        final NodePort oldVariableOutport = originalOutputPorts.get(0);
        final NodePort newVariableOutport = newOutputPorts.get(0);
        associateOriginalPortWithNew(oldVariableOutport, newVariableOutport);
        // Database connection ports
        final NodePort oldDatabaseJdbcConnectionOutport = originalOutputPorts.get(1);
        final NodePort newDatabaseConnectionOutport = newOutputPorts.get(1);
        associateOriginalPortWithNew(oldDatabaseJdbcConnectionOutport, newDatabaseConnectionOutport);
        // Model settings
        final NodeSettingsRO oldModelSettings = node.getOriginalNodeModelSettings();
        final H2DBConnectorSettings connectorSettings = new H2DBConnectorSettings(null);
        connectorSettings.setLocation(DBLocationType.FILE);
        try {
            connectorSettings.setPath(oldModelSettings.getConfig("h2-connection").getString("path", ""));
        } catch (final InvalidSettingsException settingsException) {
            LOGGER.error(settingsException.getMessage(), settingsException);
        }
        connectorSettings.saveSettingsTo(getNewNodeModelSettings(node));
        // Variable settings
        boolean pathVariableSettingPresent = false;
        String usedPathVariable = null;
        String exposedPathVariable = null;
        final NodeSettingsRO oldVariableSettings = node.getOriginalNodeVariableSettings();
        for (final String primaryKey : oldVariableSettings) {
            if ("h2-connection".equals(primaryKey)) {
                try {
                    final ConfigRO connectionVariableConfig = oldVariableSettings.getConfig(primaryKey);
                    for (final String secondaryKey : connectionVariableConfig) {
                        if ("path".equals(secondaryKey)) {
                            final ConfigRO pathVariableConfig = connectionVariableConfig.getConfig(secondaryKey);
                            pathVariableSettingPresent = true;
                            usedPathVariable = pathVariableConfig.getString("used_variable", null);
                            exposedPathVariable = pathVariableConfig.getString("exposed_variable", null);
                            break;
                        }
                    }
                    break;
                } catch (final InvalidSettingsException exception) {
                    throw new MigrationException(exception);
                }
            }
        }
        if (pathVariableSettingPresent) {
            final boolean usedPathVariablePresent = usedPathVariable != null && !usedPathVariable.isEmpty();
            final boolean exposedPathVariablePresent = exposedPathVariable != null && !exposedPathVariable.isEmpty();
            if (usedPathVariablePresent || exposedPathVariablePresent) {
                final ConfigWO newPathVariableConfig =
                    getNewNodeVariableSettings(node).addConfig("h2-connection").addConfig("path");
                newPathVariableConfig.addString("used_variable", usedPathVariablePresent ? usedPathVariable : null);
                newPathVariableConfig.addString("exposed_variable",
                    exposedPathVariablePresent ? exposedPathVariable : null);
            }
        }
    }

}
