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
 *   Feb 15, 2017 (adewi): created
 */
package org.knime.database.node.component.dbrowser;

import java.awt.BorderLayout;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.ToolTipManager;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;

import org.knime.core.data.DataType;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.util.SwingWorkerWithContext;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBObject;
import org.knime.database.model.DBSchema;
import org.knime.database.node.component.dbrowser.filter.search.EmptyNodeFilter;
import org.knime.database.node.component.dbrowser.filter.search.FilteredDBMetadata;
import org.knime.database.node.component.dbrowser.filter.search.SearchFilter;
import org.knime.database.node.component.dbrowser.filter.search.TableSearchFilter;
import org.knime.database.node.component.dbrowser.filter.selected.SelectedElementFilter;
import org.knime.database.node.component.dbrowser.filter.selection.SelectionFilter;
import org.knime.database.node.util.DoubleOrSingleClickMouseAdapter;

/**
 * The metadata tree browser. This panel contains the metadata tree browser and a refresh button to refresh the content
 * of the tree.
 *
 * @author Andisa Dewi, KNIME.com, Berlin, Germany
 */
public class DBMetadataTreeBrowserPanel extends JPanel {

    private static final boolean ALLOWS_CHILDREN = false;

    private static final long serialVersionUID = 1;

    private static final DBObject LABEL_SCHEMA = createDBObject("SCHEMA");

    private static final DBObject LABEL_TABLE = createDBObject("TABLE");

    private static final DBObject LABEL_VIEW = createDBObject("VIEW");

    private static final DBObject LABEL_UNKNOWN = createDBObject("UNKNOWN");

    private final Map<SQLType, DataType> m_dataTypeMapping = new HashMap<>();

    private final JTree m_tree;

    private final DefaultMutableTreeNode m_root = new DefaultMutableTreeNode(createDBObject("ROOT"));

    private final DBMetadataProvider m_dbmetaProvider;

    private final JTextArea m_infoMessage = initializeInfoMessage();

    private final JScrollPane m_scrollPane = new JScrollPane();

    private final JButton m_refresh = new JButton("Refresh");

    private final SelectionFilter m_selectionFilter;

    private SwingWorker<Void, Void> m_refreshWorker;

    private SwingWorker<Void, Void> m_columnFetchingWorker;

    private SelectedElementFilter m_selectedElementFilter;

    private final ExecutionMonitor m_executionMonitor;

    private final DBTypeConverterRegistry m_dbTypeConverterRegistry;

    final DBMetadataTreeBrowserDialog m_parentDialog;

    /**
     * Create a DB object for the labels in the tree, e.g the nodes called "SCHEMA", "TABLE", etc.
     *
     * @return the DB object containing the label
     */
    private static DBObject createDBObject(final String name) {
        return new DBObject() {

            @Override
            public String getName() {
                return name;
            }

            @Override
            public String toString() {
                return getName();
            }
        };
    }

    /**
     * Constructor for the metadata tree browser.
     *
     * @param executionMonitor from node
     * @param metadataProvider the metadata provider
     * @param selectionFilter the selection filter
     * @param selectedElementFilter the selected element filter
     * @param dbTypeConverterRegistry from database session data
     * @param parentDialog the dialog that holds the panel
     */
    public DBMetadataTreeBrowserPanel(final ExecutionMonitor executionMonitor,
        final DBMetadataProvider metadataProvider, final SelectionFilter selectionFilter,
        final SelectedElementFilter selectedElementFilter, final DBTypeConverterRegistry dbTypeConverterRegistry,
        final DBMetadataTreeBrowserDialog parentDialog) {

        super(new BorderLayout());
        m_selectionFilter = selectionFilter;
        m_selectedElementFilter = selectedElementFilter;
        m_dbmetaProvider = metadataProvider;
        m_executionMonitor = executionMonitor;
        m_dbTypeConverterRegistry = dbTypeConverterRegistry;
        m_parentDialog = parentDialog;

        m_tree = createTree();

        if (m_dbmetaProvider.getMetadata().isPresent()) {
            m_scrollPane.setViewportView(m_tree);
            updateTreeFilter(null);
        } else {
            m_infoMessage.setBackground(m_tree.getBackground());
            m_scrollPane.setViewportView(m_infoMessage);
            fetchMetadata();
        }

        m_refresh.addActionListener(e -> fetchMetadata());

        super.add(m_scrollPane, BorderLayout.CENTER);
        super.add(m_refresh, BorderLayout.SOUTH);

        super.setVisible(true);
    }

