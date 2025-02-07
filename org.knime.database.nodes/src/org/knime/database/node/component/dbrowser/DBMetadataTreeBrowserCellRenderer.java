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

package org.knime.database.node.component.dbrowser;

import java.awt.Component;
import java.sql.SQLType;
import java.util.Arrays;

import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.database.model.DBCatalog;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBObject;
import org.knime.database.model.DBSchema;
import org.knime.database.model.DBTable;
import org.knime.database.model.DBView;
import org.knime.database.node.component.dbrowser.filter.selected.SelectedElementFilter;
import org.knime.database.node.component.sqleditor.DBDataTypeMappingConfigurationSupplier;
import org.knime.datatype.mapping.ExternalDataColumnSpec;
import org.knime.datatype.mapping.ExternalDataTableSpec;

/**
 * Tree Cell renderer for metadata browser component.
 *
 * @author Mor_Kalla
 */
public class DBMetadataTreeBrowserCellRenderer extends DefaultTreeCellRenderer {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBMetadataTreeBrowserCellRenderer.class);

    private static final long serialVersionUID = 2873103713192152036L;

    private static final ImageIcon ICON_TABLE =
        new ImageIcon(DBMetadataTreeBrowserCellRenderer.class.getResource("icons/table.png"));

    private static final ImageIcon ICON_VIEW =
        new ImageIcon(DBMetadataTreeBrowserCellRenderer.class.getResource("icons/view.png"));

    private static final ImageIcon ICON_SCHEMA =
        new ImageIcon(DBMetadataTreeBrowserCellRenderer.class.getResource("icons/schema.png"));

    private static final ImageIcon ICON_CATALOG =
        new ImageIcon(DBMetadataTreeBrowserCellRenderer.class.getResource("icons/catalog.png"));

    private SelectedElementFilter m_selectedElementFilter;

    private DBDataTypeMappingConfigurationSupplier m_externalToKnimeSupplier;

    /**
     * Constructor for class DBMetadataTreeBrowserCellRenderer.
     *
     * @param selectedElementFilter the {@link SelectedElementFilter} for the component
     */
    public DBMetadataTreeBrowserCellRenderer(final SelectedElementFilter selectedElementFilter) {
        m_selectedElementFilter = selectedElementFilter;
    }

    /**
     * Sets the external to KNIME mapping configuration supplier.
     *
     * @param externalToKnimeSupplier the configuration supplier that contains the data type mapping rules
     */
    public void setDataTypeMapping(final DBDataTypeMappingConfigurationSupplier externalToKnimeSupplier) {
        m_externalToKnimeSupplier = externalToKnimeSupplier;
    }

    @Override
    public Component getTreeCellRendererComponent(final JTree tree, final Object value, final boolean sel,
        final boolean expanded, final boolean leaf, final int row, final boolean hasfocus) {

        final DefaultMutableTreeNode node = (DefaultMutableTreeNode)value;
        final String text;
        final Object userObject = node.getUserObject();
        if (userObject instanceof DBColumn && ((DBColumn)userObject).getAlias().isPresent()) {
            //render column alias in italic to give visual hint
            text = "<i>" + ((DBColumn)userObject).getAlias().get() + "</i>";
        } else {
            text = value.toString();
        }

        final StringBuilder html = new StringBuilder("<html>");
        if (userObject instanceof DBObject) {
            final DBObject nodeObject = (DBObject)userObject;
            if (m_selectedElementFilter.filter(nodeObject)) {
                html.append("<b>" + text + "</b>");
            } else {
                html.append(text);
            }
        } else {
            html.append(text);
        }
        html.append("</html>");

        final Component result =
            super.getTreeCellRendererComponent(tree, html.toString(), sel, expanded, leaf, row, hasfocus);

        setAdditionalData(userObject);
        return result;
    }

    /**
     *
     * @param obj the user object that should be updated
     */
    private void setAdditionalData(final Object obj) {
        Icon nodeIcon = null;
        String tooltip = "";

        if (obj instanceof DBObject) {
            final DBObject nodeObject = (DBObject)obj;
            if (nodeObject instanceof DBCatalog) {
                nodeIcon = ICON_CATALOG;
            } else if (nodeObject instanceof DBSchema) {
                nodeIcon = ICON_SCHEMA;
            } else if (nodeObject instanceof DBTable) {
                nodeIcon = ICON_TABLE;
            } else if (nodeObject instanceof DBView) {
                nodeIcon = ICON_VIEW;
            } else if (nodeObject instanceof DBColumn) {
                final DBColumn dbCol = (DBColumn)nodeObject;
                final SQLType sqlType = dbCol.getColumnType();
                final String columnName;
                if (dbCol.getAlias().isPresent()) {
                    columnName = dbCol.getAlias().get();
                    tooltip = sqlType.getName() + " original name: " + dbCol.getName();
                } else {
                    columnName = dbCol.getName();
                    tooltip = sqlType.getName();
                }

                final ExternalDataColumnSpec<SQLType> columnSpec =
                    new ExternalDataColumnSpec<>(columnName, sqlType);

                final ExternalDataTableSpec<SQLType> dataTableSpec =
                    new ExternalDataTableSpec<>(Arrays.asList(columnSpec));

                DataType dataType = DataType.getType(DataCell.class);
                if (m_externalToKnimeSupplier != null) {
                    try {
                        final ProductionPath[] productionPath =
                            m_externalToKnimeSupplier.get().getProductionPathsFor(dataTableSpec);
                        if (productionPath != null && productionPath.length > 0) {
                            dataType = productionPath[0].getConverterFactory().getDestinationType();
                        }
                    } catch (InvalidSettingsException e) {
                        LOGGER.warn(e.getMessage(), e);
                    }
                }
                if (dataType != null) {
                    nodeIcon = dataType.getIcon();
                }
            }
        } else if (obj instanceof ErrorTreeNode) {
            tooltip = ((ErrorTreeNode)obj).getTooltipMessage();
        }

        addTooltip(tooltip);
        addNodeIcon(nodeIcon);

    }

    private void addNodeIcon(final Icon icon) {
        if (icon != null) {
            setIcon(icon);
        }
    }

    private void addTooltip(final String tooltip) {
        if (!StringUtils.isEmpty(tooltip)) {
            setToolTipText(tooltip);
        }
    }

}
