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
 *   Sep 19, 2018 (Noemi_Balassa): created
 */
package org.knime.node.workflow.migration;

import static java.util.Collections.emptyList;
import static java.util.Collections.unmodifiableCollection;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;

import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.IExtensionPoint;
import org.eclipse.core.runtime.IExtensionRegistry;
import org.eclipse.core.runtime.Platform;
import org.knime.core.node.NodeLogger;

/**
 * Registry for all the {@linkplain NodeMigrationRule workflow node migration rule} implementations.
 *
 * @author Noemi Balassa
 */
public final class NodeMigrationRuleRegistry {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(NodeMigrationRuleRegistry.class);

    private static final String EXTENSION_POINT_ATTRIBUTE_CLASS = "class";

    private static final String EXTENSION_POINT_ID = "org.knime.database.node.workflow.migration.NodeMigrationRule";

    private static final NodeMigrationRuleRegistry INSTANCE = new NodeMigrationRuleRegistry();

    /**
     * Gets the singleton {@link NodeMigrationRuleRegistry} instance.
     *
     * @return the only {@link NodeMigrationRuleRegistry} instance.
     */
    public static NodeMigrationRuleRegistry getInstance() {
        return INSTANCE;
    }

    private final Collection<NodeMigrationRule> m_rules;

    private NodeMigrationRuleRegistry() {
        // Registry variable
        final List<NodeMigrationRule> rules = new ArrayList<>();
        // Load variables
        final String extensionPointId = EXTENSION_POINT_ID;
        final String executableAttribute = EXTENSION_POINT_ATTRIBUTE_CLASS;
        final Class<NodeMigrationRule> extensionClass = NodeMigrationRule.class;
        final BiConsumer<NodeMigrationRule, IConfigurationElement> handler = (rule, configuration) -> rules.add(rule);
        // Common loading logic
        final IExtensionRegistry extensionRegistry = Platform.getExtensionRegistry();
        LOGGER.debugWithFormat("Loading executable extensions of extension point: %s", extensionPointId);
        final IExtensionPoint extensionPoint = extensionRegistry.getExtensionPoint(extensionPointId);
        if (extensionPoint == null) {
            LOGGER.error("Invalid extension point: " + extensionPointId);
            throw new IllegalStateException("Invalid extension point id:" + extensionPointId);
        }
        for (IConfigurationElement configuration : extensionPoint.getConfigurationElements()) {
            try {
                final Object extension = configuration.createExecutableExtension(executableAttribute);
                if (extension != null) {
                    final String extensionClassName = extension.getClass().getSimpleName();
                    LOGGER.debugWithFormat("Executable extension %s has been created", executableAttribute);
                    if (extensionClass.isInstance(extension)) {
                        LOGGER.debugWithFormat("Executable is instance of %s", extensionClassName);
                        handler.accept(extensionClass.cast(extension), configuration);
                    } else {
                        LOGGER.warnWithFormat("Extension is not instance of %s", extensionClassName);
                    }
                } else {
                    LOGGER.warnWithFormat("Executable extension %s could not be created", executableAttribute);
                }
            } catch (final Throwable throwable) {
                LOGGER.error(throwable);
            }
        }
        // Registry initialization
        m_rules = rules.isEmpty() ? emptyList() : unmodifiableCollection(rules);
        LOGGER.info("Node migration rules: " + rules);
    }

    /**
     * Gets the registered node migration rules.
     *
     * @return a collection of {@link NodeMigrationRule} objects.
     */
    public Collection<NodeMigrationRule> getRules() {
        return m_rules;
    }

}
