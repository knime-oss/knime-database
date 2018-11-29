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
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.sql.SQLType;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Enumeration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.ToolTipManager;
import javax.swing.border.EmptyBorder;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;

import org.knime.core.data.DataType;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.util.SharedIcons;
import org.knime.core.util.Pair;
import org.knime.core.util.SwingWorkerWithContext;
import org.knime.database.agent.metadata.DBMetadataReader;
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
import org.knime.database.node.component.sqleditor.DBDataTypeMappingConfigurationSupplier;
import org.knime.database.node.util.DoubleOrSingleClickMouseAdapter;

/**
 * The metadata tree browser. This panel contains the metadata tree browser and a refresh button to refresh the content
 * of the tree.
 *
 * @author Andisa Dewi, KNIME.com, Berlin, Germany
 */
public class DBMetadataTreeBrowserPanel extends JPanel implements DBMetadataBrowser {

    private static final String METADATA_IS_NOT_FETCHED_YET = "Metadata is not fetched yet.";

    private static final boolean ALLOWS_CHILDREN = false;

    private static final long serialVersionUID = 1;

    private static final DBObject LABEL_SCHEMA = createDBObject("SCHEMA");

    private static final DBObject LABEL_TABLE = createDBObject("TABLE");

    private static final DBObject LABEL_VIEW = createDBObject("VIEW");

    private static final DBObject LABEL_UNKNOWN = createDBObject("UNKNOWN");

    private final Map<SQLType, DataType> m_dataTypeMapping = new ConcurrentHashMap<>();

    private final JTree m_tree;

    private final DefaultMutableTreeNode m_root = new DefaultMutableTreeNode(createDBObject("ROOT"));

    private DBMetadataReader m_metadataReader;

    private final JTextArea m_infoMessage = initializeInfoMessage();

    private final JScrollPane m_scrollPane = new JScrollPane();

    private final JLabel m_fetchTimeLabel = new JLabel(METADATA_IS_NOT_FETCHED_YET);

    private final JButton m_refreshButton = new JButton(SharedIcons.SYNC.get());

    private final SelectionFilter m_selectionFilter;

    private transient SwingWorker<Void, Void> m_refreshWorker;

    private transient SwingWorker<Void, Void> m_columnFetchingWorker;

    private SelectedElementFilter m_selectedElementFilter;

    private final ExecutionMonitor m_executionMonitor;

    private final Consumer<DBObject> m_selectionHandler;

    private final Runnable m_emptyRefreshListener = () -> {
    };

    private final Runnable m_defaultTreeRefreshListener = () -> {
        updateTreeFilter(null);
    };

    private Runnable m_refreshListener = m_emptyRefreshListener;

    private Runnable m_treeRefreshListener = m_defaultTreeRefreshListener;

    private DBDataTypeMappingConfigurationSupplier m_externalToKnimeSupplier;

