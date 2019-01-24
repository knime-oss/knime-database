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

package org.knime.database.function.aggregation.impl;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.eclipse.core.runtime.IConfigurationElement;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.DBTypes;
import org.knime.database.function.aggregation.DBAggregationFunctionFactory;
import org.knime.database.function.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.function.aggregation.DBAggregationFunctionSet;
import org.knime.database.function.aggregation.impl.functions.custom.CustomDBAggregationFunction;
import org.knime.database.util.ExtensionPoints;

/**
 *
 * @author Mor Kalla
 */
public final class DefaultDBAggregationFunctionRegistry implements DBAggregationFunctionRegistry {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBAggregationFunctionRegistry.class);

    /**
     * The name of attribute to create an executable extension.
     */
    private static final String ATTRIBUTE_EXECUTABLE = "factory";

    /**
     * The name of the extension point that is used to read available aggregation functions.
     */
    private static final String EXTENSION_POINT_ID = "org.knime.database.AggregationFunction";

    private static final DBAggregationFunctionRegistry INSTANCE = new DefaultDBAggregationFunctionRegistry();

    /**
     * Gets the singleton {@link DBAggregationFunctionRegistry}.
     *
     * @return the singleton instance of this type.
     */
    public static DBAggregationFunctionRegistry getInstance() {
        return INSTANCE;
    }

    private final Map<DBType, Map<String, DBAggregationFunctionFactory>> m_dbTypeToFactories = new HashMap<>();

    /**
     * Constructor for class DefaultDBAggregationFunctionProvider.
     */
    private DefaultDBAggregationFunctionRegistry() {
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, ATTRIBUTE_EXECUTABLE,
            DBAggregationFunctionFactory.class, this::handleExtension);
        distributeUniversalFunctions();
        addCustomFunction();
    }

    private void handleExtension(final DBAggregationFunctionFactory functionFactory,
        final IConfigurationElement config) {
        registerExtension(functionFactory, DBTypes.parseDBTypesAttribute(config));
    }

    private void registerExtension(final DBAggregationFunctionFactory functionFactory, final Set<DBType> dbTypes) {
        for (final DBType dbType : dbTypes) {
            final DBAggregationFunctionFactory previousFactory = m_dbTypeToFactories
                .computeIfAbsent(dbType, (key) -> new HashMap<>()).put(functionFactory.getId(), functionFactory);
            if (previousFactory != null) {
                LOGGER.warnWithFormat(
                    "Duplicate aggregation function found for id: %s, previous class: %s, new class: %s."
                        + " The latest one would be used.",
                    functionFactory.getId(), previousFactory.getClass().getTypeName(),
                    functionFactory.getClass().getTypeName());
            }
        }
    }

    private void distributeUniversalFunctions() {
        final Set<Map.Entry<String, DBAggregationFunctionFactory>> defaultEntries =
            m_dbTypeToFactories.getOrDefault(DBType.DEFAULT, Collections.emptyMap()).entrySet();
        if (!defaultEntries.isEmpty()) {
            for (final Map.Entry<DBType, Map<String, DBAggregationFunctionFactory>> entry : m_dbTypeToFactories
                .entrySet()) {
                final DBType dbType = entry.getKey();
                if (!DBType.DEFAULT.equals(dbType)) {
                    final Map<String, DBAggregationFunctionFactory> factories = entry.getValue();
                    for (final Map.Entry<String, DBAggregationFunctionFactory> anyEntry : defaultEntries) {
                        factories.putIfAbsent(anyEntry.getKey(), anyEntry.getValue());
                    }
                }
            }
        }
    }

    private void addCustomFunction() {
        final DBAggregationFunctionFactory customFunction = new CustomDBAggregationFunction.Factory();
        for (final Map<String, DBAggregationFunctionFactory> factories : m_dbTypeToFactories.values()) {
            factories.putIfAbsent(customFunction.getId(), customFunction);
        }
    }

    @Override
    public DBAggregationFunctionSet getAggregationFunctions(final DBType dbType) {
        final Map<String, DBAggregationFunctionFactory> factories = Collections.unmodifiableMap(
            m_dbTypeToFactories.getOrDefault(dbType, m_dbTypeToFactories.getOrDefault(DBType.DEFAULT,
                Collections.emptyMap())));
        return new DefaultDBAggregationFunctionSet(factories);
    }
}
