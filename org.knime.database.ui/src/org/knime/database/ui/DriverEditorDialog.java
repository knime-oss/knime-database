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
 *   Oct 12, 2017 (Tamas_Pacsay): created
 */
package org.knime.database.ui;

import java.lang.reflect.InvocationTargetException;
import java.util.Properties;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.ProgressMonitorDialog;
import org.eclipse.jface.dialogs.TrayDialog;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.program.Program;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.MessageBox;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TabFolder;
import org.eclipse.swt.widgets.TabItem;
import org.eclipse.swt.widgets.Text;
import org.knime.database.api.DBType;
import org.knime.database.ui.data.SettableDriverLocator;
import org.knime.database.ui.generalhelper.DriverClassFindJob;
import org.knime.database.ui.guihelper.GuiHelper;

/**
 *
 * @author Tamas_Pacsay
 */
public class DriverEditorDialog extends TrayDialog {

    //    private static final NodeLogger LOGGER = NodeLogger.getLogger(DriverEditorDialog.class);

    /**
     *
     */
    private static final int DRIVER_NAME_TEXT_FIELD_WIDTH = 3;

    private final boolean m_newDriver; // In case of a new driver the user can edit the drivers' name

    private boolean m_contentChanged = false;

    private final SettableDriverLocator m_settableDriverLocator;

    private String m_currFolder = ".";

    private Button m_findClassButton;

    private Combo m_dBTypeCombo;

    private Text m_driverNameText;

    private Text m_driverDescText;

    //    private Text m_driverClassText;

    private Text m_driverURLText;

    private Text m_defaultPortText;

    private Combo m_classListCombo;

    private DatabasePropertiesEditor m_kNimePropertiesEditor;

    private DatabasePropertiesEditor m_jDbcPropertiesEditor;

    private GeneralTabModifyListener m_generalTabModifyListener = new GeneralTabModifyListener();

    private LibrarySelectorComposite m_librarySelectorComposite;

    /**
     * @param shell the parent object
     * @param driverLocator the data to create / edit
     * @param iniNewDriver creation of a new driver / modification of an existing driver (in latter case the user cannot
     *            change the drivers' name)
     */
    public DriverEditorDialog(final Shell shell, final SettableDriverLocator driverLocator,
        final boolean iniNewDriver) {
        super(shell);

        m_settableDriverLocator = new SettableDriverLocator(driverLocator);

        m_newDriver = iniNewDriver;
    }

    /**
     * Gets the result of this dialog.
     *
     * @return the SettableDriverLocator that has been created / modified in this dialog.
     */
    public SettableDriverLocator getSettableDriverLocator() {
        return m_settableDriverLocator;
    }

    @Override
    protected boolean isResizable() {
        return true;
    }

    @Override
    protected Control createContents(final Composite parent) {
        Control ctl = super.createContents(parent);

        return ctl;
    }

    @Override
    protected Control createDialogArea(final Composite parent) {
        final Composite rootComposite = (Composite)super.createDialogArea(parent); // TODO : pt++ : if TabFolder is the root element, is this needed ???

        GridData gridData = new GridData(GridData.FILL_BOTH);

        rootComposite.setLayoutData(gridData);

        TabFolder tabFolder = new TabFolder(rootComposite, SWT.NONE);
        tabFolder.setLayoutData(new GridData(GridData.FILL_BOTH));

        createGeneralTab(tabFolder);

        createKnimePropertiesTab(tabFolder);

        createJdbcPropertiesTab(tabFolder);

        tabFolder.setSelection(0);

        fillControlsFromDataMember();

        m_contentChanged = false;

        return rootComposite;
    }

    @Override
    protected Point getInitialSize() {
        return new Point(600, 600);
    }

    // Set the dialog title
    @Override
    protected void configureShell(final Shell newShell) {
        super.configureShell(newShell);
        newShell.setText("Edit database driver settings for " + m_settableDriverLocator.getDriverName());
    }

    // KNIME PROPERTIES TAB
    private void createKnimePropertiesTab(final TabFolder tabFolder) {
        TabItem knimePropsTabItem = new TabItem(tabFolder, SWT.NONE);
        knimePropsTabItem.setText("KNIME properties");
        knimePropsTabItem.setToolTipText("KNIME specific properties");

        Group knimePropsGroup = GuiHelper.createControlGroup(tabFolder, "", 4, -1, -1);

        m_kNimePropertiesEditor = new DatabasePropertiesEditor("KNIME properties", "KNIME specific properties",
            knimePropsGroup, m_settableDriverLocator.getKNIMEDBProperties().getDBSpecificProperties());

        knimePropsTabItem.setControl(knimePropsGroup);
    }