    private JTree createTree() {
        JTree tree = new JTree(m_root);
        ToolTipManager.sharedInstance().registerComponent(tree);
        tree.setRootVisible(false);
        tree.setToggleClickCount(0);
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.setCellRenderer(new DBMetaDataTreeBrowserCellRenderer(m_selectedElementFilter, m_dataTypeMapping));

        tree.addMouseListener(
            new DoubleOrSingleClickMouseAdapter(this::isOverNode, this::doubleClick, this::singleClick));

        return tree;
    }

    /**
     * make sure the tree is updated after error or cancellation
     */
    public void switchToTreeUI() {
        m_scrollPane.setViewportView(m_tree);
        updateTreeFilter(null);
    }

    private boolean isOverNode(final MouseEvent e) {
        int nodeIndex = m_tree.getRowForLocation(e.getX(), e.getY());
        return nodeIndex != -1;
    }

    private void singleClick() {
        final DefaultMutableTreeNode node = (DefaultMutableTreeNode)m_tree.getLastSelectedPathComponent();

        if (isColumnFetchingNeeded(node)) {
            lazyLoadColumns(node);
        } else {
            toogleNode(node);
        }
    }

    private void toogleNode(final DefaultMutableTreeNode node) {
        TreePath treePath = new TreePath(node.getPath());
        if (m_tree.isExpanded(treePath)) {
            m_tree.collapsePath(treePath);
        } else {
            m_tree.expandPath(treePath);
        }
    }

    private boolean isColumnFetchingNeeded(final DefaultMutableTreeNode node) {
        return node.getChildCount() == 0 && node.getUserObject() instanceof DBColumnContainer;
    }

    private void lazyLoadColumns(final DefaultMutableTreeNode node) {

        DefaultMutableTreeNode infoNode = new DefaultMutableTreeNode("Fetching columns...", ALLOWS_CHILDREN);
        node.add(infoNode);
        m_tree.expandPath(new TreePath(node.getPath()));

        fetchColumnsAndUpdateNode(node, infoNode);
    }

    private void fetchColumnsAndUpdateNode(final DefaultMutableTreeNode node, final DefaultMutableTreeNode infoNode) {


        m_columnFetchingWorker = new SwingWorkerWithContext<Void, Void>() {
            /**
             * {@inheritDoc}
             */
            @Override
            protected Void doInBackgroundWithContext() throws Exception {
                DBColumnContainer table = (DBColumnContainer)node.getUserObject();
                DefaultMutableTreeNode errorNode = null;
                Iterable<DBColumn> columns = null;
                try {
                    columns = table.fetchColumns(m_executionMonitor);
                } catch (SQLException | CanceledExecutionException e) {
                    errorNode = new DefaultMutableTreeNode(new ErrorTreeNode(e), ALLOWS_CHILDREN);
                }

                if (errorNode != null) {
                    final DefaultMutableTreeNode nodeToAdd = errorNode;
                    SwingUtilities.invokeLater(() -> {
                        node.remove(infoNode);
                        node.add(nodeToAdd);
                        m_tree.expandPath(new TreePath(node.getPath()));
                        ((DefaultTreeModel)m_tree.getModel()).reload(node);
                    });
                }

                if (columns != null) {
                    final Iterable<DBColumn> columnsToAdd = columns;
                    SwingUtilities.invokeLater(() -> {
                        node.remove(infoNode);
                        addColumnsToNode(node, columnsToAdd);
                        m_tree.expandPath(new TreePath(node.getPath()));
                        ((DefaultTreeModel)m_tree.getModel()).reload(node);
                    });
                }
                return null;
            }
        };
        m_columnFetchingWorker.execute();
    }

    private void doubleClick() {
        m_parentDialog.executeOkCommand();
    }

