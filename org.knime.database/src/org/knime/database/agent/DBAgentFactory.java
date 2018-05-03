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
 *   Oct 11, 2017 (Viktor_Buria): created
 */
package org.knime.database.agent;

import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;

/**
 * Factory that produces agent instances.
 *
 * @author Viktor Buria, KNIME
 */
public interface DBAgentFactory {
    /**
     * Produces a new agent instance.
     *
     * @param <T> the interface type of the agent to be created.
     * @param parameters the {@link DBAgentFactoryParameters} controlling the production.
     * @return an agent instance of type {@code T}.
     */
    <T> T createAgent(DBAgentFactoryParameters<T> parameters);

    /**
     * Gets the {@linkplain Attribute attribute} definitions of the agent of the argument type.
     *
     * @param agentType the type of the agent whose attribute definitions to get.
     * @return an {@link AttributeCollection} with the {@linkplain Attribute attributes} of the agent of type
     *         {@code agentType}. The returned attribute definition collection is empty if the agent has no attributes,
     *         or this factory cannot find any attributes for the agent.
     */
    default AttributeCollection getAttributes(final Class<?> agentType) {
        return AttributeCollection.empty();
    }
}