    private final DBMetadataTreeBrowserCellRenderer m_cellRenderer;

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
     * @param executionMonitor the execution monitor
     * @param metadataReader the metadata reader, could be null
     * @param selectionFilter the selection filter
     * @param selectedElementFilter the selected element filter
     * @param selectionHandler the consumer function to handle a selected database object
     */
    public DBMetadataTreeBrowserPanel(final ExecutionMonitor executionMonitor, final DBMetadataReader metadataReader,
        final SelectionFilter selectionFilter, final SelectedElementFilter selectedElementFilter,
        final Consumer<DBObject> selectionHandler) {

        super(new BorderLayout());

        m_executionMonitor = Objects.requireNonNull(executionMonitor, "executionMonitor");
        m_selectionFilter = Objects.requireNonNull(selectionFilter, "selectionFilter");
        m_selectedElementFilter = Objects.requireNonNull(selectedElementFilter, "selectedElementFilter");
        m_selectionHandler = Objects.requireNonNull(selectionHandler, "selectionHandler");
        m_metadataReader = metadataReader;

        m_cellRenderer = new DBMetadataTreeBrowserCellRenderer(m_selectedElementFilter);

        m_tree = createTree();

        if (m_metadataReader == null) {
            metadataNotAvailable();
            updateFetchTimeInformation();
        } else {
            if (m_metadataReader.getMetadata().isPresent()) {
                m_scrollPane.setViewportView(m_tree);
                updateTreeFilter(null);
                updateFetchTimeInformation();
            } else {
                m_infoMessage.setBackground(m_tree.getBackground());
                m_scrollPane.setViewportView(m_infoMessage);
                refreshMetadata();
            }
        }

        m_refreshButton.setPreferredSize(new Dimension(25, 25));
        m_refreshButton.setToolTipText("Refresh metadata");
        m_refreshButton.addActionListener(e -> refreshMetadata());

        final JPanel refreshPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        refreshPanel.add(m_fetchTimeLabel);
        refreshPanel.add(m_refreshButton);

        super.setBorder(new EmptyBorder(0, 5, 0, 5));

        super.add(m_scrollPane, BorderLayout.CENTER);
        super.add(refreshPanel, BorderLayout.SOUTH);

        super.setVisible(true);
    }

    private void metadataNotAvailable() {
        m_refreshButton.setEnabled(false);

        m_infoMessage.setText("Metadata is not available.\n\nPlease check the database connection configuration.");
        m_scrollPane.setViewportView(m_infoMessage);
    }

    private JTree createTree() {
        final JTree tree = new JTree(m_root);
        tree.setRootVisible(false);
        tree.setToggleClickCount(0);
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.setCellRenderer(m_cellRenderer);

        tree.addMouseListener(
            new DoubleOrSingleClickMouseAdapter(this::isOverNode, this::doubleClick, this::singleClick));

        ToolTipManager.sharedInstance().registerComponent(tree);

        return tree;
    }

    /**
     * make sure the tree is updated after error or cancellation
     */
    public void switchToTreeUI() {
        m_scrollPane.setViewportView(m_tree);
    }

    private boolean isOverNode(final MouseEvent e) {
        final int nodeIndex = m_tree.getRowForLocation(e.getX(), e.getY());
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
        final TreePath treePath = new TreePath(node.getPath());
        if (m_tree.isExpanded(treePath)) {
            m_tree.collapsePath(treePath);
        } else {
            m_tree.expandPath(treePath);
        }
    }

    private static boolean isColumnFetchingNeeded(final DefaultMutableTreeNode node) {
        return node.getChildCount() == 0 && node.getUserObject() instanceof DBColumnContainer;
    }

    private void lazyLoadColumns(final DefaultMutableTreeNode node) {

        final DefaultMutableTreeNode infoNode = new DefaultMutableTreeNode("Fetching columns...", ALLOWS_CHILDREN);
        node.add(infoNode);
        m_tree.expandPath(new TreePath(node.getPath()));

        fetchColumnsAndUpdateNode(node, infoNode);
    }

    private void fetchColumnsAndUpdateNode(final DefaultMutableTreeNode node, final DefaultMutableTreeNode infoNode) {
        m_columnFetchingWorker = new SwingWorkerWithContext<Void, Void>() {

            @Override
            protected Void doInBackgroundWithContext() throws Exception {
                final DBColumnContainer table = (DBColumnContainer)node.getUserObject();
                DefaultMutableTreeNode errorNode = null;
                Iterable<Pair<DBColumn, DataType>> columns = null;
                try {
                    columns = table.fetchColumns(m_executionMonitor, m_externalToKnimeSupplier.get());

                    m_dataTypeMapping.clear();
                    columns.forEach(
                        column -> m_dataTypeMapping.put(column.getFirst().getColumnType(), column.getSecond()));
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
                    final Iterable<DBColumn> columnsToAdd = StreamSupport
                        .stream(Spliterators.spliteratorUnknownSize(columns.iterator(), Spliterator.ORDERED), false)
                        .map(Pair::getFirst).collect(Collectors.toList());
                    SwingUtilities.invokeLater(() -> {
                        node.remove(infoNode);
                        addColumnsToNode(node, columnsToAdd);
                        m_tree.expandPath(new TreePath(node.getPath()));
                        ((DefaultTreeModel)m_tree.getModel()).reload(node);
                    });
                }

                m_refreshListener.run();

                return null;
            }
        };
        m_columnFetchingWorker.execute();
    }

