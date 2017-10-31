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
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.DisposeEvent;
import org.eclipse.swt.events.DisposeListener;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.events.SelectionListener;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.DirectoryDialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.database.DatabaseDriverLoader;
import org.knime.database.api.DBType;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.ui.DriverEditorDialog;
import org.knime.database.ui.data.SettableDriverLocator;

/**
 *
 * @author Tamas_Pacsay
 */
public class DatabaseDriverTableEditor extends TableEditor {

    /**
     * The m_width of columns in the table.
     */
    private static final int TABLE_COLUMN_WIDTH = 70;

    private static final String[][] DUMMY_RESULT = {{"Name 1", "DB Type 1", "Version 1"},
        {"Name 2", "DB Type 2", "Version 2"}, {"Name 3", "DB Type 3", "Version 3"}};

    private final Map<String, SettableDriverLocator> m_registeredDriverMap;

    /**
     * Enum to reference columns + some column specific data in drivers' table
     *
     * Could be read later from properties as well.
     *
     * @author Tamas_Pacsay
     */
    public enum Columns {
            /**
             * Title and m_index of the first column
             */
            NAME("Name", 0, TABLE_COLUMN_WIDTH),
            /**
             * Title and m_index of the second column
             */
            DBTYPE("DB Type", 1, TABLE_COLUMN_WIDTH),
            /**
             * Title and m_index of the third column
             */
            VERSION("Version", 2, TABLE_COLUMN_WIDTH);

        private String m_title;

        private int m_index;

        private int m_width;

        Columns(final String newTitle, final int newIndex, final int newWidth) {
            m_title = newTitle;
            m_index = newIndex;
            m_width = newWidth;
        }

        /**
         * @return the m_title of the column
         */
        public String getTitle() {
            return m_title;
        }

        /**
         * @return the order of the column
         */
        public int getIndex() {
            return m_index;
        }

        /**
         * @return the preferred m_width of the column
         */
        public int getWidth() {
            return m_width;
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabaseDriverTableEditor.class);

    private static final String SELECT_DIRECTORY_WITH_JDBC_DRIVER_FILES_TITLE =
        "Select directory with JDBC driver files";

    private static final String EDIT_LABEL = "Edit";

    private static final String VALUE_SPLIT = ";";

    private final FieldEditorPreferencePage m_page;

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

        m_registeredDriverMap = new HashMap<>();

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

        LOGGER.debug("getButtonBoxControl()");

        Composite buttonComposite = new Composite(parent, SWT.NULL);
        GridLayout layout = new GridLayout();
        layout.marginWidth = 0;
        buttonComposite.setLayout(layout);

