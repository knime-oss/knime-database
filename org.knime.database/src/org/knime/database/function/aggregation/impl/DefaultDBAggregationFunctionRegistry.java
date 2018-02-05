/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.function.aggregation.impl;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.eclipse.core.runtime.IConfigurationElement;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.DBAggregationFunctionFactory;
import org.knime.database.function.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.function.aggregation.DBAggregationFunctionSet;
import org.knime.database.function.aggregation.impl.functions.custom.CustomDBAggregationFunction;
import org.knime.database.util.EclipseExtensionUtils;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
public final class DefaultDBAggregationFunctionRegistry implements DBAggregationFunctionRegistry {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBAggregationFunctionRegistry.class);

    /**
     * The name of attribute to create an executable extension.
     */
    private static final String ATTRIBUTE_EXECUTABLE = "factory";

    /**
     * The name of attribute to provide a comma separated list of supported DBTypes
     */
    private static final String ATTRIBUTE_DB_TYPES = "dbTypes";

    /**
     * The name of the extension point that is used to read available aggregation functions.
     */
    private static final String EXTENSION_POINT_ID = "org.knime.database.DBAggregationFunctionLocator";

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
     *
     * @param dbType
     */
    private DefaultDBAggregationFunctionRegistry() {
        EclipseExtensionUtils.loadExecutableExtensionsBy(EXTENSION_POINT_ID, ATTRIBUTE_EXECUTABLE,
            DBAggregationFunctionFactory.class, this::handleExtension);
        distributeUniversalFunctions();
        addCustomFunction();
    }

    private void handleExtension(final DBAggregationFunctionFactory functionFactory,
        final IConfigurationElement config) {
        registerExtension(functionFactory, DBType.parseDBTypesString(config.getAttribute(ATTRIBUTE_DB_TYPES)));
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
        final Set<Map.Entry<String, DBAggregationFunctionFactory>> anyEntries =
            m_dbTypeToFactories.getOrDefault(DBType.ANY, Collections.emptyMap()).entrySet();
        if (!anyEntries.isEmpty()) {

            for (final Map.Entry<DBType, Map<String, DBAggregationFunctionFactory>> entry : m_dbTypeToFactories
                .entrySet()) {
                final DBType dbType = entry.getKey();
                if (!DBType.ANY.equals(dbType)) {

                    final Map<String, DBAggregationFunctionFactory> factories = entry.getValue();
                    for (final Map.Entry<String, DBAggregationFunctionFactory> anyEntry : anyEntries) {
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

    /**
     * {@inheritDoc}
     */
    @Override
    public DBAggregationFunctionSet getAggregationFunctions(final DBType dbType) {
        final Map<String, DBAggregationFunctionFactory> factories = m_dbTypeToFactories.getOrDefault(dbType,
            m_dbTypeToFactories.getOrDefault(DBType.ANY, Collections.emptyMap()));
        final Map<String, DBAggregationFunction> functionMap = new HashMap<>(factories.size());
        for (DBAggregationFunctionFactory factory : factories.values()) {
            functionMap.put(factory.getId(), factory.createInstance());
        }
        return new DefaultDBAggregationFunctionSet(functionMap);
    }
}
