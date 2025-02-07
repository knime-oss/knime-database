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