    // JDBC PROPERTIES TAB
    private void createJdbcPropertiesTab(final TabFolder tabFolder) {
        TabItem jdbcPropsTab = new TabItem(tabFolder, SWT.NONE);
        jdbcPropsTab.setText("JDBC properties");
        jdbcPropsTab.setToolTipText("JDBC specific properties");

        Group jdbcPropsGroup = GuiHelper.createControlGroup(tabFolder, "", 4, -1, -1);

        Properties props = null;

        if (m_settableDriverLocator.getJdbcProperties() != null) {
            props = m_settableDriverLocator.getJdbcProperties().getProperties();
        }

        m_jDbcPropertiesEditor =
            new DatabasePropertiesEditor("KNIME properties", "KNIME specific properties", jdbcPropsGroup, props);

        jdbcPropsTab.setControl(jdbcPropsGroup);
    }

    // GENERAL TAB
    private void createGeneralTab(final TabFolder tabFolder) {
        Composite generalComposite = new Composite(tabFolder, SWT.NONE);

        GridLayout gridLayout = new GridLayout(8, false);

        generalComposite.setLayout(gridLayout);

        createSettingsGroup(generalComposite);

        TabItem generalTabItem = new TabItem(tabFolder, SWT.NONE);
        generalTabItem.setText("General");
        generalTabItem.setToolTipText("General parameters");

        generalTabItem.setControl(generalComposite);
    }

    private void createSettingsGroup(final Composite parent) {
        // Settings **************************************
        Label driverNameLabel = new Label(parent, SWT.NONE);
        driverNameLabel.setText("Driver name :");

        GridData driverNameLabelGridData = new GridData();
        driverNameLabelGridData.horizontalSpan = 1;
        driverNameLabelGridData.horizontalAlignment = GridData.FILL;
        driverNameLabel.setLayoutData(driverNameLabelGridData);

        m_driverNameText = new Text(parent, SWT.BORDER | SWT.NONE);
        m_driverNameText.setEditable(m_newDriver);

        GridData driverNameTextGridData = new GridData();
        driverNameTextGridData.horizontalSpan = DRIVER_NAME_TEXT_FIELD_WIDTH;
        driverNameTextGridData.horizontalAlignment = GridData.FILL;
        driverNameTextGridData.grabExcessHorizontalSpace = true;

        m_driverNameText.setLayoutData(driverNameTextGridData);

        if (m_newDriver) {
            m_driverNameText.addModifyListener(m_generalTabModifyListener);
        }

        // ---------------------------------------------------------------------------------------------------------------------------------------
        Label comboLabel = new Label(parent, SWT.NONE);
        comboLabel.setText("Driver Type : ");
        GridData comboLabelGridData = new GridData();
        comboLabelGridData.horizontalSpan = 2;
        comboLabel.setLayoutData(comboLabelGridData);

        m_dBTypeCombo = new Combo(parent, SWT.NONE | SWT.READ_ONLY);
        GridData dBTypeComboGridData = new GridData();
        dBTypeComboGridData.horizontalSpan = 2;
        m_dBTypeCombo.setLayoutData(dBTypeComboGridData);

        m_dBTypeCombo.addModifyListener(m_generalTabModifyListener);

        //--------------------------------------------------------------------------------------------------------------------------------
        Label driverDescLabel = new Label(parent, SWT.NONE);
        driverDescLabel.setText("Driver description :");

        GridData driverDescLabelGridData = new GridData();
        driverDescLabelGridData.horizontalSpan = 1;
        driverDescLabelGridData.horizontalAlignment = GridData.BEGINNING;
        driverDescLabel.setLayoutData(driverDescLabelGridData);

        m_driverDescText = new Text(parent, SWT.BORDER | SWT.NONE);

        GridData driverDescTextGridData = new GridData();
        driverDescTextGridData.horizontalSpan = 7;
        driverDescTextGridData.horizontalAlignment = GridData.FILL;
        driverDescTextGridData.grabExcessHorizontalSpace = true;

        m_driverDescText.setLayoutData(driverDescTextGridData);

        m_driverDescText.addModifyListener(m_generalTabModifyListener);

        //--------------------------------------------------------------------------------------------------------------------------------
        Label uRlTemplateLabel = new Label(parent, SWT.NONE);
        uRlTemplateLabel.setText("URL template :");
        GridData uRlTemplateLabelGridData = new GridData();
        uRlTemplateLabelGridData.horizontalSpan = 1;
        uRlTemplateLabelGridData.horizontalAlignment = GridData.FILL;
        uRlTemplateLabel.setLayoutData(uRlTemplateLabelGridData);

        m_driverURLText = new Text(parent, SWT.BORDER | SWT.NONE);

        GridData driverURLTextGridData = new GridData();
        driverURLTextGridData.horizontalSpan = 7;
        driverURLTextGridData.horizontalAlignment = GridData.BEGINNING;
        driverURLTextGridData.grabExcessHorizontalSpace = true;
        m_driverURLText.setLayoutData(driverURLTextGridData);

        m_driverURLText.addModifyListener(m_generalTabModifyListener);

        //--------------------------------------------------------------------------------------------------------------------------------
        Label defaultPortLabel = new Label(parent, SWT.NONE);
        defaultPortLabel.setText("Default port :");
        GridData defaultPortLabelGridData = new GridData();
        defaultPortLabelGridData.horizontalSpan = 1;
        defaultPortLabelGridData.horizontalAlignment = GridData.BEGINNING;
        driverDescLabel.setLayoutData(defaultPortLabelGridData);

        m_defaultPortText = new Text(parent, SWT.BORDER | SWT.NONE);

        GridData defaultPortTextGridData = new GridData();
        defaultPortTextGridData.horizontalSpan = 7;
        driverDescTextGridData.horizontalAlignment = GridData.FILL;

        m_defaultPortText.setLayoutData(defaultPortTextGridData);

        m_defaultPortText.addModifyListener(m_generalTabModifyListener);

        createLibrariesGroup(parent);
    }

