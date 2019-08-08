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

package org.knime.database.ui.tableeditor;

import static java.util.Arrays.stream;
import static java.util.Collections.emptySet;
import static java.util.Objects.requireNonNull;
import static org.knime.database.driver.DBDriverRegistry.PREFERENCE_KEY_DATABASE_TYPE;
import static org.knime.database.driver.DBDriverRegistry.PREFERENCE_KEY_DESCRIPTION;
import static org.knime.database.driver.DBDriverRegistry.PREFERENCE_KEY_DRIVER_CLASS;
import static org.knime.database.driver.DBDriverRegistry.PREFERENCE_KEY_NAME;
import static org.knime.database.driver.DBDriverRegistry.PREFERENCE_KEY_URL_TEMPLATE;
import static org.knime.database.driver.DBDriverRegistry.PREFERENCE_KEY_VERSION;
import static org.knime.database.driver.DBDriverRegistry.PREFERENCE_NODE_PATHS;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.eclipse.core.runtime.preferences.DefaultScope;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.IScopeContext;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.driver.DBDriverDefinition.Origin;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.UserDriverLocator;
import org.knime.database.ui.DriverEditorDialog;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

/**
 *
 * @author Tamas_Pacsay
 */
public class DatabaseDriverTableEditor extends TableEditor {
    /**
     * Enum to reference columns + some column specific data in drivers' table
     *
     * Could be read later from properties as well.
     *
     * @author Tamas_Pacsay
     */
    public enum Column {
            /**
             * Title and m_index of the first column
             */
            NAME("Name", 150),
            /**
             * Title and m_index of the second column
             */
            DBTYPE("DB Type", 100),
            /**
             * Title and m_index of the third column
             */
            VERSION("Version", 50);

        private static final int COUNT = values().length;

        /**
         * Gets the total number of clumns.
         *
         * @return the column count.
         */
        public static int getCount() {
            return COUNT;
        }

        private String m_title;

        private int m_width;

        Column(final String newTitle, final int newWidth) {
            m_title = newTitle;
            m_width = newWidth;
        }

        /**
         * @return the m_title of the column
         */
        public String getTitle() {
            return m_title;
        }

        /**
         * @return the preferred m_width of the column
         */
        public int getWidth() {
            return m_width;
        }
    }

    private static class TableItemData {
        private final String m_id;

        private final String m_name;

        private final Origin m_origin;

        TableItemData(final String id, final String name, final Origin origin) {
            m_id = requireNonNull(id, "id");
            m_name = requireNonNull(name, "name");
            m_origin = requireNonNull(origin, "origin");
        }

        public String getId() {
            return m_id;
        }

        public String getName() {
            return m_name;
        }

        public Origin getOrigin() {
            return m_origin;
        }
    }

    private class EditListener extends SelectionAdapter {
        EditListener() {
            // Visibility.
        }

        @Override
        public void widgetSelected(final SelectionEvent event) {
            final TableItem[] selection = getTable().getSelection();
            if (selection != null && selection.length == 1) {
                final TableItem tableItem = selection[0];
                final TableItemData data = ((TableItemData)tableItem.getData());
                final String driverId = data.getId();
                final Origin origin = data.getOrigin();
                UserDriverLocator driverLocator = m_driverLocators.get(driverId);
                if (driverLocator == null) {
                    final IScopeContext scope =
                        origin == Origin.USER_DEFAULT ? DefaultScope.INSTANCE : InstanceScope.INSTANCE;
                    final Preferences driversNode = scope.getNode(DBDriverRegistry.getDriversNodeQualifier());
                    driverLocator =
                        DBDriverRegistry.loadDriverLocatorFromPreferences(driversNode.node(driverId), origin);
                }
                if (driverLocator != null) {
                    final DBDriverRegistry driverRegistry = DBDriverRegistry.getInstance();
                    final DriverEditorDialog driverEditorDialog = new DriverEditorDialog(
                        Display.getDefault().getActiveShell(), driverLocator, driverRegistry.getExtensionDriverIds(),
                        driverRegistry.getExtensionDriverNames(), null, getDriverNamesExcept(data));
                    if (driverEditorDialog.open() == Window.OK) {
                        driverLocator = driverEditorDialog.getDriverLocator();
                        m_driverLocators.put(driverId, driverLocator);
                        // If a default driver has been edited and an overwriting driver had been removed,
                        // no longer remove, just modify it.
                        m_removedDriverIds.remove(driverId);
                        final String driverName = driverLocator.getDriverName();
                        tableItem.setData(new TableItemData(driverId, driverName, Origin.USER));
                        tableItem.setText(Column.NAME.ordinal(), driverName + " [ID: " + driverId + ']');
                        tableItem.setText(Column.DBTYPE.ordinal(), driverLocator.getDBType().getId());
                        tableItem.setText(Column.VERSION.ordinal(), driverLocator.getVersion());
                        selectionChanged();
                    }
                }
            }
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabaseDriverTableEditor.class);

