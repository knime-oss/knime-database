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
 *   Jan 23, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.manipulation.concatenate;

import java.io.IOException;
import java.util.Optional;

import org.apache.xmlbeans.XmlException;
import org.knime.core.node.ConfigurableNodeFactory;
import org.knime.core.node.NodeDescription;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeView;
import org.knime.core.node.context.NodeCreationConfiguration;
import org.knime.core.node.port.PortType;
import org.knime.core.webui.node.dialog.NodeDialog;
import org.knime.core.webui.node.dialog.NodeDialogFactory;
import org.knime.core.webui.node.dialog.NodeDialogManager;
import org.knime.core.webui.node.dialog.SettingsType;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeDialog;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeFactory;
import org.knime.database.port.DBDataPortObject;
import org.xml.sax.SAXException;

/**
 * WebUI node factory for the "DB Concatenate" node.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DBConcatenateNodeFactory extends ConfigurableNodeFactory<DBConcatenateNodeModel>
    implements NodeDialogFactory {

    static final String PORT_GROUP = "input";

    private static final WebUINodeConfiguration CONFIGURATION = WebUINodeConfiguration.builder() //
        .name("DB Concatenate") //
        .icon("db_concatenate-icon.png") //
        .shortDescription("Concatenates two database tables.") //
        .fullDescription("""
                This node concatenates two or more database tables. The table at inport 0 is given as the first \
                input table (top input port), the table at inport 1 is the second table, resp. Columns with equal \
                names are concatenated (if the column types differ the column type is the common base type of both \
                input column types). If one input table contains column names that the other table does not, the \
                columns can either be filled with missing values or filtered out, i.e. they will not be in the \
                output table.
                """) //
        .modelSettingsClass(DBConcatenateNodeSettings.class) //
        .nodeType(NodeType.Manipulator) //
        .addInputPort("First DB Data to concatenate", DBDataPortObject.TYPE, "First DB Data Table to concatenate.",
            false) //
        .addInputPort("Second DB Data to concatenate", DBDataPortObject.TYPE, "Second DB Data Table to concatenate.",
            false) //
        .addInputPort("input", DBDataPortObject.TYPE, "Additional DB Data Tables to concatenate.", true) //
        .addOutputPort("Concatenated DB Data", DBDataPortObject.TYPE, "Concatenated DB Data tables.", false) //
        .keywords("database", "table", "concat", "row", "column", "duplicate", "union", "intersect") //
        .build();

    @Override
    protected NodeDescription createNodeDescription() throws SAXException, IOException, XmlException {
        return WebUINodeFactory.createNodeDescription(CONFIGURATION);
    }

    @Override
    public NodeDialog createNodeDialog() {
        return new DefaultNodeDialog(SettingsType.MODEL, DBConcatenateNodeSettings.class);
    }

    @Override
    protected Optional<PortsConfigurationBuilder> createPortsConfigBuilder() {
        final var b = new PortsConfigurationBuilder();
        b.addExtendableInputPortGroup("input",
            new PortType[]{DBDataPortObject.TYPE, DBDataPortObject.TYPE}, DBDataPortObject.TYPE);
        b.addFixedOutputPortGroup("Concatenated DB Data", DBDataPortObject.TYPE);
        return Optional.of(b);
    }

    @Override
    protected DBConcatenateNodeModel createNodeModel(final NodeCreationConfiguration creationConfig) {
        final var config = creationConfig.getPortConfig().orElseThrow();
        return new DBConcatenateNodeModel(config);
    }

    @Override
    protected NodeDialogPane createNodeDialogPane(final NodeCreationConfiguration creationConfig) {
        return NodeDialogManager.createLegacyFlowVariableNodeDialog(createNodeDialog());
    }

    @Override
    protected int getNrNodeViews() {
        return 0;
    }

    @Override
    public NodeView<DBConcatenateNodeModel> createNodeView(final int viewIndex,
        final DBConcatenateNodeModel nodeModel) {
        return null;
    }

    @Override
    protected boolean hasDialog() {
        return true;
    }

}