        if (m_editButton == null) {
            m_editButton = createPushButton(buttonComposite, EDIT_LABEL);
            m_editButton.setEnabled(true);

            SelectionListener editFileLsnr = new EditListener();/* {
                @Override
                public void widgetSelected(final SelectionEvent e) {
                    LOGGER.debug("getButtonBoxControl() : " + EDIT_LABEL);

                    TableItem[] selection = getTable().getSelection();

                    if (selection != null && selection.length == 1) {
                        String driverName = selection[0].getText(Columns.NAME.getIndex());
                        LOGGER.debug("getButtonBoxControl() : selected : driverName=" + driverName);

                        SettableDriverLocator selectedSettableDriverLocator = m_registeredDriverMap.get(driverName);

                        Shell someShell = Display.getDefault().getActiveShell();
                        DriverEditorDialog driverEditorDialog = new DriverEditorDialog(someShell, selectedSettableDriverLocator, false);

                        int buttonPressed = driverEditorDialog.open();

                        if (buttonPressed == Window.OK) {
                            SettableDriverLocator editedSettableDriverLocator = driverEditorDialog.getSettableDriverLocator();
                            // TODO : pt++ : if newly created, check if name is unique. If not pop up dialog once again
                            LOGGER.debug( "getButtonBoxControl() : editedSettableDriverLocator = " + editedSettableDriverLocator);

                            m_registeredDriverMap.remove(driverName);
                            m_registeredDriverMap.put(editedSettableDriverLocator.getDriverName(), editedSettableDriverLocator);
                        }
                    }
                }
            };*/

            m_editButton.addSelectionListener(editFileLsnr); // TODO : pt++ : in a separate function add listeners to Add / Remove as well

//            Button addButton =  getAddButton();
//
//            if ( addButton != null && !addButton.isDisposed() ) {
//                SelectionListener newFilelistener = new NewListener();
//                addButton.addSelectionListener( newFilelistener);
//            }

            Composite buttonBoxControl = super.getButtonComposite(buttonComposite);

            buttonBoxControl.addDisposeListener(new DisposeListener() {
                @Override
                public void widgetDisposed(final DisposeEvent event) {
                    m_editButton = null;
                }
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
        LOGGER.debug("getTableControl()");

        final Table tableControl = super.getTableControl(parent);

        if (tableControl != null) {
            LOGGER.debug("getTableControl() : tableControl != null -> createHeader()");

            createHeader(tableControl);
        }

        return tableControl;
    }

    private void createHeader(final Table tableControl) {
        LOGGER.debug("createHeader() :");

        Arrays.stream(Columns.values()).forEach(col -> {
            TableColumn tc = new TableColumn(tableControl, SWT.LEFT);
            tc.setText(col.getTitle());
            tc.setWidth(col.getWidth());
            LOGGER.debug("createHeader() :" + col.getTitle());
        });
    }

    @Override
    protected String createString(final String[][] string) {
        StringBuilder res = new StringBuilder();
        for (int i = 0; i < string.length; i++) {
            if (i > 0) {
                res.append(VALUE_SPLIT);
            }
            res.append(string[i]);
        }
        return res.toString();
    }

    @Override
    public String[][] parseString(final String string) {
        LOGGER.debug("parseString() - dummy returned");

        Properties dbSpecificProperties = new Properties();
        dbSpecificProperties.put("propertyKey1", "propertyValue1");
        dbSpecificProperties.put("propertyKey2", "propertyValue2");
        dbSpecificProperties.put("propertyKey3", "propertyValue3");
        KNIMEDBProperties knimedbProperties =
            new KNIMEDBProperties(1, "identifierQuoteString", new SQLQuery("Some dummy query"), dbSpecificProperties);
        JdbcProperties jdbcProperties = new JdbcProperties(dbSpecificProperties);

        Stream.of(DUMMY_RESULT)
            .forEach(drvEntry -> m_registeredDriverMap.put(drvEntry[0],
                new SettableDriverLocator(drvEntry[0], new String[]{"File 1", "File 2"}, "XXXX",
                    new DBType(drvEntry[1]), "Description", "jdbc:oracle:<drivertype>:@<database>", "1502",
                    knimedbProperties, jdbcProperties)));

        return DUMMY_RESULT;
    }

    // ------------------------------------------------------------------------------------------------------
    // Abstract method implementations
    // ------------------------------------------------------------------------------------------------------

    @Override
    protected void addPressed() {
        LOGGER.debug("addPressed()");
        // ------------------------------------------------------------------------------------------------------------------
        LOGGER.debug("NewListener::widgetSelected() : " + EDIT_LABEL);

        // TODO : properties must be set with some reasonable data (from extension point ?).
        Properties emptyroperties = new Properties();
        KNIMEDBProperties knimedbProperties = new KNIMEDBProperties( 0, "", new SQLQuery( "Some dummy query"), emptyroperties);
        JdbcProperties jdbcProperties = new JdbcProperties( emptyroperties);

        SettableDriverLocator newSettableDriverLocator = new SettableDriverLocator( "", new String[0], "", DBType.DEFAULT, "", "", "", knimedbProperties, jdbcProperties);

        Shell someShell = Display.getDefault().getActiveShell();
        DriverEditorDialog driverEditorDialog = new DriverEditorDialog(someShell, newSettableDriverLocator, true);

        int buttonPressed = driverEditorDialog.open();

        if ( m_registeredDriverMap.containsKey(driverEditorDialog.getSettableDriverLocator().getDriverName()) ) {
            while ( buttonPressed == Window.OK && m_registeredDriverMap.containsKey(driverEditorDialog.getSettableDriverLocator().getDriverName()) ) {
    //            driverEditorDialog = new DriverEditorDialog(someShell, newSettableDriverLocator, true);
    //            buttonPressed = driverEditorDialog.open();
                if(driverEditorDialog.getShell() != null && !driverEditorDialog.getShell().isDisposed()) {
                    driverEditorDialog.getShell().setVisible( true);
                }

                if (m_registeredDriverMap.containsKey(driverEditorDialog.getSettableDriverLocator().getDriverName())) {
                    Status status = new Status(IStatus.ERROR, "Error", 0, "Driver with name " + driverEditorDialog.getSettableDriverLocator().getDriverName() + " already exists.", null);
                    ErrorDialog.openError( Display.getCurrent().getActiveShell(), "Error", "The new driver could not be added.", status);

                }
            }
        }

        if (buttonPressed == Window.OK) {
            SettableDriverLocator editedSettableDriverLocator = driverEditorDialog.getSettableDriverLocator();
            // TODO : pt++ : if newly created, check if name is unique. If not pop up dialog once again
            LOGGER.debug( "NewListener::widgetSelected() : new driver added = " + editedSettableDriverLocator.getDriverName());

            if ( !m_registeredDriverMap.containsKey( editedSettableDriverLocator.getDriverName())) {
                m_registeredDriverMap.put(editedSettableDriverLocator.getDriverName(), editedSettableDriverLocator);

                Table table = getTable();

                TableItem tableItem = new TableItem(table, SWT.NONE);
                tableItem.setText(new String[]{editedSettableDriverLocator.getDriverName(), "???", editedSettableDriverLocator.getDBType().getName()});
            }
        }

        selectionChanged();
    }

    @Override
    protected void removePressed() {
        LOGGER.debug("removePressed()");

        super.removePressed();
    }

    @Override
    protected void doLoad() {
        LOGGER.debug("doLoad() : ");
        final Table table = super.getTable();

        if (table != null) {
            LOGGER.debug("doLoad() : table != null");
            addDummyContent(table);
        }
    }

    private void addDummyContent(final Table table) {
        LOGGER.debug("addDummyContent() : ");

        for (String[] oneEntry : DUMMY_RESULT) {
            TableItem itemName = new TableItem(table, SWT.NONE);
            itemName.setText(new String[]{oneEntry[0], oneEntry[1], oneEntry[2]});
        }
    }

    @Override
    protected void doLoadDefault() {
        LOGGER.debug("doLoadDefault() : ");
        final Table table = super.getTable();

        if (table != null) {
            LOGGER.debug("doLoadDefault() : m_commandTableControl != null");
            table.removeAll();
            addDummyDefaultContent(table);
        }
    }

    private void addDummyDefaultContent(final Table table) {
        LOGGER.debug("addDummyDefaultContent() : ");
        for (int i = 0; i < 5; i++) {
            TableItem itemName = new TableItem(table, SWT.NONE);
            itemName.setText(new String[]{"Default " + Columns.NAME.getTitle() + i,
                "Default " + Columns.DBTYPE.getTitle() + i, "Default " + Columns.VERSION.getTitle() + i});
        }
    }

    @Override
    protected void doStore() {
        LOGGER.debug("doStore() : -> super.getTable()");
        final Table table = super.getTable();

        if (table != null) {
            LOGGER.debug("doStore() : table != null");
            for (TableItem item : table.getItems()) {
                LOGGER.debug("doStore() : " + item.getText());
            }
        }
    }

    class EditListener extends SelectionAdapter {

        @Override
        public void widgetSelected(final SelectionEvent e) {
            LOGGER.debug("EditListener::widgetSelected() : " + EDIT_LABEL);

            TableItem[] selection = getTable().getSelection();

            if (selection != null && selection.length == 1) {
                String driverName = selection[0].getText(Columns.NAME.getIndex());
                LOGGER.debug("EditListener::widgetSelected() : driverName=" + driverName);

                SettableDriverLocator selectedSettableDriverLocator = m_registeredDriverMap.get(driverName);

                Shell someShell = Display.getDefault().getActiveShell();
                DriverEditorDialog driverEditorDialog = new DriverEditorDialog(someShell, selectedSettableDriverLocator, false);

                int buttonPressed = driverEditorDialog.open();

                if (buttonPressed == Window.OK) {
                    SettableDriverLocator editedSettableDriverLocator = driverEditorDialog.getSettableDriverLocator();

                    LOGGER.debug( "EditListener::widgetSelected() : editedSettableDriverLocator = " + editedSettableDriverLocator);

                    m_registeredDriverMap.remove(driverName);
                    m_registeredDriverMap.put(editedSettableDriverLocator.getDriverName(), editedSettableDriverLocator);

                    selection[0].setText(Columns.VERSION.getIndex(), "???");
                    selection[0].setText(Columns.DBTYPE.getIndex(), editedSettableDriverLocator.getDBType().getName());
                }
            }
        }
    }
/*
    class NewListener extends SelectionAdapter {

        @Override
        public void widgetSelected(final SelectionEvent e) {
            LOGGER.debug("NewListener::widgetSelected() : " + EDIT_LABEL);

            // TODO : properties must be set with some reasonable data (from extension point ?).
            Properties emptyroperties = new Properties();
            KNIMEDBProperties knimedbProperties = new KNIMEDBProperties( 0, "", new SQLQuery( "Some dummy query"), emptyroperties);
            JdbcProperties jdbcProperties = new JdbcProperties( emptyroperties);

            SettableDriverLocator newSettableDriverLocator = new SettableDriverLocator( "", new String[0], "", new DBType(""), "", "", "", knimedbProperties, jdbcProperties);

            Shell someShell = Display.getDefault().getActiveShell();
            DriverEditorDialog driverEditorDialog = new DriverEditorDialog(someShell, newSettableDriverLocator, true);

            int buttonPressed = driverEditorDialog.open();

            while ( buttonPressed == Window.OK && m_registeredDriverMap.containsKey(driverEditorDialog.getSettableDriverLocator().getDriverName()) ) {
//                driverEditorDialog = new DriverEditorDialog(someShell, newSettableDriverLocator, true);
//                buttonPressed = driverEditorDialog.open();
                if(driverEditorDialog.getShell() != null && !driverEditorDialog.getShell().isDisposed()) {
                    driverEditorDialog.getShell().setVisible( true);
                }

                if (m_registeredDriverMap.containsKey(driverEditorDialog.getSettableDriverLocator().getDriverName())) {
                    Status status = new Status(IStatus.ERROR, "Error", 0, "Driver with name " + driverEditorDialog.getSettableDriverLocator().getDriverName() + " already exists.", null);
                    ErrorDialog.openError( Display.getCurrent().getActiveShell(), "Error", "The new driver could not be added.", status);

                }
            }

//            if (buttonPressed == Window.OK) {
//                SettableDriverLocator editedSettableDriverLocator = driverEditorDialog.getSettableDriverLocator();
//                // TODO : pt++ : if newly created, check if name is unique. If not pop up dialog once again
//                LOGGER.debug( "NewListener::widgetSelected() : new driver added = " + editedSettableDriverLocator.getDriverName());
//
//                if ( !m_registeredDriverMap.containsKey( editedSettableDriverLocator.getDriverName())) {
//                    m_registeredDriverMap.put(editedSettableDriverLocator.getDriverName(), editedSettableDriverLocator);
//                }
//            }
        }
    }
*/
}