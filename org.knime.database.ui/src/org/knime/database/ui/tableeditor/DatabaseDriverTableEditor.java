/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Oct 10, 2017 (Tamas_Pacsay): created
 */
package org.knime.database.ui.tableeditor;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.DirectoryDialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.ui.preferences.ScopedPreferenceStore;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.database.DatabaseDriverLoader;
import org.knime.database.DBType;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.ui.DatabaseUIPlugin;
import org.knime.database.ui.DriverEditorDialog;
import org.knime.database.ui.data.MutableDriverLocator;
import org.knime.workbench.core.KNIMECorePlugin;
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
            NAME("Name", TABLE_COLUMN_WIDTH),
            /**
             * Title and m_index of the second column
             */
            DBTYPE("DB Type", TABLE_COLUMN_WIDTH),
            /**
             * Title and m_index of the third column
             */
            VERSION("Version", TABLE_COLUMN_WIDTH);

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

    private class EditListener extends SelectionAdapter {
        EditListener() {
            // Visibility.
        }

        @Override
        public void widgetSelected(final SelectionEvent event) {
            TableItem[] selection = getTable().getSelection();
            if (selection != null && selection.length == 1) {
                MutableDriverLocator driverLocator =
                    m_driverLocators.computeIfAbsent(selection[0].getText(Column.NAME.ordinal()), driverName -> {
                        final IEclipsePreferences driverNode =
                            InstanceScope.INSTANCE.getNode(getDriverNodeQualifierPrefix().concat(driverName));
                        final MutableDriverLocator locator =
                            new MutableDriverLocator(driverName, driverNode.get(PREFERENCE_KEY_DRIVER_CLASS, ""),
                                new DBType(driverNode.get(PREFERENCE_KEY_DATABASE_TYPE, "")),
                                driverNode.get(PREFERENCE_KEY_DESCRIPTION, ""),
                                driverNode.get(PREFERENCE_KEY_URL_TEMPLATE, ""), null);
                        try {
                            if (driverNode.nodeExists("paths")) {
                                final Preferences driverPathsNode = driverNode.node("paths");
                                final String[] keys = driverPathsNode.keys();
                                if (keys.length > 0) {
                                    final Map<Integer, String> paths = new TreeMap<>();
                                    for (final String key : keys) {
                                        final Integer index;
                                        try {
                                            index = Integer.valueOf(key);
                                        } catch (final NumberFormatException exception) {
                                            LOGGER.error("Invalid driver path key.", exception);
                                            continue;
                                        }
                                        final String path = driverPathsNode.get(key, "");
                                        if (!path.isEmpty()) {
                                            if (null != paths.putIfAbsent(index, path)) {
                                                LOGGER.error("Multiple values for the same database driver path index."
                                                    + " The first value is retained.");
                                            }
                                        }
                                    }
                                    locator.setDriverPaths(paths.values());
                                }
                            }
                        } catch (final BackingStoreException exception) {
                            LOGGER.error("Database driver paths for driver \"" + driverName + "\" could not be loaded.",
                                exception);
                        }
                        return locator;
                    });
                DriverEditorDialog driverEditorDialog =
                    new DriverEditorDialog(Display.getDefault().getActiveShell(), driverLocator, false);
                int buttonPressed = driverEditorDialog.open();
                if (buttonPressed == Window.OK) {
                    selection[0].setText(Column.DBTYPE.ordinal(), driverLocator.getDBType().getName());
                    // TODO: This should come from JDBC after the driver is loaded.
                    selection[0].setText(Column.VERSION.ordinal(), "");
                }
            }
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabaseDriverTableEditor.class);

    private static final String PREFERENCE_KEY_DATABASE_TYPE = "database_type";

    private static final String PREFERENCE_KEY_DESCRIPTION = "description";

    private static final String PREFERENCE_KEY_DRIVER_CLASS = "driver_class";

    private static final String PREFERENCE_KEY_URL_TEMPLATE = "url_template";

    private static final String PREFERENCE_KEY_VERSION = "version";

    private static final String PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE = "/database";

    private static final String PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE_DRIVERS =
        PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE + "/drivers";

    /**
     * The width of the {@linkplain Column columns} in the table.
     */
    private static final int TABLE_COLUMN_WIDTH = 70;

    private static final String LABEL_EDIT = "Edit";

    private static final String SELECT_DIRECTORY_WITH_JDBC_DRIVER_FILES_TITLE =
        "Select directory with JDBC driver files";

    private final FieldEditorPreferencePage m_page;

    private final Set<String> m_removedDriverNames = new HashSet<>();

    private final Map<String, MutableDriverLocator> m_driverLocators = new HashMap<>();

    /**
     * The last path, or <code>null</code> if none.
     */
    private String m_lastPath;

    private Button m_editButton;

    /**
     * @param name name of the dialog
     * @param labelText label
     * @param parent parent composite
     * @param page the preference page for error setting
     */
    public DatabaseDriverTableEditor(final String name, final String labelText, final Composite parent,
        final FieldEditorPreferencePage page) {
        super(name, labelText, parent);
        m_page = page;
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
        Composite buttonComposite = new Composite(parent, SWT.NULL);
        GridLayout layout = new GridLayout();
        layout.marginWidth = 0;
        buttonComposite.setLayout(layout);
        if (m_editButton == null) {
            m_editButton = createPushButton(buttonComposite, LABEL_EDIT);
            m_editButton.setEnabled(true);
            m_editButton.addSelectionListener(new EditListener());
            Composite buttonBoxControl = super.getButtonComposite(buttonComposite);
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
     * @return the {@link String} of the selected jar or <code>null</code>
     */
    protected String selectNewJarFile() {
        FileDialog dialog = new FileDialog(Display.getDefault().getActiveShell());
        dialog.setFilterExtensions(new String[]{"*.jar", "*.zip"});

        String fileName = dialog.open();

        return fileName;
    }

    @Override
    protected String getNewInputObject() {
        final DirectoryDialog dialog = new DirectoryDialog(getShell(), SWT.SHEET);

        dialog.setMessage(SELECT_DIRECTORY_WITH_JDBC_DRIVER_FILES_TITLE);
        if (m_lastPath != null) {
            if (new File(m_lastPath).exists()) {
                dialog.setFilterPath(m_lastPath);
            }
        }
        String dir = dialog.open();
        if (dir != null) {
            dir = dir.trim();
            if (dir.length() == 0) {
                return null;
            }
            m_lastPath = dir;
        }
        try {
            DatabaseDriverLoader.loadDriver(new File(dir));
            return dir;
        } catch (IOException ioe) {
            m_page.setErrorMessage(ioe.getMessage());
            return null;
        }
    }

    /**
     * Helper method to create a push button.
     *
     * @param parent the parent control
     * @param key the resource name used to supply the button's label text
     * @return Button
     */
    private Button createPushButton(final Composite parent, final String key) {
        Button button = new Button(parent, SWT.PUSH);
        button.setText(key);
        button.setFont(parent.getFont());
        GridData data = new GridData(GridData.FILL_HORIZONTAL);
        int widthHint = convertHorizontalDLUsToPixels(button, IDialogConstants.BUTTON_WIDTH);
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

    private void createHeader(final Table tableControl) {
        Arrays.stream(Column.values()).forEach(col -> {
            TableColumn tc = new TableColumn(tableControl, SWT.LEFT);
            tc.setText(col.getTitle());
            tc.setWidth(col.getWidth());
        });
    }

    // ------------------------------------------------------------------------------------------------------
    // Abstract method implementations
    // ------------------------------------------------------------------------------------------------------

    @Override
    protected void copyTableItem(final TableItem oldItem, final TableItem newItem) {
        for (int count = Column.getCount(), i = 0; i < count; i++) {
            newItem.setText(i, oldItem.getText(i));
        }
    }

    @Override
    protected void add() {
        // TODO : properties must be set with some reasonable data (from extension point ?).
        // (Answer: From the connection manager and from programmatically added drivers.)
        DriverEditorDialog driverEditorDialog = new DriverEditorDialog(Display.getDefault().getActiveShell(),
            new MutableDriverLocator("", "", DBType.DEFAULT, "", "", new JdbcProperties(new Properties())), true);
        int buttonPressed = driverEditorDialog.open();
        // FIXME: This does not work. It needs to be checked on the dialog, not here.
        if (m_driverLocators.containsKey(driverEditorDialog.getSettableDriverLocator().getDriverName())) {
            while (buttonPressed == Window.OK
                && m_driverLocators.containsKey(driverEditorDialog.getSettableDriverLocator().getDriverName())) {
                if (driverEditorDialog.getShell() != null && !driverEditorDialog.getShell().isDisposed()) {
                    driverEditorDialog.getShell().setVisible(true);
                }

                if (m_driverLocators.containsKey(driverEditorDialog.getSettableDriverLocator().getDriverName())) {
                    Status status = new Status(IStatus.ERROR, "Error", 0, "Driver with name "
                        + driverEditorDialog.getSettableDriverLocator().getDriverName() + " already exists.", null);
                    ErrorDialog.openError(Display.getCurrent().getActiveShell(), "Error",
                        "The new driver could not be added.", status);

                }
            }
        }

        if (buttonPressed == Window.OK) {
            final MutableDriverLocator driverLocator = driverEditorDialog.getSettableDriverLocator();
            final String driverName = driverLocator.getDriverName();
            m_driverLocators.put(driverName, driverLocator);
            m_removedDriverNames.remove(driverName);
            Table table = getTable();
            TableItem tableItem = new TableItem(table, SWT.NONE);
            tableItem.setText(new String[]{driverName, driverLocator.getDBType().getName(),
                driverLocator.getDBType().getDescription()});
        }

        selectionChanged();
    }

    @Override
    protected void doLoad() {
        final Table table = super.getTable();
        if (table != null) {
            final IEclipsePreferences driversNode = InstanceScope.INSTANCE.getNode(getDriversNodeQualifier());
            try {
                for (final String driverNodeName : driversNode.childrenNames()) {
                    final Preferences driverNode = driversNode.node(driverNodeName);
                    // It would be an overkill creating the full objects here.
                    // If needed, invalid elements could be filtered.
                    new TableItem(table, SWT.NONE).setText(new String[]{driverNodeName,
                        driverNode.get(PREFERENCE_KEY_DATABASE_TYPE, ""), driverNode.get(PREFERENCE_KEY_VERSION, "")});
                }
            } catch (final BackingStoreException exception) {
                // TODO: Pop-up?
                LOGGER.error(exception.getMessage(), exception);
            }
        }
    }

    @Override
    protected void doLoadDefault() {
        final Table table = super.getTable();
        if (table != null) {
            table.removeAll();
            addDummyDefaultContent(table);
        }
    }

    @Override
    protected void doStore() {
        boolean changed = false;
        if (!m_removedDriverNames.isEmpty()) {
            final IEclipsePreferences driversNode = InstanceScope.INSTANCE.getNode(getDriversNodeQualifier());
            for (final Iterator<String> iterator = m_removedDriverNames.iterator(); iterator.hasNext();) {
                try {
                    driversNode.node(iterator.next()).removeNode();
                    iterator.remove();
                } catch (final BackingStoreException exception) {
                    LOGGER.error(exception.getMessage(), exception);
                }
            }
            changed = true;
        }
        if (!m_driverLocators.isEmpty()) {
            final String driverNodeQualifierPrefix = getDriverNodeQualifierPrefix();
            for (final MutableDriverLocator driverLocator : m_driverLocators.values()) {
                final String driverNodeQualifier = driverNodeQualifierPrefix.concat(driverLocator.getDriverName());
                final ScopedPreferenceStore driverPreferenceStore =
                    new ScopedPreferenceStore(InstanceScope.INSTANCE, driverNodeQualifier);
                driverPreferenceStore.setValue(PREFERENCE_KEY_DATABASE_TYPE, driverLocator.getDBType().getName());
                driverPreferenceStore.setValue(PREFERENCE_KEY_DESCRIPTION, driverLocator.getDriverDescription());
                driverPreferenceStore.setValue(PREFERENCE_KEY_URL_TEMPLATE, driverLocator.getUrlTemplate());
                driverPreferenceStore.setValue(PREFERENCE_KEY_DRIVER_CLASS, driverLocator.getDriverClassName());
                final Set<String> driverPaths = driverLocator.getDriverPaths();
                final String driverPathsNodeQualifier = driverNodeQualifier.concat("/paths");
                if (driverPaths.isEmpty()) {
                    try {
                        InstanceScope.INSTANCE.getNode(driverPathsNodeQualifier).removeNode();
                    } catch (BackingStoreException exception) {
                        LOGGER.error(exception.getMessage(), exception);
                    }
                } else {
                    final ScopedPreferenceStore driverPathsPreferenceStore =
                        new ScopedPreferenceStore(InstanceScope.INSTANCE, driverPathsNodeQualifier);
                    int index = 0;
                    for (final String driverPath : driverPaths) {
                        driverPathsPreferenceStore.setValue(String.valueOf(index++), driverPath);
                    }
                }
            }
            changed = true;
        }
        DatabaseUIPlugin.getDefault().registerDrivers();
    }

    @Override
    protected void remove() {
        final Table table = getTable();
        final TableItem selectedItem = getTable().getItem(table.getSelectionIndex());
        final String driverName = selectedItem.getText(Column.NAME.ordinal());
        m_driverLocators.remove(driverName);
        m_removedDriverNames.add(driverName);
        super.remove();
    }

    private void addDummyDefaultContent(final Table table) {
        for (int i = 0; i < 5; i++) {
            TableItem itemName = new TableItem(table, SWT.NONE);
            itemName.setText(new String[]{"Default " + Column.NAME.getTitle() + i,
                "Default " + Column.DBTYPE.getTitle() + i, "Default " + Column.VERSION.getTitle() + i});
        }
    }

    private String getDriverNodeQualifierPrefix() {
        return getDriversNodeQualifier() + '/';
    }

    private String getDriversNodeQualifier() {
        return KNIMECorePlugin.getDefault().getBundle().getSymbolicName()
            .concat(PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE_DRIVERS);
    }
}