    private static final String LABEL_EDIT = "Edit";

    private final Set<String> m_driverIds = new HashSet<>();

    private final Set<String> m_removedDriverIds = new HashSet<>();

    private final Map<String, UserDriverLocator> m_driverLocators = new HashMap<>();

    private static TableItem createTableItem(final Preferences driverNode, final Origin origin, final Table table,
        final int index) {
        if (requireNonNull(driverNode, "driverNode").get(PREFERENCE_KEY_DRIVER_CLASS, null) == null) {
            return null;
        }
        // It would be an overkill creating the full locator objects here.
        final String id = requireNonNull(driverNode, "driverNode").name();
        final String name = driverNode.get(PREFERENCE_KEY_NAME, id);
        requireNonNull(origin, "origin");
        final TableItem tableItem = new TableItem(requireNonNull(table, "table"), SWT.NONE, index);
        tableItem.setData(new TableItemData(id, name, origin));
        final StringBuilder driverName = new StringBuilder(name).append(" [ID: ").append(id);
        if (origin == Origin.USER_DEFAULT) {
            driverName.append(", origin: profile");
        }
        driverName.append(']');
        tableItem.setText(new String[]{driverName.toString(), driverNode.get(PREFERENCE_KEY_DATABASE_TYPE, ""),
            driverNode.get(PREFERENCE_KEY_VERSION, "")});
        return tableItem;
    }

    private static String getDriverNodeQualifierPrefix() {
        return DBDriverRegistry.getDriversNodeQualifier() + '/';
    }

    private Button m_editButton;

    /**
     * @param name name of the dialog
     * @param labelText label
     * @param parent parent composite
     */
    public DatabaseDriverTableEditor(final String name, final String labelText, final Composite parent) {
        super(name, labelText, parent);
    }

    /**
     * The subclasses must override this to return the modified entry.
     *
     * @param original the new entry
     * @return the modified entry. Return null to prevent modification.
     */
    protected String getModifiedEntry(final String original) {
        return original;
    }

    @Override
    public Composite getButtonComposite(final Composite parent) {
        final Composite buttonComposite = new Composite(parent, SWT.NULL);
        final GridLayout layout = new GridLayout();
        layout.marginWidth = 0;
        buttonComposite.setLayout(layout);
        if (m_editButton == null) {
            m_editButton = createPushButton(buttonComposite, LABEL_EDIT);
            m_editButton.setEnabled(false);
            m_editButton.addSelectionListener(new EditListener());
            final Composite buttonBoxControl = super.getButtonComposite(buttonComposite);
            buttonBoxControl.addDisposeListener(event -> {
                m_editButton = null;
            });
        }

        return buttonComposite;
    }

    /*
     * @see FieldEditor.setEnabled(boolean,Composite).
     */
    @Override
    public void setEnabled(final boolean enabled, final Composite parent) {
        super.setEnabled(enabled, parent);
        m_editButton.setEnabled(enabled);
    }

    /**
     * @return the {@link String} of the selected jar or {@code null}
     */
    protected String selectNewJarFile() {
        final FileDialog dialog = new FileDialog(Display.getDefault().getActiveShell());
        dialog.setFilterExtensions(new String[]{"*.jar", "*.zip"});
        return dialog.open();
    }

    /**
     * Helper method to create a push button.
     *
     * @param parent the parent control
     * @param key the resource name used to supply the button's label text
     * @return Button
     */
    private Button createPushButton(final Composite parent, final String key) {
        final Button button = new Button(parent, SWT.PUSH);
        button.setText(key);
        button.setFont(parent.getFont());
        final GridData data = new GridData(GridData.FILL_HORIZONTAL);
        final int widthHint = convertHorizontalDLUsToPixels(button, IDialogConstants.BUTTON_WIDTH);
        data.widthHint = Math.max(widthHint, button.computeSize(SWT.DEFAULT, SWT.DEFAULT, true).x);
        button.setLayoutData(data);
        return button;
    }

