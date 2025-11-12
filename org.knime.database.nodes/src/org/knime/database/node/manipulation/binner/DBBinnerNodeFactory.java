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
 *   Nov 3, 2025 (Paul Baernreuther): created
 */
package org.knime.database.node.manipulation.binner;

import static org.knime.node.impl.description.PortDescription.fixedPort;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.apache.xmlbeans.XmlException;
import org.knime.core.node.NodeDescription;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeView;
import org.knime.core.webui.node.dialog.NodeDialogFactory;
import org.knime.core.webui.node.dialog.NodeDialogManager;
import org.knime.core.webui.node.dialog.SettingsType;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultKaiNodeInterface;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeDialog;
import org.knime.core.webui.node.dialog.kai.KaiNodeInterface;
import org.knime.core.webui.node.dialog.kai.KaiNodeInterfaceFactory;
import org.knime.database.node.manipulation.binning.auto.DBBinnerAutoNodeFactory;
import org.knime.database.node.manipulation.binning.numeric.DBBinnerNumericNodeFactory;
import org.knime.node.impl.description.DefaultNodeDescriptionUtil;
import org.knime.node.impl.description.PortDescription;
import org.xml.sax.SAXException;

/**
 *
 * Deprecating {@link DBBinnerAutoNodeFactory} and {@link DBBinnerNumericNodeFactory} in favor of new node that combines
 * both functionalities.
 *
 * @author Paul Baernreuther
 */
public class DBBinnerNodeFactory extends NodeFactory<DBBinnerNodeModel>
    implements NodeDialogFactory, KaiNodeInterfaceFactory {

    @Override
    public DBBinnerNodeModel createNodeModel() {
        return new DBBinnerNodeModel();
    }

    @Override
    public int getNrNodeViews() {
        return 0;
    }

    @Override
    public NodeView<DBBinnerNodeModel> createNodeView(final int viewIndex, final DBBinnerNodeModel nodeModel) {
        return null;
    }

    @Override
    public boolean hasDialog() {
        return true;
    }

    @Override
    public final DefaultNodeDialog createNodeDialog() {
        return new DefaultNodeDialog(SettingsType.MODEL, DBBinnerNodeParameters.class);
    }

    @Override
    public KaiNodeInterface createKaiNodeInterface() {
        return new DefaultKaiNodeInterface(Map.of(SettingsType.MODEL, DBBinnerNodeParameters.class));
    }

    @Override
    protected final NodeDialogPane createNodeDialogPane() {
        return NodeDialogManager.createLegacyFlowVariableNodeDialog(createNodeDialog());
    }

    private static final String NODE_NAME = "DB Binner";

    private static final String NODE_ICON = "db_binner.png";

    private static final String SHORT_DESCRIPTION = """
            Groups numeric values into labeled bins using automatic or custom-defined intervals.
            """;

    private static final String FULL_DESCRIPTION = """
            Groups numeric columns into discrete intervals, known as bins. This \
            node supports both automatically binning to equal-width intervals and \
            a manual binning method. Each bin is assigned a label based on its position, boundary \
            values, or midpoint. The resulting binned values are output as \
            string-type columns, either replacing the original data or appended \
            alongside it.
            """;

    private static final List<PortDescription> INPUT_PORTS = List.of(fixedPort("DB Data", """
                DB Data to define bins for.
            """));

    private static final List<PortDescription> OUTPUT_PORTS = List.of(fixedPort("Binned DB Data", """
            DB Data with bins defined.
            """), fixedPort("PMML Model", """
            PMML document containing binning parameters.
            """));

    private static final List<String> KEYWORDS = List.of( //
        "database", "db", "Auto Binner", "Numeric Binner" //
    );

    @Override
    protected NodeDescription createNodeDescription() throws SAXException, IOException, XmlException {
        return DefaultNodeDescriptionUtil.createNodeDescription(NODE_NAME, NODE_ICON, INPUT_PORTS, OUTPUT_PORTS,
            SHORT_DESCRIPTION, FULL_DESCRIPTION, List.of(), DBBinnerNodeParameters.class, null, NodeType.Manipulator,
            KEYWORDS, null);
    }

}