    /**
     * Update this tree and metadata from database.
     *
     * @param filter the DB metadata where the elements will be fetched
     */
    public final void updateTreeFilter(final SearchFilter filter) {
        m_tree.collapsePath(new TreePath(m_root));
        m_root.removeAllChildren();
        m_dataTypeMapping.clear();
        m_dataTypeMapping.putAll(createSQLTypeToDefaultDataTypeMap());
        ((DefaultTreeModel)m_tree.getModel()).reload(m_root);

        final Optional<DBMetadata> dbmetadata = m_dbmetaProvider.getMetadata();
        if (dbmetadata.isPresent()) {
            DBMetadata metadata = dbmetadata.get();
            if (filter != null) {
                metadata = changeToFilteredMetadata(metadata, filter);
            }

            Iterable<DBSchema> schemas = metadata.getSchemas();
            final DefaultMutableTreeNode schemaNodes = new DefaultMutableTreeNode(LABEL_SCHEMA);
            schemaNodes.setAllowsChildren(true);

            for (final DBSchema schema : schemas) {
                final DefaultMutableTreeNode schemaNode = createSchemaNodeWithChildren(schema);
                schemaNodes.add(schemaNode);
            }

            m_root.add(schemaNodes);

            if (filter != null) {
                expandAllNodes();
            } else {
                setTreeViewToDefault();
            }

            m_tree.validate();
            m_tree.repaint();

            m_scrollPane.setViewportView(m_tree);
        }
    }

    private DBMetadata changeToFilteredMetadata(final DBMetadata metadata, final SearchFilter filter) {
        final DBMetadata filteredMetadata = new FilteredDBMetadata(metadata, filter);
        if (filter instanceof TableSearchFilter) {
            return new FilteredDBMetadata(filteredMetadata, new EmptyNodeFilter(true));
        } else {
            return new FilteredDBMetadata(filteredMetadata, new EmptyNodeFilter(false));
        }
    }

    private DefaultMutableTreeNode createSchemaNodeWithChildren(final DBSchema schema) {
        final DefaultMutableTreeNode schemaName =
            new DefaultMutableTreeNode(schema.getName().isEmpty() ? LABEL_UNKNOWN : schema);

        schemaName.setAllowsChildren(true);

        DefaultMutableTreeNode tableNode = createChildrenNodes(LABEL_TABLE, schema.getTables());
        if (tableNode.getChildCount() > 0) {
            schemaName.add(tableNode);
        }

        DefaultMutableTreeNode viewNode = createChildrenNodes(LABEL_VIEW, schema.getViews());
        if (viewNode.getChildCount() > 0) {
            schemaName.add(viewNode);
        }
        return schemaName;
    }

    private Map<SQLType, DataType> createSQLTypeToDefaultDataTypeMap() {
        return m_dbTypeConverterRegistry.getSQLTypesMapWithDefaultDataTypes();
    }

    private DefaultMutableTreeNode createChildrenNodes(final DBObject parentNodeName,
        final Iterable<? extends DBColumnContainer> elements) {

        DefaultMutableTreeNode parentNode = new DefaultMutableTreeNode(parentNodeName);
        parentNode.setAllowsChildren(true);

        for (final DBColumnContainer columnContainer : elements) {
            DefaultMutableTreeNode treeNode = new DefaultMutableTreeNode(columnContainer);
            if (columnContainer.isColumnsFetchedAlready()) {
                addColumnsToNode(treeNode, columnContainer.getStoredColumns(m_executionMonitor));
            }
            parentNode.add(treeNode);
        }
        return parentNode;
    }

    private void addColumnsToNode(final DefaultMutableTreeNode node, final Iterable<DBColumn> columns) {
        if (node == null) {
            return;
        }
        if (node.getUserObject() instanceof DBColumnContainer && columns != null) {
            node.setAllowsChildren(true);
            for (DBColumn column : columns) {
                final DefaultMutableTreeNode child = new DefaultMutableTreeNode(column);
                child.setAllowsChildren(false);
                node.add(child);
            }
        }
    }

