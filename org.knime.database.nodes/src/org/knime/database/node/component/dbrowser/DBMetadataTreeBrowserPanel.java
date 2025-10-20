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

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.sql.SQLType;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.Objects;
import java.util.Optional;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicReference;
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
import javax.swing.ToolTipManager;
import javax.swing.border.EmptyBorder;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataType;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.util.InvocationTargetRuntimeException;
import org.knime.core.node.util.SharedIcons;
import org.knime.core.node.util.ViewUtils;
import org.knime.core.util.Pair;
import org.knime.core.util.SwingWorkerWithContext;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.model.DBCatalog;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBObject;
import org.knime.database.model.DBSchema;
import org.knime.database.model.LazyLoading;
import org.knime.database.node.component.dbrowser.filter.search.FilteredDBMetadata;
import org.knime.database.node.component.dbrowser.filter.search.SearchFilter;
import org.knime.database.node.component.dbrowser.filter.selected.SelectedElementFilter;
import org.knime.database.node.component.dbrowser.filter.selection.SelectionFilter;
import org.knime.database.node.component.sqleditor.DBDataTypeMappingConfigurationSupplier;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.node.util.swing.DoubleOrSingleClickMouseAdapter;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * The metadata tree browser. This panel contains the metadata tree browser and a refresh button to refresh the content
 * of the tree.
 *
 * @author Andisa Dewi, KNIME.com, Berlin, Germany
 */