    private void doubleClick() {
        m_selectionHandler.accept(getSelectedObject());
    }

    @Override
    public final void updateTreeFilter(final SearchFilter filter) {
        if (m_metadataReader == null) {
            metadataNotAvailable();
            return;
        }

        m_tree.collapsePath(new TreePath(m_root));
        m_root.removeAllChildren();

        ((DefaultTreeModel)m_tree.getModel()).reload(m_root);

        final Optional<DBMetadata> dbmetadata = m_metadataReader.getMetadata();
        if (dbmetadata.isPresent()) {
            DBMetadata metadata = dbmetadata.get();
            if (filter != null) {
                metadata = changeToFilteredMetadata(metadata, filter);
            }

            final Iterable<DBSchema> schemas = metadata.getSchemas();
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
        } else {
            m_infoMessage.setText("Please load metadata by clicking the Refresh button.");
            m_scrollPane.setViewportView(m_infoMessage);
        }
    }

    private static DBMetadata changeToFilteredMetadata(final DBMetadata metadata, final SearchFilter filter) {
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

        final DefaultMutableTreeNode tableNode = createChildrenNodes(LABEL_TABLE, schema.getTables());
        if (tableNode.getChildCount() > 0) {
            schemaName.add(tableNode);
        }

        final DefaultMutableTreeNode viewNode = createChildrenNodes(LABEL_VIEW, schema.getViews());
        if (viewNode.getChildCount() > 0) {
            schemaName.add(viewNode);
        }
        return schemaName;
    }

    private DefaultMutableTreeNode createChildrenNodes(final DBObject parentNodeName,
        final Iterable<? extends DBColumnContainer> elements) {

        final DefaultMutableTreeNode parentNode = new DefaultMutableTreeNode(parentNodeName);
        parentNode.setAllowsChildren(true);

        for (final DBColumnContainer columnContainer : elements) {
            final DefaultMutableTreeNode treeNode = new DefaultMutableTreeNode(columnContainer);
            if (columnContainer.isColumnsFetchedAlready()) {
                addColumnsToNode(treeNode, columnContainer.getStoredColumns(m_executionMonitor));
            }
            parentNode.add(treeNode);
        }
        return parentNode;
    }

