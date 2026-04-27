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
 *   14 Apr 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.common;

import java.util.Optional;

import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.widget.choices.util.InputTableIndexHolder;
import org.knime.node.parameters.widget.message.TextMessage;
import org.knime.node.parameters.widget.message.TextMessage.MessageType;

/**
 * Provides a warning {@link TextMessage} when no live database session is available, either because the input port is
 * not connected, or because the upstream DB Connector node has not been (re-)executed.
 *
 * <p>
 * Subclasses can override {@link #getInputTableIndex()} to select a different input port and
 * {@link #isCheckSessionExists()} to control whether a stale session warning is shown in addition to the missing spec
 * warning.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction") // webui
public class NoLiveDBSessionMessageProvider
    implements StateProvider<Optional<TextMessage.Message>>, InputTableIndexHolder {

    /**
     * @return whether to additionally check if the database session exists (i.e. is not stale), defaults to
     *         {@code true}
     */
    protected boolean isCheckSessionExists() {
        return true;
    }

    @Override
    public void init(final StateProviderInitializer initializer) {
        initializer.computeAfterOpenDialog();
    }

    @Override
    public Optional<TextMessage.Message> computeState(final NodeParametersInput context) {
        final var spec = context.getInPortSpec(getInputTableIndex()).orElse(null);
        // we cannot distinguish the case that there is no input connection (unconnected port)
        // and that the upstream node is not propagating a spec (e.g. because it does not know the output table spec
        // yet)
        if (spec == null) {
            return Optional.of(new TextMessage.Message("Live database connection required",
                "To configure the node, a live database connection is required."
                    + " If the input port is not already connected, connect a DB Table port"
                    + " and execute the upstream nodes to establish a live database connection.",
                MessageType.WARNING));
        }
        if (isCheckSessionExists() && spec instanceof DBDataPortObjectSpec dbSpec && !dbSpec.isSessionExists()) {
            return Optional.of(new TextMessage.Message("No live database session available",
                "The connected database session is not available. Re-execute the upstream DB connector.",
                MessageType.WARNING));
        }
        return Optional.empty();
    }
}