public class DBMetadataTreeBrowserPanel extends JPanel implements DBMetadataBrowser {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBMetadataTreeBrowserPanel.class);

    private static final String METADATA_IS_NOT_FETCHED_YET = "Metadata is not fetched yet.";

    private static final boolean ALLOWS_CHILDREN = false;

    private static final long serialVersionUID = 1;

    private static final DBObject NO_ELEMENTS =
        createDBObject("No elements visible.\nMaybe you need to refresh the metadata");

    private static final DBObject LABEL_UNKNOWN = createDBObject("UNKNOWN");

    private static DefaultMutableTreeNode createCatalogNode(final DBCatalog catalog) {
        return new DefaultMutableTreeNode(catalog.getName().isEmpty() ? LABEL_UNKNOWN : catalog);
    }

    private static DefaultMutableTreeNode createSchemaNode(final DBSchema schema) {
        return new DefaultMutableTreeNode(StringUtils.isBlank(schema.getName()) ? LABEL_UNKNOWN : schema);
    }

    private static void addChildrenToNode(final DefaultMutableTreeNode parentNode) {
        if (parentNode == null) {
            return;
        }
        parentNode.setAllowsChildren(true);
        final Object parent = parentNode.getUserObject();
        if (parent instanceof DBCatalog catalog) {
            addCatalogToNode(parentNode, catalog);
        } else if (parent instanceof DBSchema schema) {
            adSchemaToNode(parentNode, schema);
        } else if (parent instanceof DBColumnContainer container) {
            addColumnContainerToNode(parentNode, container);
        }
        if (parentNode.getChildCount() == 0) {
            parentNode.add(new DefaultMutableTreeNode("No elements."));
        }
    }

    private static void addCatalogToNode(final DefaultMutableTreeNode parentNode, final DBCatalog catalog) {
        final Iterable<DBSchema> schemas = catalog.getSchemas();
        for (DBSchema schema : schemas) {

            final DefaultMutableTreeNode schemaNode = createSchemaNode(schema);
            if (schema.childrenFetchedAlready()) {
                addChildrenToNode(schemaNode);
            }
            parentNode.add(schemaNode);
        }
    }

    private static void addColumnContainerToNode(final DefaultMutableTreeNode parentNode,
        final DBColumnContainer container) {
        final Iterable<DBColumn> columns = container.getStoredColumns();
        for (DBObject column : columns) {
            final DefaultMutableTreeNode child = new DefaultMutableTreeNode(column);
            child.setAllowsChildren(false);
            parentNode.add(child);
        }
    }

    private static void adSchemaToNode(final DefaultMutableTreeNode parentNode, final DBSchema schema) {
        final Iterable<DBColumnContainer> columnContainers = schema.getColumnContainers();
        Optional<String> currentTypeName = null;
        DefaultMutableTreeNode typeNode = null;
        for (DBColumnContainer columnContainer : columnContainers) {
            final Optional<String> typeName = columnContainer.getTypeName();
            if (!typeName.equals(currentTypeName) || typeNode == null) {
                currentTypeName = typeName;
                //add the previous type node to the schema node if it exists
                if (typeNode != null) {
                    parentNode.add(typeNode);
                }
                final DBObject typeObject;
                if (typeName.isEmpty()) {
                    typeObject = LABEL_UNKNOWN;
                } else {
                    //capitalize first letter of each word
                    final String typeLabel = Arrays.stream(typeName.get().split(" |_"))
                        .map(s -> StringUtils.capitalize(s.toLowerCase())).collect(Collectors.joining(" "));
                    typeObject = createDBObject(typeLabel);
                }
                typeNode = new DefaultMutableTreeNode(typeObject);
                typeNode.setAllowsChildren(true);
            }

            final DefaultMutableTreeNode containerNode = new DefaultMutableTreeNode(columnContainer);
            if (columnContainer.childrenFetchedAlready()) {
                addChildrenToNode(containerNode);
            }
            typeNode.add(containerNode);
        }
        //add the last processed type node if it exists to the schema node as well
        if (typeNode != null) {
            parentNode.add(typeNode);
        }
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

    private final AtomicReference<ExecutionMonitor> m_executionMonitor = new AtomicReference<>();

    private final JTree m_tree;

    private final DefaultMutableTreeNode m_root = new DefaultMutableTreeNode(createDBObject("ROOT"));

    private DBMetadataReader m_metadataReader;

    private final JTextArea m_infoMessage = initializeInfoMessage();

    private final JScrollPane m_scrollPane = new JScrollPane();

    private final JLabel m_fetchTimeLabel = new JLabel(METADATA_IS_NOT_FETCHED_YET);

    private final JButton m_refreshButton = new JButton(SharedIcons.SYNC.get());

    private final SelectionFilter m_selectionFilter;

    private SelectedElementFilter m_selectedElementFilter;

    private final Consumer<DBObject> m_selectionHandler;

    private final Runnable m_emptyRefreshListener = () -> {
        //nothing to do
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
     * @param metadataReader the metadata reader, could be null
     * @param selectionFilter the selection filter
     * @param selectedElementFilter the selected element filter
     * @param selectionHandler the consumer function to handle a selected database object
     */
    public DBMetadataTreeBrowserPanel(final DBMetadataReader metadataReader, final SelectionFilter selectionFilter,
        final SelectedElementFilter selectedElementFilter, final Consumer<DBObject> selectionHandler) {

        super(new BorderLayout());

        m_selectionFilter = Objects.requireNonNull(selectionFilter, "selectionFilter");
        m_selectedElementFilter = Objects.requireNonNull(selectedElementFilter, "selectedElementFilter");
        m_selectionHandler = Objects.requireNonNull(selectionHandler, "selectionHandler");
        m_metadataReader = metadataReader;

        m_cellRenderer = new DBMetadataTreeBrowserCellRenderer(m_selectedElementFilter);

        m_tree = createTree();
        m_infoMessage.setBackground(m_tree.getBackground());

        m_refreshButton.addActionListener(e -> refreshMetadata());
        m_refreshButton.setPreferredSize(new Dimension(25, 25));

        final JPanel refreshPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        refreshPanel.add(m_fetchTimeLabel);
        refreshPanel.add(m_refreshButton);
        resetRefreshPanel();

        if (m_metadataReader == null) {
            metadataNotAvailable();
            updateFetchTimeInformation();
        } else {
            if (m_metadataReader.getMetadata().isPresent()) {
                updateTreeFilter(null);
                updateFetchTimeInformation();
            } else {
                refreshMetadata();
            }
        }

        super.setBorder(new EmptyBorder(0, 5, 0, 5));

        super.add(m_scrollPane, BorderLayout.CENTER);
        super.add(refreshPanel, BorderLayout.SOUTH);

        super.setVisible(true);
    }

    @Override
    public void cancelExecutingOperations() {
        final Runnable action = () -> {
            final ExecutionMonitor monitor = m_executionMonitor.getAndSet(null);
            if (monitor != null) {
                monitor.getProgressMonitor().setExecuteCanceled();
                resetRefreshPanel();
                m_refreshListener.run();
                m_treeRefreshListener.run();
                updateFetchTimeInformation();
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            try {
                ViewUtils.invokeAndWaitInEDT(action);
            } catch (final InvocationTargetRuntimeException exception) {
                final Throwable cause = exception.getCause();
                LOGGER.error("Evaluation cancellation error.", cause == null ? exception : cause);
            }
        }
    }

    /**
     * Switches to the tree UI.
     */
    public void switchToTreeUI() {
        m_scrollPane.setViewportView(m_tree);
    }

    private void metadataNotAvailable() {
        m_refreshButton.setEnabled(false);
        m_infoMessage.setText("Metadata is not available.\n\n" + DBNodeDialogHelper.getNoSessionMsg() + ".");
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

    private boolean isOverNode(final MouseEvent e) {
        final int nodeIndex = m_tree.getRowForLocation(e.getX(), e.getY());
        return nodeIndex != -1;
    }

    private void singleClick() {
        final DefaultMutableTreeNode node = (DefaultMutableTreeNode)m_tree.getLastSelectedPathComponent();

        if (isChildFetchingNeeded(node)) {
            lazyLoadChildren(node);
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

    private static boolean isChildFetchingNeeded(final DefaultMutableTreeNode node) {
        if (node.getUserObject() instanceof LazyLoading lazy) {
            return !lazy.childrenFetchedAlready();
        }
        return false;
    }

    private void lazyLoadChildren(final DefaultMutableTreeNode parentNode) {
        final ExecutionMonitor monitor = new ExecutionMonitor();
        if (!m_executionMonitor.compareAndSet(null, monitor)) {
            return;
        }
        m_refreshButton.setIcon(SharedIcons.DELETE_CROSS.get());
        m_refreshButton.setToolTipText("Cancel children fetching");
        final DefaultMutableTreeNode infoNode = new DefaultMutableTreeNode("Fetching children...", ALLOWS_CHILDREN);
        parentNode.setAllowsChildren(true);
        parentNode.add(infoNode);
        m_tree.expandPath(new TreePath(parentNode.getPath()));
        new SwingWorkerWithContext<Void, Void>() {
            @Override
            protected Void doInBackgroundWithContext() throws Exception {
                final DBObject parent = (DBObject)parentNode.getUserObject();


                DefaultMutableTreeNode errorNode = null;
                try {
                    fetchChildren(monitor, parent, m_externalToKnimeSupplier.get());
                } catch (Exception e) {
                    errorNode = new DefaultMutableTreeNode(new ErrorTreeNode(e), ALLOWS_CHILDREN);
                }

                final DefaultMutableTreeNode errorNodeToAdd = errorNode;
                SwingUtilities.invokeLater(() -> {
                    parentNode.remove(infoNode);
                    if (m_executionMonitor.get() != monitor) {
                        // This is no longer the current operation. (It has been canceled.)
                        return;
                    }
                    resetRefreshPanel();
                    boolean expand = false;
                    if (errorNodeToAdd != null) {
                        parentNode.add(errorNodeToAdd);
                        expand = true;
                    } else {
                        addChildrenToNode(parentNode);
                        m_refreshListener.run();
                        expand = true;
                    }
                    if (expand) {
                        m_tree.expandPath(new TreePath(parentNode.getPath()));
                        ((DefaultTreeModel)m_tree.getModel()).reload(parentNode);
                    }
                    // Only remove the monitor of this load operation.
                    // Not in a finally block to allow canceling if an exception slips through.
                    if (!m_executionMonitor.compareAndSet(monitor, null)) {
                        // This should never happen.
                        LOGGER.warn("The execution monitor has been replaced on a thred other than the EDT.");
                    }
                });
                return null;
            }
        }.execute();
    }

    private static Iterable<? extends DBObject> fetchChildren(final ExecutionMonitor monitor,
        final DBObject parent, final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration)
        throws CanceledExecutionException, SQLException, InvalidSettingsException {
        Iterable<? extends DBObject> children = null;
        if (parent instanceof DBCatalog catalog) {
            children = catalog.fetchChildren(monitor);
        } else if (parent instanceof DBSchema schema) {
            children = schema.fetchChildren(monitor);
        } else if (parent instanceof DBColumnContainer table) {
            Iterable<Pair<DBColumn, DataType>> columns = null;
            columns = table.fetchColumns(monitor, dataTypeMappingConfiguration);
            children = columns == null ? null : StreamSupport
                .stream(Spliterators.spliteratorUnknownSize(columns.iterator(), Spliterator.ORDERED), false)
                .map(Pair::getFirst).collect(Collectors.toList());
        } else {
            throw new IllegalStateException(
                "Lazy loading is only supported for Catalog, Schema, and Column Container objects.");
        }
        return children;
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
                metadata = new FilteredDBMetadata(metadata, filter);
            }

            //sets the root node of the tree with all its children if any
            addNodesToRoot(metadata, m_root);

            if (m_root.getChildCount() < 1) {
                m_root.add(new DefaultMutableTreeNode(NO_ELEMENTS));
            }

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

    private static void addNodesToRoot(final DBMetadata metadata, final DefaultMutableTreeNode root) {
        if (metadata.supportsCatalogs()) {
            final Iterable<DBCatalog> catalogs = metadata.getCatalogs();
            for (DBCatalog catalog : catalogs) {
                final DefaultMutableTreeNode catalogNode = createCatalogNode(catalog);
                if (catalog.childrenFetchedAlready()) {
                    addChildrenToNode(catalogNode);
                }
                root.add(catalogNode);
            }
        } else {
            final Iterable<DBSchema> schemas = metadata.getSchemas();
            for (final DBSchema schema : schemas) {
                final DefaultMutableTreeNode schemaNode = createSchemaNode(schema);
                if (schema.childrenFetchedAlready()) {
                    addChildrenToNode(schemaNode);
                }
                root.add(schemaNode);
            }
        }
    }

    @Override
    public void refreshMetadata() {
        if (m_metadataReader == null) {
            metadataNotAvailable();
            return;
        }
        final ExecutionMonitor monitor = new ExecutionMonitor();
        if (m_executionMonitor.compareAndSet(null, monitor)) {
            m_refreshButton.setIcon(SharedIcons.DELETE_CROSS.get());
            m_refreshButton.setToolTipText("Cancel metadata refreshing");
            m_infoMessage.setText("Fetching metadata...\n\nPlease note that this might take some time depending on "
                + "the size of the database.");
            m_scrollPane.setViewportView(m_infoMessage);
            new SwingWorkerWithContext<Void, Void>() {
                @Override
                protected Void doInBackgroundWithContext() throws Exception {
                    try {
                        m_metadataReader.refreshMetadata(monitor);
                    } catch (Exception e) {
                        if (LOGGER.isDebugEnabled()) {
                            LOGGER.debug("Metadata retrieval: " + e.getMessage(), e);
                        }
                        throw e;
                    }
                    return null;
                }

                @Override
                protected void doneWithContext() {
                    if (m_executionMonitor.get() != monitor) {
                        // This is no longer the current operation. (It has been canceled.)
                        return;
                    }
                    String errorMessage = null;
                    try {
                        super.get();
                    } catch (InterruptedException | ExecutionException e) {
                        errorMessage = "Error during fetching metadata from the database: " + e.getMessage();
                    }
                    resetRefreshPanel();
                    if (errorMessage == null) {
                        m_refreshListener.run();
                        m_treeRefreshListener.run();
                        updateFetchTimeInformation();
                    } else {
                        m_infoMessage.setText(errorMessage);
                        m_scrollPane.setViewportView(m_infoMessage);
                    }
                    // Only remove the monitor of this load operation.
                    // Not in a finally block to allow canceling if an exception slips through.
                    if (!m_executionMonitor.compareAndSet(monitor, null)) {
                        // This should never happen.
                        LOGGER.warn("The execution monitor has been replaced on a thred other than the EDT.");
                    }
                }
            }.execute();
        } else {
            cancelExecutingOperations();
        }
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
        expandChildren(m_root);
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

    private void expandChildren(final DefaultMutableTreeNode root) {
        if (root == null) {
            return;
        }
        final var children = root.children();
        while (children.hasMoreElements()) {
            final var currentNode = (DefaultMutableTreeNode)children.nextElement();
            m_tree.expandPath(new TreePath(currentNode.getPath()));
        }
    }

    private DefaultMutableTreeNode searchSelectedNode() {
        DefaultMutableTreeNode selectedNode = null;

        final Enumeration<TreeNode> e = m_root.depthFirstEnumeration();
        while (e.hasMoreElements() && selectedNode == null) {
            final DefaultMutableTreeNode node = (DefaultMutableTreeNode)e.nextElement();
            if (node.getUserObject() instanceof DBObject) {
                if (m_selectedElementFilter.filter((DBObject)node.getUserObject())) {
                    selectedNode = node;
                }
            }
        }

        return selectedNode;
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
        if (node.getUserObject() instanceof DBObject selectedObject) {
            if (m_selectionFilter.filter(selectedObject)) {
                return selectedObject;
            }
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

    private void resetRefreshPanel() {
        m_refreshButton.setIcon(SharedIcons.SYNC.get());
        m_refreshButton.setToolTipText("Refresh metadata");
        if (m_metadataReader != null) {
            m_refreshButton.setEnabled(true);
        }
    }

}