    private void createLibrariesGroup(final Composite parent) {

        m_librarySelectorComposite = new LibrarySelectorComposite(m_settableDriverLocator.getDriverFiles(), "Libraries",
            parent, SWT.BORDER | SWT.NONE);

        GridData librarySelectorCompositeGridData = new GridData(GridData.FILL, GridData.FILL, true, true);
        librarySelectorCompositeGridData.horizontalSpan = 8;

        m_librarySelectorComposite.setLayoutData(librarySelectorCompositeGridData);

        // Find driver class

        // Driver class
        GuiHelper.createLabel(parent, "Driver class");
        m_classListCombo = new Combo(parent, SWT.DROP_DOWN);
        // ^ will grow only as long : 1.) the layout data enables 2.) the content fits, no longer
        GridData classListComboGridData = new GridData(GridData.FILL, GridData.CENTER, true, false);
        classListComboGridData.horizontalSpan = DRIVER_NAME_TEXT_FIELD_WIDTH;

        m_classListCombo.add("XXXX");
        m_classListCombo.add("YYYYYYYY");
        m_classListCombo.add("ZZZZZZZZZZZZ");
        m_classListCombo.setLayoutData(classListComboGridData);
        m_classListCombo.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(final SelectionEvent e) {
                int selIndex = m_classListCombo.getSelectionIndex();
                if (selIndex >= 0) {
                    // m_driverClassText.setText( m_classListCombo.getItem(selIndex));
                }
            }
        });

        m_findClassButton = new Button(parent, SWT.PUSH);
        m_findClassButton.setText("Find class");
        //        m_findClassButton.addListener(SWT.Selection, new Listener() {
        //            @Override
        //            public void handleEvent(final Event event) {
        //                try { //   \/ TODO : pt++ this is not what I'd expect (wrong)
        //                    DriverClassFindJob classFinder = new DriverClassFindJob(m_settableDriverLocator.getDriverFiles(), "java/sql/Driver", true);
        //
        //                    new ProgressMonitorDialog(getShell()).run(true, true, classFinder);
        //
        //                    if (m_classListCombo != null && !m_classListCombo.isDisposed()) {
        //                        java.util.List<String> classNames = classFinder.getDriverClassNames();
        //                        m_classListCombo.setItems(classNames.toArray(new String[classNames.size()]));
        //                        m_classListCombo.setListVisible(true);
        //                    }
        //
        //                } catch (InvocationTargetException e) {
        //                    //                    LOGGER.error(e.getTargetException());
        //                } catch (InterruptedException e) {
        //                    //                    LOGGER.error(e);
        //                }
        //            }
        //        });
        m_findClassButton.addListener(SWT.Selection, event -> {
            try { //   \/ TODO : pt++ this is not what I'd expect (wrong)
                DriverClassFindJob classFinder =
                    new DriverClassFindJob(m_settableDriverLocator.getDriverFiles(), "java/sql/Driver", true);

                new ProgressMonitorDialog(getShell()).run(true, true, classFinder);

                if (m_classListCombo != null && !m_classListCombo.isDisposed()) {
                    java.util.List<String> classNames = classFinder.getDriverClassNames();
                    m_classListCombo.setItems(classNames.toArray(new String[classNames.size()]));
                    m_classListCombo.setListVisible(true);
                }

            } catch (InvocationTargetException e) {
                //                    LOGGER.error(e.getTargetException());
            } catch (InterruptedException e) {
                //                    LOGGER.error(e);
            }
        });

        changeLibContent();
    }

    @Override
    protected void createButtonsForButtonBar(final Composite parent) {
        createButton(parent, IDialogConstants.OK_ID, IDialogConstants.OK_LABEL, true);
        createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CANCEL_LABEL, false);
    }

    private SettableDriverLocator getSelectedLibrary() {

        // TODO : pt++ : get the content of LibrarySelectorComposite

        //        IStructuredSelection selection = (IStructuredSelection) libTable.getSelection();
        //        if (selection != null && !selection.isEmpty()) {
        //            final Object element = selection.getFirstElement();
        //            if (element instanceof DriverLibraryAbstract) {
        //                return (DriverLibraryAbstract) element;
        //            }
        //        }
        return null;
    }

    private void changeLibContent() {
        //        libTable.setInput(driver.getEnabledDriverLibraries());
        //        boolean hasFiles = false, hasDownloads = false;
        //        for (DBPDriverLibrary library : driver.getDriverLibraries()) {
        //            final File localFile = library.getLocalFile();
        //            hasFiles = hasFiles || (localFile != null && localFile.exists());
        //            if (!hasFiles) {
        //                final Collection<DriverDescriptor.DriverFileInfo> files = driver.getLibraryFiles(library);
        //                if (files != null) {
        //                    for (DriverDescriptor.DriverFileInfo file : files) {
        //                        if (file.getFile() != null && file.getFile().exists()) {
        //                            hasFiles = true;
        //                        }
        //                    }
        //                }
        //            }
        //
        //            if (library.isDownloadable()) {
        //                hasDownloads = true;
        //                break;
        //            }
        //        }

        m_findClassButton.setEnabled(true); // TODO : pt++ : change depending on the content of LibrarySelectorComposite
    }

    private void onChangeProperty() {
        log("DriverEditorDialog::onChangeProperty()");
        m_contentChanged = true;
    }

    private void fillControlsFromDataMember() {
        if (m_settableDriverLocator.getDriverName() != null) {
            m_driverNameText.setText(m_settableDriverLocator.getDriverName());
        }

        DBType dBType = m_settableDriverLocator.getDBType();

        if (dBType != null) {
            m_dBTypeCombo.add(GuiHelper.mapNullToEmpty(dBType.getType()));
            m_dBTypeCombo.select(m_dBTypeCombo.indexOf(dBType.getType()));
        }

        if (m_settableDriverLocator.getDriverDescription() != null) {
            m_driverDescText.setText(m_settableDriverLocator.getDriverDescription());
        }

        if (m_settableDriverLocator.getUrlTemplate() != null) {
            m_driverURLText.setText(m_settableDriverLocator.getUrlTemplate());
        }

        if (m_settableDriverLocator.getDriverDefaultPort() != null) {
            m_defaultPortText.setText(m_settableDriverLocator.getDriverDefaultPort());
        }

        if (m_settableDriverLocator.getDriverClassName() != null) {
            if (m_classListCombo.indexOf(m_settableDriverLocator.getDriverClassName()) != -1) {
                m_classListCombo.setText(m_settableDriverLocator.getDriverClassName());
            }
        }
    }

    @Override
    protected void buttonPressed(final int buttonId) {
        if (buttonId == IDialogConstants.RETRY_ID) {
            fillControlsFromDataMember(); // TODO : pt++ : will this be ever called (== is there a control : IDialogConstants.RETRY_ID)???
        } else {
            super.buttonPressed(buttonId);
        }
    }

    //    private void resetLibraries(final boolean original) {
    //        // Set libraries
    //        Collection<DBPDriverLibrary> newLibList = CommonUtils.copyList(original ? driver.getOrigFiles() : origLibList);
    //        for (DBPDriverLibrary lib : newLibList) {
    //            lib.setDisabled(false);
    //            driver.addDriverLibrary(lib);
    //        }
    //        for (DBPDriverLibrary lib : CommonUtils.copyList(driver.getDriverLibraries())) {
    //            if (!newLibList.contains(lib)) {
    //                driver.removeDriverLibrary(lib);
    //            }
    //        }
    //    }

    /**
     * Returns if whether or not the properties have been changed. The member variable is set when deleting an entry,
     * while the listener carries another variable for item changing : modification / adding.
     *
     * @return if properties have changed ...
     */
    public boolean isContentChanged() {
        boolean contentChanged;

        contentChanged = m_contentChanged;

        if (m_kNimePropertiesEditor != null) {
            contentChanged = contentChanged || m_kNimePropertiesEditor.isContentChanged();
        }

        if (m_jDbcPropertiesEditor != null) {
            contentChanged = contentChanged || m_jDbcPropertiesEditor.isContentChanged();
        }

        if (m_librarySelectorComposite != null) {
            contentChanged = contentChanged || m_librarySelectorComposite.isContentChanged();
        }

        return contentChanged;
    }

    @Override
    protected void okPressed() {
        log("DriverEditorDialog::okPressed() ");

        // Set props
        m_settableDriverLocator.setDriverName(m_driverNameText.getText());
        DBType dBType = new DBType(m_dBTypeCombo.getText());
        m_settableDriverLocator.setdBType(dBType);

        m_settableDriverLocator.setDriverDescription(m_driverDescText.getText());

        m_settableDriverLocator.setUrlTemplate(m_driverURLText.getText());

        m_settableDriverLocator.setDriverDefaultPort(m_defaultPortText.getText());

        m_settableDriverLocator.setDriverFiles(m_librarySelectorComposite.getDriverFiles());

        m_settableDriverLocator.setDriverClassName(m_classListCombo.getText());

        if (m_kNimePropertiesEditor != null && m_kNimePropertiesEditor.isContentChanged()) {
            Properties changedKnimeProperties = m_kNimePropertiesEditor.getProperties();

            m_settableDriverLocator.getKNIMEDBProperties().getDBSpecificProperties().clear();
            m_settableDriverLocator.getKNIMEDBProperties().getDBSpecificProperties().putAll(changedKnimeProperties);
        }

        if (m_jDbcPropertiesEditor != null && m_jDbcPropertiesEditor.isContentChanged()) {
            Properties changedJdbcProperties = m_jDbcPropertiesEditor.getProperties();

            m_settableDriverLocator.getJdbcProperties().getProperties().clear();
            m_settableDriverLocator.getJdbcProperties().getProperties().putAll(changedJdbcProperties);
        }

        super.okPressed();
    }

    // Dialog::cancelPressed()/Dialog::okPressed() calls this after setting returnCode to Window.CANCEL Window.OK
    @Override
    public boolean close() {
        boolean closeDialog = true;
        log("DriverEditorDialog::close() " + getReturnCode()); // Window.CANCEL Window.OK

        if (getReturnCode() != Window.OK) {
            int response = handleCancelEvent();

            if (response != SWT.YES) {
                closeDialog = false;
            } else {
                closeDialog = super.close();
            }
        } else {
            closeDialog = super.close();
        }

        return closeDialog;
    }

    protected int handleCancelEvent() {
        int response = SWT.YES;

        log("DriverEditorDialog::handleCancelEvent() : isContentChanged()=" + isContentChanged());

        if (isContentChanged()) {
            MessageBox messageBox = new MessageBox(getParentShell(), SWT.ICON_QUESTION | SWT.YES | SWT.NO);
            messageBox.setMessage("Data changed. Exit without saving ?");
            messageBox.setText("KNIME - Driver editor dialog");

            response = messageBox.open();
        }

        return response;
    }

    /**
     * @param path
     * @return
     */
    public static boolean launchProgram(final String path) {
        return Program.launch(path);
    }

    private void log(final String logEntry) {
        System.out.println(logEntry);
    }

    class GeneralTabModifyListener implements ModifyListener {
        @Override
        public void modifyText(final ModifyEvent e) {
            onChangeProperty();
        }
    }
}