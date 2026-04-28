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

package org.knime.database.node.manipulation.groupby;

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
 * Factory class for the database group by node.
 *
 * @author Mor Kalla
 */
@SuppressWarnings("restriction") // pending API
public final class DBGroupByNodeFactory extends NodeFactory<DBGroupByNodeModel> implements NodeDialogFactory {

    private static final String SYSPROP_KEY = "org.knime.database.node.manipulation.groupby.dialog";

    /**
     * Feature flag for webUI configuration dialogs in local AP.
     */
    private static final boolean SYSPROP_WEBUI_DIALOG_AP = "js".equals(System.getProperty(SYSPROP_KEY));

    /**
     * If we are headless and a dialog is required (i.e. remote workflow editing), we enforce webUI dialogs.
     */
    private static final boolean SYSPROP_HEADLESS = Boolean.getBoolean("java.awt.headless");

    private static final boolean HAS_WEBUI_DIALOG = SYSPROP_HEADLESS || SYSPROP_WEBUI_DIALOG_AP;

    @Override
    public DBGroupByNodeModel createNodeModel() {
        return new DBGroupByNodeModel();
    }

    @Override
    public int getNrNodeViews() {
        return 0;
    }

    @Override
    public NodeView<DBGroupByNodeModel> createNodeView(final int viewIndex, final DBGroupByNodeModel nodeModel) {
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
    @Deprecated(since = "5.11")
    public NodeDialogPane createNodeDialogPane() {
        if (HAS_WEBUI_DIALOG) {
            return NodeDialogManager.createLegacyFlowVariableNodeDialog(createNodeDialog());
        }
        return new DBGroupByNodeDialog();
    }

    @Override
    protected NodeDescription createNodeDescription() throws SAXException, IOException, XmlException {
        if (!HAS_WEBUI_DIALOG) {
            return super.createNodeDescription();
        }
        return DefaultNodeDescriptionUtil.createNodeDescription(
            "DB GroupBy", "db_group.png",
            List.of(PortDescription.fixedPort("DB Data", "DB Data to apply group by.")),
            List.of(PortDescription.fixedPort("Grouped DB Data", "DB Data with grouped rows.")),
            "The DB GroupBy node allows to group by the selected columns and output aggregated data to the generated "
            + "groups.",
            """
            <p>
            The DB GroupBy node allows rows to be grouped by the selected columns from the input DB Data connection.
            An <i>SQL GROUP BY</i> clause is interactively created by selecting the columns to group
            by and the columns to aggregate.
           </p>
           <p>
           The columns to aggregate can be either defined by selecting the columns directly,
           by name based on a search pattern or based on the data type. Input columns are handled in
           this order and only considered once e.g. columns that are added directly in the
           "Manual Aggregation" section are ignored even if their name matches a search pattern in the
           "Pattern Based Aggregation" section or their type matches a defined type in the
           "Type Based Aggregation" section. The same holds for columns that are added based on a search pattern.
           They are ignored even if they match a criterion that has been defined in the "Type Based Aggregation"
           section.
           </p>
           <p>
            In the "Pattern Based Aggregation" section you can assign aggregation methods to columns based on a
            search pattern. The pattern can be either a string with wildcards or a
            <a href="https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/regex/Pattern.html#sum">
            regular expression</a>. Columns where the name matches the pattern but where the data type is not compatible
            with the selected aggregation method are ignored. Only columns that have not been selected as group column
            or that have not been selected as aggregation column in the "Manual Aggregation" section are considered.
           </p>
           <p>
            The "Type Based Aggregation" section allows to select an aggregation method for all columns of a certain
            data type e.g. to compute the mean for all decimal columns (DoubleCell). Only columns that have not
            been handled by the other sections e.g. group, column based and pattern based are considered.
            The data type list to choose from contains the types of the input table and all registered data types.
           </p>
            """,
            /*external resources*/List.of(),
            DBGroupByNodeParameters.class,
            /*view descriptions*/List.of(),
            NodeType.Manipulator,
            List.of("database", "db"),
            /*since version -> existing node*/null
            );
    }

    /**
     * {@inheritDoc}
     *
     * @since 5.11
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
        return new DefaultNodeDialog(SettingsType.MODEL, DBGroupByNodeParameters.class);
    }
}
