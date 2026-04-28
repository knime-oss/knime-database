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

package org.knime.database.node.manipulation.pivot;

import java.io.IOException;
import java.util.List;

import org.apache.xmlbeans.XmlException;
import org.knime.core.node.NodeDescription;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeView;
import org.knime.core.webui.node.dialog.NodeDialog;
import org.knime.core.webui.node.dialog.NodeDialogFactory;
import org.knime.core.webui.node.dialog.NodeDialogManager;
import org.knime.core.webui.node.dialog.SettingsType;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeDialog;
import org.knime.node.impl.description.DefaultNodeDescriptionUtil;
import org.knime.node.impl.description.PortDescription;
import org.xml.sax.SAXException;

/**
 * Factory class for the database pivot node.
 *
 * @author Mor Kalla
 * @author Paul Baernreuther, KNIME GmbH, Germany
 */
@SuppressWarnings("restriction")
public final class DBPivotNodeFactory extends NodeFactory<DBPivotNodeModel> implements NodeDialogFactory {

    private static final String SYSPROP_KEY = "org.knime.database.node.manipulation.pivot.dialog";

    private static final boolean SYSPROP_WEBUI_DIALOG_AP = "js".equals(System.getProperty(SYSPROP_KEY));

    private static final boolean SYSPROP_HEADLESS = Boolean.getBoolean("java.awt.headless");

    private static final boolean HAS_WEBUI_DIALOG = SYSPROP_HEADLESS || SYSPROP_WEBUI_DIALOG_AP;

    @Override
    public DBPivotNodeModel createNodeModel() {
        return new DBPivotNodeModel();
    }

    @Override
    public int getNrNodeViews() {
        return 0;
    }

    @Override
    public NodeView<DBPivotNodeModel> createNodeView(final int viewIndex, final DBPivotNodeModel nodeModel) {
        return null;
    }

    @Override
    public boolean hasDialog() {
        return true;
    }

    /**
     * {@inheritDoc}
     *
     * @deprecated
     */
    @Override
    @Deprecated(since = "5.12")
    public NodeDialogPane createNodeDialogPane() {
        if (HAS_WEBUI_DIALOG) {
            return NodeDialogManager.createLegacyFlowVariableNodeDialog(createNodeDialog());
        }
        return new DBPivotNodeDialog();
    }

    @Override
    protected NodeDescription createNodeDescription() throws SAXException, IOException, XmlException {
        if (!HAS_WEBUI_DIALOG) {
            return super.createNodeDescription();
        }
        return DefaultNodeDescriptionUtil.createNodeDescription(
            "DB Pivot", "db_pivot-icon.png",
            List.of(PortDescription.fixedPort("DB Data", "DB Data to apply pivoting.")),
            List.of(PortDescription.fixedPort("Pivoted DB Data", "DB Data with pivoted rows.")),
            "The DB Pivot node allows to pivot and group the input DB Data table by the selected columns"
                + " for pivoting and grouping; enhanced by column aggregations.",
            """
            <p>
            This node pivots the input DB Data table using the selected columns for grouping and pivoting.
            The group columns will result into unique rows, whereby the pivot values turned into columns for
            each unique set of column combinations together with each aggregation method.
            </p>
            """,
            /*external resources*/List.of(),
            DBPivotNodeParameters.class,
            /*view descriptions*/List.of(),
            NodeType.Manipulator,
            List.of("database", "db"),
            /*since version -> existing node*/null
        );
    }

    /**
     * {@inheritDoc}
     *
     * @since 5.12
     */
    @Override
    public boolean hasNodeDialog() {
        return HAS_WEBUI_DIALOG;
    }

    @Override
    public boolean hasKaiNodeInterface() {
        return false;
    }

    @Override
    public NodeDialog createNodeDialog() {
        return new DefaultNodeDialog(SettingsType.MODEL, DBPivotNodeParameters.class);
    }
}
