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

package org.knime.database.agent;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.knime.database.attribute.AttributeCollection;

/**
 * Abstract {@link DBAgentFactory} that allows the simple registration of creator functions and attribute definitions
 * for the agent types it can produce.
 *
 * @author Noemi Balassa
 */
public abstract class AbstractDBAgentFactory implements DBAgentFactory {
    /**
     * Specialized function that accepts a {@link DBAgentFactoryParameters} argument and produces an object that
     * implements the argument's interface.
     *
     * @param <T> the interface type of an agent.
     * @author Noemi Balassa
     */
    @FunctionalInterface
    public interface AgentCreatorFunction<T> extends Function<DBAgentFactoryParameters<T>, T> {
        // Nothing in addition to the specialized method.
    }

    private final Map<Class<?>, AttributeCollection> m_attributes = new HashMap<>();

    private final Map<Class<?>, AgentCreatorFunction<?>> m_creators = new HashMap<>();

    /**
     * Constructs an {@link AbstractDBAgentFactory}.
     */
    protected AbstractDBAgentFactory() {
        // No initial mapping.
    }

    @Override
    @SuppressWarnings("unchecked") // If only put was used then the cast must succeed.
    public <T> T createAgent(final DBAgentFactoryParameters<T> parameters) {
        final AgentCreatorFunction<?> creator = m_creators.get(parameters.getAgentType());
        if (creator == null) {
            throw new IllegalArgumentException("The factory does not produce instances of the requested type: "
                + parameters.getAgentType().getTypeName());
        }
        return ((AgentCreatorFunction<T>)creator).apply(parameters);
    }

    @Override
    public AttributeCollection getAttributes(final Class<?> agentType) {
        return m_attributes.getOrDefault(agentType, AttributeCollection.empty());
    }

    /**
     * Associates a type with a {@linkplain AgentCreatorFunction creator function} that can produce objects of that
     * type.
     *
     * @param <T> the interface type of an agent.
     * @param type the {@link Class} object representing the agent interface type.
     * @param creator the function that can create instances of {@code T}.
     * @return {@code null} if no association existed previously for {@code type}, otherwise the previously associated
     *         {@link AgentCreatorFunction}.
     */
    @SuppressWarnings("unchecked") // When only this method is used then the cast must not fail.
    protected <T> AgentCreatorFunction<T> putCreator(final Class<T> type, final AgentCreatorFunction<T> creator) {
        if (!Objects.requireNonNull(type, "type").isInterface()) {
            throw new IllegalArgumentException("type must be an interface.");
        }
        return (AgentCreatorFunction<T>)m_creators.put(type, Objects.requireNonNull(creator, "creator"));
    }

    /**
     * Associates a type with a {@linkplain AttributeCollection collection of attribute definitions}.
     *
     * @param type the {@link Class} object representing the agent interface type.
     * @param attributes the {@linkplain AttributeCollection attribute definitions}.
     * @return {@code null} if no association existed previously for {@code type}, otherwise the previously associated
     *         {@linkplain AttributeCollection attribute definitions}.
     */
    protected AttributeCollection putAttributes(final Class<?> type, final AttributeCollection attributes) {
        if (!Objects.requireNonNull(type, "type").isInterface()) {
            throw new IllegalArgumentException("type must be an interface.");
        }
        return m_attributes.put(type, Objects.requireNonNull(attributes, "attributes"));
    }
}
