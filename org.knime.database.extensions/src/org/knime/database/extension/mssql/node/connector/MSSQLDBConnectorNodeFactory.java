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

package org.knime.database.extension.mssql.node.connector;

import java.util.Optional;

import org.knime.core.node.ConfigurableNodeFactory;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeView;
import org.knime.core.node.context.NodeCreationConfiguration;
import org.knime.credentials.base.CredentialPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.ext.microsoft.authentication.port.MicrosoftCredentialPortObject;

/**
 * A node factory for the <em>Microsoft SQL Server connector node</em>.
 *
 * @author Viktor Buria
 */
public class MSSQLDBConnectorNodeFactory extends ConfigurableNodeFactory<MSSQLDBConnectorNodeModel> {

    private static final String INPUT_AUTH_PORT_GRP_NAME = "Microsoft Authentication";

    @Override
    @Deprecated
    public MSSQLDBConnectorNodeModel createNodeModel() {
        return new MSSQLDBConnectorNodeModel();
    }

    /**
     * Creates and returns a new node dialog pane, if {@link #hasDialog()} returns <code>true</code>.
     *
     * @param creationConfig the node creation configuration
     * @return a new {@link NodeModel}
     * @since 4.5
     */
    @Override
    public MSSQLDBConnectorNodeModel createNodeModel(final NodeCreationConfiguration creationConfig) {
        return new MSSQLDBConnectorNodeModel(creationConfig.getPortConfig().orElseThrow());
    }

    @Override
    protected int getNrNodeViews() {
        return 0;
    }

    @Override
    public NodeView<MSSQLDBConnectorNodeModel> createNodeView(final int viewIndex,
        final MSSQLDBConnectorNodeModel nodeModel) {
        return null;
    }

    @Override
    protected boolean hasDialog() {
        return true;
    }

    @Override
    protected NodeDialogPane createNodeDialogPane(final NodeCreationConfiguration creationConfig) {
        return new MSSQLDBConnectorNodeDialog(creationConfig.getPortConfig().orElseThrow());
    }

    @Override
    protected Optional<PortsConfigurationBuilder> createPortsConfigBuilder() {
        final PortsConfigurationBuilder builder = new PortsConfigurationBuilder();
        builder.addOptionalInputPortGroup(INPUT_AUTH_PORT_GRP_NAME, CredentialPortObject.TYPE,
            MicrosoftCredentialPortObject.TYPE);
        builder.addFixedOutputPortGroup("DB Output", DBSessionPortObject.TYPE);
        return Optional.of(builder);
    }
}
