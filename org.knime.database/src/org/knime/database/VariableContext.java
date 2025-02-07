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

package org.knime.database;

import java.util.Collection;
import java.util.Map;

import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.ICredentials;
import org.knime.core.node.workflow.VariableType;

/**
 * Contains methods that allow access to variables during execution.
 *
 * @author Noemi Balassa
 */
public interface VariableContext {
    /**
     * Gets the currently available string compatible input flow variables.
     *
     * @return an unmodifiable mapping of string compatible flow variable identifiers to variable objects.
     * @deprecated uses {@link #getInputFlowVariables(VariableType[])} instead
     */
    @Deprecated
    Map<String, FlowVariable> getInputFlowVariables();

    /**
     * Gets the currently available input flow variables whose {@link VariableType} is equal to any of the
     * arguments.
     *
     * @param types any number of {@link VariableType} singletons; the list of valid types is defined in class
     *            {@link VariableType} (non-API) and may change between versions of KNIME.
     * @return an unmodifiable mapping of flow variable identifiers to variable objects whose {@link VariableType} is
     * equal to any of the arguments.
     * @since 5.3
     */
    Map<String, FlowVariable> getInputFlowVariables(VariableType<?>[] types);

    /**
     * Gets the credentials variable identified by the ID.
     *
     * @param id the identifier of the credentials.
     * @return the credentials identified by {@code id}.
     * @throws IllegalArgumentException if there is are credentials corresponding to {@code id}.
     */
    ICredentials getCredentials(String id);

    /**
     * Gets all the available credentials IDs.
     *
     * @return a collection of the available credentials identifiers.
     */
    Collection<String> getCredentialsIds();
}