    private static void addColumnsToNode(final DefaultMutableTreeNode node, final Iterable<DBColumn> columns) {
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

    @Override
    public void refreshMetadata() {
        if (m_metadataReader == null) {
            metadataNotAvailable();
            return;
        }

        m_refreshWorker = new SwingWorkerWithContext<Void, Void>() {

            @Override
            protected Void doInBackgroundWithContext() {
                try {
                    m_refreshButton.setEnabled(false);
                    m_infoMessage
                        .setText("Fetching metadata...\n\nPlease note that this might take some time depending on "
                            + "the size of the database.");
                    m_scrollPane.setViewportView(m_infoMessage);
                    m_metadataReader.refreshMetadata(m_executionMonitor);

                    m_refreshListener.run();
                    m_treeRefreshListener.run();

                } catch (Exception ex) {
                    m_infoMessage.setText("Error during fetching metadata from database, reason: " + ex.getMessage());
                    m_scrollPane.setViewportView(m_infoMessage);
                }
                return null;
            }

            @Override
            protected void doneWithContext() {
                m_refreshButton.setEnabled(true);
                updateFetchTimeInformation();

            }

        };
        m_refreshWorker.execute();
    }

    @Override
    public void updateFetchTimeInformation() {
        if (m_metadataReader != null && m_metadataReader.getMetadata().isPresent()) {
            final DBMetadata metadata = m_metadataReader.getMetadata().get();
            final Timestamp lastFetchTime = metadata.getTimestamp();
            m_fetchTimeLabel.setText(FetchTimeCalculator.getFetchTimeLabelText(lastFetchTime));
            final SimpleDateFormat inputFormat = new SimpleDateFormat("HH:mm:ss dd-MM-yyyy");
            m_fetchTimeLabel.setToolTipText("Metadata fetched at " + inputFormat.format(lastFetchTime).toString());
        } else {
            m_fetchTimeLabel.setText(METADATA_IS_NOT_FETCHED_YET);
            m_fetchTimeLabel.setToolTipText("");
        }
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
        final DefaultMutableTreeNode currentNode = m_root.getNextNode();

        m_tree.expandPath(new TreePath(currentNode.getPath()));
        if (currentNode.getChildCount() == 1) {
            expandChildrenNodes(currentNode);
        }
    }

    private void expandChildrenNodes(final DefaultMutableTreeNode parentNode) {
        final int currentLevel = parentNode.getLevel() + 1;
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
            final DefaultMutableTreeNode node = e.nextElement();
            if (node.getUserObject() instanceof DBObject) {
                if (m_selectedElementFilter.filter((DBObject)node.getUserObject())) {
                    selectedNode = node;
                }
            }
        }

        return selectedNode;
    }

    /**
     * Cancels metadata fetching.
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
        final DefaultMutableTreeNode node = (DefaultMutableTreeNode)m_tree.getLastSelectedPathComponent();
        if (node == null) {
            return null;
        }
        final DBObject selectedObject = (DBObject)node.getUserObject();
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
        final DefaultMutableTreeNode selectedNode = searchSelectedNode();
        if (selectedNode != null) {
            final TreePath selectedNodePath = new TreePath(selectedNode.getPath());
            m_tree.expandPath(selectedNodePath);
            m_tree.setSelectionPath(selectedNodePath);
        } else {
            clearSelection();
        }
    }

    @Override
    public void clearSelection() {
        m_tree.clearSelection();
    }

    @Override
    public DBMetadataReader getMetadataReader() {
        return m_metadataReader;
    }

    @Override
    public void setMetadataReader(final DBMetadataReader metadataReader) {
        if (metadataReader == null) {
            metadataNotAvailable();
        } else {
            if (m_metadataReader == null || !m_metadataReader.getMetadata().isPresent()) {
                m_infoMessage.setText("Please load metadata by clicking the Refresh button.");
                m_scrollPane.setViewportView(m_infoMessage);
            }
            m_refreshButton.setEnabled(true);
        }
        m_metadataReader = metadataReader;
    }

    @Override
    public void setDataTypeMapping(final DBDataTypeMappingConfigurationSupplier externalToKnimeSupplier) {
        m_externalToKnimeSupplier = externalToKnimeSupplier;
        m_cellRenderer.setDataTypeMapping(externalToKnimeSupplier);
    }

    /**
     * Initialize the info message area, where any error message will be shown.
     *
     * @return the JTextArea
     */
    private static JTextArea initializeInfoMessage() {
        final JTextArea area = new JTextArea();
        area.setFont(new Font("Verdana", Font.ITALIC, 11));
        area.setOpaque(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setLineWrap(true);
        return area;
    }

    @Override
    public void registerRefreshListener(final Runnable refreshListener) {
        if (refreshListener == null) {
            m_refreshListener = m_emptyRefreshListener;
        } else {
            m_refreshListener = refreshListener;
        }
    }

    @Override
    public void registerTreeRefreshListener(final Runnable treeRefreshListener) {
        if (treeRefreshListener == null) {
            m_treeRefreshListener = m_defaultTreeRefreshListener;
        } else {
            m_treeRefreshListener = treeRefreshListener;
        }
    }

}