    @Override
    public Table getTableControl(final Composite parent) {
        final Table tableControl = super.getTableControl(parent);
        if (tableControl != null) {
            createHeader(tableControl);
        }
        return tableControl;
    }

    private static void createHeader(final Table tableControl) {
        stream(Column.values()).forEach(col -> {
            final TableColumn tc = new TableColumn(tableControl, SWT.LEFT);
            tc.setText(col.getTitle());
            tc.setWidth(col.getWidth());
        });
    }

    // ------------------------------------------------------------------------------------------------------
    // Abstract method implementations
    // ------------------------------------------------------------------------------------------------------

    @Override
    protected void copyTableItem(final TableItem oldItem, final TableItem newItem) {
        newItem.setData(oldItem.getData());
        for (int count = Column.getCount(), i = 0; i < count; i++) {
            newItem.setText(i, oldItem.getText(i));
        }
    }

    @Override
    protected void add() {
        final DBDriverRegistry driverRegistry = DBDriverRegistry.getInstance();
        final DriverEditorDialog driverEditorDialog = new DriverEditorDialog(Display.getDefault().getActiveShell(),
            new UserDriverLocator("", "", emptySet(), "", DBType.DEFAULT, "", "<protocol>://<host>:<port>/<database>",
                "", Origin.USER),
            driverRegistry.getExtensionDriverIds(), driverRegistry.getExtensionDriverNames(), m_driverIds,
            getDriverNamesExcept(null));
        if (driverEditorDialog.open() == Window.OK) {
            final UserDriverLocator driverLocator = driverEditorDialog.getDriverLocator();
            final String driverId = driverLocator.getDriverId();
            m_driverLocators.put(driverId, driverLocator);
            m_driverIds.add(driverId);
            m_removedDriverIds.remove(driverId);
            final Table table = getTable();
            final TableItem tableItem = new TableItem(table, SWT.NONE);
            tableItem
                .setData(new TableItemData(driverLocator.getDriverId(), driverLocator.getDriverName(), Origin.USER));
            tableItem.setText(new String[]{driverLocator.getDriverName(), driverLocator.getDBType().getId(),
                driverLocator.getVersion()});
        }

        selectionChanged();
    }

    @Override
    protected void doLoad() {
        final Table table = super.getTable();
        if (table != null) {
            try {
                final IEclipsePreferences driversNode =
                    InstanceScope.INSTANCE.getNode(DBDriverRegistry.getDriversNodeQualifier());
                final Set<String> driverIds = m_driverIds;
                for (final String driverNodeName : driversNode.childrenNames()) {
                    if (createTableItem(driversNode.node(driverNodeName), Origin.USER, table,
                        table.getItemCount()) != null) {
                        driverIds.add(driverNodeName);
                    }
                }
                loadDefaultDrivers(table);
            } catch (final BackingStoreException exception) {
                LOGGER.error(exception.getMessage(), exception);
            }
        }
    }

    @Override
    protected void doLoadDefault() {
        setPresentsDefaultValue(false);
        m_driverLocators.clear();
        final Set<String> driverIds = m_driverIds;
        m_removedDriverIds.addAll(driverIds);
        driverIds.clear();
        final Table table = super.getTable();
        if (table != null) {
            table.removeAll();
            try {
                loadDefaultDrivers(table);
            } catch (final BackingStoreException exception) {
                LOGGER.error(exception.getMessage(), exception);
            }
        }
    }

