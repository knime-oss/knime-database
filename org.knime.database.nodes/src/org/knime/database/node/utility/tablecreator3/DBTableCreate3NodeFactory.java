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
 *   Jul 10, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.utility.tablecreator3;

import java.io.IOException;
import java.util.Optional;

import org.apache.xmlbeans.XmlException;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ConfigurableNodeFactory;
import org.knime.core.node.NodeDescription;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeView;
import org.knime.core.node.context.NodeCreationConfiguration;
import org.knime.core.webui.node.dialog.NodeDialog;
import org.knime.core.webui.node.dialog.NodeDialogFactory;
import org.knime.core.webui.node.dialog.NodeDialogManager;
import org.knime.core.webui.node.dialog.SettingsType;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeDialog;
import org.knime.core.webui.node.impl.WebUINodeConfiguration;
import org.knime.core.webui.node.impl.WebUINodeFactory;
import org.knime.database.port.DBSessionPortObject;
import org.xml.sax.SAXException;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings({"restriction", "deprecation"})
public class DBTableCreate3NodeFactory extends ConfigurableNodeFactory<DBTableCreate3NodeModel>
    implements NodeDialogFactory {

    private static final WebUINodeConfiguration CONFIGURATION = WebUINodeConfiguration.builder() //
        .name("DB Table Structure Creator") //
        .icon("db_table_creator.png") //
        .shortDescription(
            "Inserts rows in the database based on the values of the selected columns from the KNIME input table.") //
        .fullDescription("""
                <a href="https://en.wikipedia.org/wiki/Insert_(SQL)">Inserts</a> data rows into the selected \
                database table based on the values from the selected KNIME input table columns. All selected \
                column names need to exactly match the column names within the database table. The column order \
                of the KNIME table and the database table do not need to match.
                """) //
        .modelSettingsClass(DBTableCreate3NodeParameters.class) //
        .nodeType(NodeType.Source) //
        .addInputTable("KNIME Data Table", "KNIME data table with the data rows to be inserted into the database.",
            true)
        .addInputPort("DB Input", DBSessionPortObject.TYPE, "DB Connection to connect to the database.")
        .addOutputTable("KNIME Data Table", """
                Input KNIME data table with additional columns providing the number of affected rows in the \
                database and warnings, if checked in the dialog.
                """, true) //
        .addOutputPort("DB Output", DBSessionPortObject.TYPE,
            "Input DB Connection that can be changed to DB Data referencing the selected database table.") //
        .keywords("database", "db", "create", "table") //
        .build();

    @Override
    public NodeDialog createNodeDialog() {
        return new DefaultNodeDialog(SettingsType.MODEL, DBTableCreate3NodeParameters.class);
    }

    @Override
    protected NodeDescription createNodeDescription() throws SAXException, IOException, XmlException {
        return WebUINodeFactory.createNodeDescription(CONFIGURATION);
    }

    @Override
    protected Optional<PortsConfigurationBuilder> createPortsConfigBuilder() {
        final var b = new PortsConfigurationBuilder();
        b.addOptionalPortGroup("KNIME Data Table", BufferedDataTable.TYPE);
        b.addFixedInputPortGroup("DB Input", DBSessionPortObject.TYPE);
        b.addFixedOutputPortGroup("DB Output", DBSessionPortObject.TYPE);
        return Optional.of(b);
    }

    @Override
    protected DBTableCreate3NodeModel createNodeModel(final NodeCreationConfiguration creationConfig) {
        return new DBTableCreate3NodeModel(creationConfig.getPortConfig().orElseThrow());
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
    public NodeView<DBTableCreate3NodeModel> createNodeView(final int viewIndex,
        final DBTableCreate3NodeModel nodeModel) {
        return null;
    }

    @Override
    protected boolean hasDialog() {
        return true;
    }
}