    private void fetchMetadata() {
        m_refreshWorker = new SwingWorkerWithContext<Void, Void>() {

            /** {@inheritDoc} */
            @Override
            protected Void doInBackgroundWithContext() {
                try {
                    m_refresh.setEnabled(false);
                    m_infoMessage
                        .setText("Fetching metadata...\n\nPlease note that this might take some time depending on "
                            + "the size of the database.");
                    m_scrollPane.setViewportView(m_infoMessage);
                    m_dbmetaProvider.refresh(m_executionMonitor);
                    updateTreeFilter(null);
                } catch (Exception ex) {
                    m_infoMessage.setText("Error during fetching metadata from database, reason: " + ex.getMessage());
                    m_scrollPane.setViewportView(m_infoMessage);
                }
                return null;
            }

            /**
             * {@inheritDoc}
             */
            @Override
            protected void doneWithContext() {
                m_refresh.setEnabled(true);
            }
        };
        m_refreshWorker.execute();
    }

    private void setTreeViewToDefault() {
        m_tree.expandPath(new TreePath(m_root));
        expandSchemas();
        updateSelectedObject(m_selectedElementFilter);
    }

    private void expandAllNodes() {
        DefaultMutableTreeNode currentNode = m_root.getNextNode();

        while (currentNode != null) {
            if (!currentNode.isLeaf() && currentNode.getChildCount() != 0
                && !(currentNode.getUserObject() instanceof DBColumnContainer)) {
                m_tree.expandPath(new TreePath(currentNode.getPath()));
            }
            currentNode = currentNode.getNextNode();
        }

    }

    private void expandSchemas() {
        DefaultMutableTreeNode currentNode = m_root.getNextNode();

        m_tree.expandPath(new TreePath(currentNode.getPath()));
        if (currentNode.getChildCount() == 1) {
            expandChildrenNodes(currentNode);
        }
    }

    private void expandChildrenNodes(final DefaultMutableTreeNode parentNode) {
        int currentLevel = parentNode.getLevel() + 1;
        DefaultMutableTreeNode currentNode = parentNode.getNextNode();
        while (currentNode != null) {
            if (currentNode.getLevel() == currentLevel) {
                m_tree.expandPath(new TreePath(currentNode.getPath()));
                if (currentNode.getChildCount() == 1) {
                    expandChildrenNodes(currentNode);
                }
            }
            currentNode = currentNode.getNextNode();
        }
    }

    @SuppressWarnings("unchecked")
    private DefaultMutableTreeNode searchSelectedNode() {
        DefaultMutableTreeNode selectedNode = null;

        final Enumeration<DefaultMutableTreeNode> e = m_root.depthFirstEnumeration();
        while (e.hasMoreElements() && selectedNode == null) {
            DefaultMutableTreeNode node = e.nextElement();
            if (node.getUserObject() instanceof DBObject) {
                if (m_selectedElementFilter.filter((DBObject)node.getUserObject())) {
                    selectedNode = node;
                }
            }
        }

        return selectedNode;
    }

    /**
     * cancel metadata fetching
     */
    public void cancelWorkers() {
        if (m_refreshWorker != null) {
            m_refreshWorker.cancel(true);
        }
        if (m_columnFetchingWorker != null) {
            m_columnFetchingWorker.cancel(true);
        }
    }

    /**
     * Get the selected object in the tree.
     *
     * @return the selected object
     */
    public DBObject getSelectedObject() {
        DefaultMutableTreeNode node = (DefaultMutableTreeNode)m_tree.getLastSelectedPathComponent();
        if (node == null) {
            return null;
        }
        DBObject selectedObject = (DBObject)node.getUserObject();
        if (m_selectionFilter.filter(selectedObject)) {
            return selectedObject;
        }
        return null;
    }

    /**
     * Update the selected object. This should be called every time the tree browser dialog window is opened.
     *
     * @param selElementFilter the updated selected element filter that contains the new values
     */
    public void updateSelectedObject(final SelectedElementFilter selElementFilter) {
        m_selectedElementFilter = selElementFilter;
        DefaultMutableTreeNode selectedNode = searchSelectedNode();
        if (selectedNode != null) {
            TreePath selectedNodePath = new TreePath(selectedNode.getPath());
            m_tree.expandPath(selectedNodePath);
            m_tree.setSelectionPath(selectedNodePath);
        } else {
            m_tree.clearSelection();
        }
    }

    /**
     * Initialize the info message area, where any error message will be shown.
     *
     * @return the JTextArea
     */
    private JTextArea initializeInfoMessage() {
        JTextArea area = new JTextArea();
        area.setOpaque(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setLineWrap(true);
        return area;
    }

}