    @Override
    protected void doStore() {
        boolean changed = false;
        if (!m_removedDriverIds.isEmpty()) {
            final IEclipsePreferences driversNode =
                InstanceScope.INSTANCE.getNode(DBDriverRegistry.getDriversNodeQualifier());
            for (final Iterator<String> iterator = m_removedDriverIds.iterator(); iterator.hasNext();) {
                try {
                    driversNode.node(iterator.next()).removeNode();
                    iterator.remove();
                } catch (final BackingStoreException exception) {
                    LOGGER.error(exception.getMessage(), exception);
                }
            }
            changed = true;
        }
        final Map<String, UserDriverLocator> driverLocators = m_driverLocators;
        if (!driverLocators.isEmpty()) {
            final String driverNodeQualifierPrefix = getDriverNodeQualifierPrefix();
            for (final UserDriverLocator driverLocator : driverLocators.values()) {
                final String driverId = driverLocator.getDriverId();
                final String driverNodeQualifier = driverNodeQualifierPrefix.concat(driverId);
                final IEclipsePreferences driverNode = InstanceScope.INSTANCE.getNode(driverNodeQualifier);
                final String driverName = driverLocator.getDriverName();
                if (!Objects.equals(driverId, driverName)) {
                    driverNode.put(PREFERENCE_KEY_NAME, driverName);
                }
                driverNode.put(PREFERENCE_KEY_DATABASE_TYPE, driverLocator.getDBType().getId());
                driverNode.put(PREFERENCE_KEY_DESCRIPTION, driverLocator.getDriverDescription());
                driverNode.put(PREFERENCE_KEY_URL_TEMPLATE, driverLocator.getURLTemplate());
                driverNode.put(PREFERENCE_KEY_DRIVER_CLASS, driverLocator.getDriverClassName());
                driverNode.put(PREFERENCE_KEY_VERSION, driverLocator.getVersion());
                final Collection<String> driverPaths = driverLocator.getDriverPaths();
                try {
                    if (driverNode.nodeExists(PREFERENCE_NODE_PATHS)) {
                        driverNode.node(PREFERENCE_NODE_PATHS).removeNode();
                    }
                    final Preferences driverPathsNode = driverNode.node(PREFERENCE_NODE_PATHS);
                    if (!driverPaths.isEmpty()) {
                        int index = 0;
                        for (final String driverPath : driverPaths) {
                            driverPathsNode.put(String.valueOf(index++), driverPath);
                        }
                    }
                } catch (BackingStoreException exception) {
                    LOGGER.error(exception.getMessage(), exception);
                }
            }
            driverLocators.clear();
            changed = true;
        }
        if (changed) {
            DBDriverRegistry.getInstance().registerUserDrivers();
        }
    }

    @Override
    protected void remove() {
        final Table table = getTable();
        final int index = table.getSelectionIndex();
        final TableItem selectedItem = getTable().getItem(index);
        final String driverId = ((TableItemData)selectedItem.getData()).getId();
        m_driverLocators.remove(driverId);
        m_driverIds.remove(driverId);
        m_removedDriverIds.add(driverId);
        table.remove(index);
        // Restore the default if it exists
        final IEclipsePreferences driversNode =
            DefaultScope.INSTANCE.getNode(DBDriverRegistry.getDriversNodeQualifier());
        boolean keepSelection = false;
        try {
            if (driversNode.nodeExists(driverId)
                && createTableItem(driversNode.node(driverId), Origin.USER_DEFAULT, table, index) != null) {
                // The overwritten driver still needs to be removed.
                m_driverIds.add(driverId);
                keepSelection = true;
            }
        } catch (BackingStoreException exception) {
            LOGGER.error(exception.getMessage(), exception);
        }
        table.select(!keepSelection && index >= table.getItemCount() ? index - 1 : index);
        selectionChanged();
    }

    @Override
    protected void selectionChanged() {
        super.selectionChanged();
        final Table table = getTable();
        final int index = table.getSelectionIndex();
        final boolean editable = index > -1;
        m_editButton.setEnabled(editable);
        final boolean removable;
        if (editable) {
            removable = ((TableItemData)table.getItem(index).getData()).getOrigin() == Origin.USER;
        } else {
            removable = false;
        }
        getRemoveButton().setEnabled(removable);
    }

    Set<String> getDriverNamesExcept(final TableItemData selected) {
        final TableItem[] items = getTable().getItems();
        final int itemCount = items.length;
        if (itemCount == 0) {
            return emptySet();
        }
        final Set<String> result = new HashSet<>(itemCount);
        for (final TableItem item : items) {
            final TableItemData data = (TableItemData)item.getData();
            if (selected != data) {
                result.add(data.getName());
            }
        }
        return result;
    }

    private void loadDefaultDrivers(final Table table) throws BackingStoreException {
        final Collection<String> driverIds = m_driverIds;
        final IEclipsePreferences driversNode =
            DefaultScope.INSTANCE.getNode(DBDriverRegistry.getDriversNodeQualifier());
        for (final String driverNodeName : driversNode.childrenNames()) {
            if (!driverIds.contains(driverNodeName)) {
                if (createTableItem(driversNode.node(driverNodeName), Origin.USER_DEFAULT, table,
                    table.getItemCount()) != null) {
                    driverIds.add(driverNodeName);
                }
            }
        }
    }
}
