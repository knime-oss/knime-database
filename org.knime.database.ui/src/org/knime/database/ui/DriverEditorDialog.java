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

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.ProgressMonitorDialog;
import org.eclipse.jface.dialogs.TrayDialog;
import org.eclipse.swt.SWT;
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

    private final boolean m_newDriver; // In case of a new driver the user can edit the drivers' name

    private final SettableDriverLocator m_settableDriverLocator;

    private String m_currFolder = ".";

    private Combo classListCombo;

    private Button findClassButton;

    private Combo dBTypeCombo;

    private Text driverNameText;

    private Text driverDescText;

    private Text driverClassText;

    private Text driverURLText;

    private Text defaultPortText;
    //    private Button embeddedDriverCheck;

    /**
     * @param shell the parent object
     * @param driverLocator the data to create / edit
     * @param iniNewDriver creation of a new driver / modification of an existing driver (in latter case the user cannot
     *            change the drivers' name)
     */
    public DriverEditorDialog(final Shell shell, final SettableDriverLocator driverLocator,
        final boolean iniNewDriver) {
        super(shell); // pt++ : at first glance shell goes up to Dialog (and not Window) in the inheritance chain : Window::getShell() might not return this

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
        onChangeProperty();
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
        TabItem knimePropsTab = new TabItem(tabFolder, SWT.NONE);
        knimePropsTab.setText("KNIME properties");
        knimePropsTab.setToolTipText("KNIME specific properties");
        // ----------------------------------------------------------------------------------------------
        Group knimePropsGroup = GuiHelper.createControlGroup(tabFolder, "KNIME properties - placeholder", 4, -1, -1); // TODO : pt++ test ONLY / PLACEHOLDER
        // ----------------------------------------------------------------------------------------------
        Button dummyForTest = new Button(knimePropsGroup, SWT.PUSH);
        dummyForTest.setText("DUMMY FOR TEST");

        knimePropsTab.setControl(knimePropsGroup);
    }

    // JDBC PROPERTIES TAB
    private void createJdbcPropertiesTab(final TabFolder tabFolder) {
        TabItem jdbcPropsTab = new TabItem(tabFolder, SWT.NONE);
        jdbcPropsTab.setText("JDBC properties");
        jdbcPropsTab.setToolTipText("JDBC specific properties");
        // ----------------------------------------------------------------------------------------------
        Group jdbcPropsGroup = GuiHelper.createControlGroup(tabFolder, "JDBC properties - placeholder", 4, -1, -1); // TODO : pt++ test ONLY / PLACEHOLDER
        // ----------------------------------------------------------------------------------------------
        jdbcPropsTab.setControl(jdbcPropsGroup);
    }

    // GENERAL TAB
    private void createGeneralTab(final TabFolder tabFolder) {
        Composite generalComposite = new Composite(tabFolder, SWT.NONE); // TODO : pt++ : tabFolder because it accepted only this ...

        GridLayout gridLayout = new GridLayout(8, false);
        //        gridLayout.horizontalSpacing = 5;
        //        gridLayout.verticalSpacing = 5;
        //        gridLayout.marginLeft = 5;
        //        gridLayout.marginTop = 5;
        //        gridLayout.marginRight = 5;
        //        gridLayout.marginBottom = 5;

        generalComposite.setLayout(gridLayout);

        createSettingsGroup(generalComposite);

        // ----------------------------------------------------------------------------------------------
        TabItem generalTabItem = new TabItem(tabFolder, SWT.NONE);
        generalTabItem.setText("General");
        generalTabItem.setToolTipText("General parameters");

        generalTabItem.setControl(generalComposite);
    }

    private void createSettingsGroup(final Composite parent) {
        // Settings **************************************
        Label driverNameLabel = new Label(parent, SWT.NONE);
        driverNameLabel.setText("Driver name :"); //$NON-NLS-1$

        //  They use a lot of this constructor :
        //  GridData (int horizontalAlignment, int verticalAlignment, boolean grabExcessHorizontalSpace, boolean grabExcessVerticalSpace)
        GridData driverNameLabelGridData = new GridData();
        driverNameLabelGridData.horizontalSpan = 1;
        driverNameLabelGridData.horizontalAlignment = GridData.FILL;
        driverNameLabel.setLayoutData(driverNameLabelGridData);

        driverNameText = new Text( parent, SWT.BORDER | SWT.NONE);

        if (m_settableDriverLocator.getDriverName() != null) {
            driverNameText.setText(m_settableDriverLocator.getDriverName());
        }

        GridData driverNameTextGridData = new GridData();
        driverNameTextGridData.horizontalSpan = 3;
        driverNameTextGridData.horizontalAlignment = GridData.FILL;
        driverNameTextGridData.grabExcessHorizontalSpace = true;

        driverNameText.setLayoutData( driverNameTextGridData);

        // ---------------------------------------------------------------------------------------------------------------------------------------------
        //        GridData gridData = new GridData();
        //        gridData.horizontalSpan = 1;
        //        gridData.horizontalAlignment = GridData.BEGINNING;
        //
        //        driverNameText = createLabelText( parent, "Driver name", m_settableDriverLocator.getDriverName(), SWT.BORDER | SWT.NONE, gridData);
        //
        //        driverNameText.setEditable( m_newDriver);
        //
        //        if ( m_newDriver ) {
        //            driverNameText.addModifyListener( new ModifyListener() {
        //                @Override
        //                public void modifyText(final ModifyEvent e) {
        //                    onChangeProperty();
        //                }
        //            });
        //        }
        // -------------------------------------------------------------------------------------------------------------------------------------
        // final Combo providerCombo = createLabelCombo( parent, "Driver Type", SWT.NONE);
        //        createLabel( parent, "Driver Type");
        //
        ////        final Combo providerCombo = new Combo( parent, SWT.BORDER | SWT.READ_ONLY | SWT.DROP_DOWN);
        //
        // DBType dBType = m_settableDriverLocator.getDBType();
        // if ( dBType != null ) {
        //     providerCombo.add( mapNullToEmpty( dBType.getType()));
        // }
        // ---------------------------------------------------------------------------------------------------------------------------------------
        //        Label textLabel = new Label( parent, SWT.NONE);
        Label comboLabel = new Label(parent, SWT.NONE);
        comboLabel.setText("Driver Type : "); //$NON-NLS-1$
        GridData comboLabelGridData = new GridData(); // GridData.FILL_HORIZONTAL
        //        gridData.horizontalAlignment = GridData.FILL;
        comboLabelGridData.horizontalSpan = 2;
        comboLabel.setLayoutData(comboLabelGridData);

        dBTypeCombo = new Combo(parent, SWT.NONE);
        GridData dBTypeComboGridData = new GridData();
        dBTypeComboGridData.horizontalSpan = 2;
        dBTypeCombo.setLayoutData( dBTypeComboGridData); // GridData.HORIZONTAL_ALIGN_BEGINNING

        DBType dBType = m_settableDriverLocator.getDBType();

        if (dBType != null) {
            dBTypeCombo.add(GuiHelper.mapNullToEmpty(dBType.getType()));
        }

        //--------------------------------------------------------------------------------------------------------------------------------
        Label uRlTemplateLabel = new Label(parent, SWT.NONE);
        uRlTemplateLabel.setText("URL template :"); //$NON-NLS-1$
        GridData uRlTemplateLabelGridData = new GridData();
        uRlTemplateLabelGridData.horizontalSpan = 1;
        uRlTemplateLabelGridData.horizontalAlignment = GridData.FILL;
        uRlTemplateLabel.setLayoutData( uRlTemplateLabelGridData);

        driverURLText = new Text(parent, SWT.BORDER | SWT.NONE);

        if (m_settableDriverLocator.getDriverName() != null) {
            driverURLText.setText(" jdbc:oracle:<drivertype>:@<database>"); //+++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
        }

        GridData driverURLTextGridData = new GridData();
        driverURLTextGridData.horizontalSpan = 7;
        driverURLTextGridData.horizontalAlignment = GridData.BEGINNING;
        driverURLTextGridData.grabExcessHorizontalSpace = true;
        driverURLText.setLayoutData( driverURLTextGridData);

        //--------------------------------------------------------------------------------------------------------------------------------
        Label driverDescLabel = new Label(parent, SWT.NONE);
        driverDescLabel.setText("Driver description :"); //$NON-NLS-1$
        GridData driverDescLabelGridData = new GridData();
        driverDescLabelGridData.horizontalSpan = 1;
        driverDescLabelGridData.horizontalAlignment = GridData.BEGINNING;
        driverDescLabel.setLayoutData( driverDescLabelGridData);

        driverDescText = new Text(parent, SWT.BORDER | SWT.NONE);

        if (m_settableDriverLocator.getDriverName() != null) {
            driverDescText.setText(" driver description"); //+++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
        }

        GridData driverDescTextGridData = new GridData();
        driverDescTextGridData.horizontalSpan = 7;
        driverDescTextGridData.horizontalAlignment = GridData.FILL;
        driverDescTextGridData.grabExcessHorizontalSpace = true;

        driverDescText.setLayoutData( driverDescTextGridData);

        //--------------------------------------------------------------------------------------------------------------------------------
        Label defaultPortLabel = new Label(parent, SWT.NONE);
        defaultPortLabel.setText("Default port :"); //$NON-NLS-1$
        GridData defaultPortLabelGridData = new GridData();
        defaultPortLabelGridData.horizontalSpan = 1;
        defaultPortLabelGridData.horizontalAlignment = GridData.BEGINNING;
        driverDescLabel.setLayoutData( defaultPortLabelGridData);

        defaultPortText = new Text(parent, SWT.BORDER | SWT.NONE);

        if (m_settableDriverLocator.getDriverName() != null) {
            defaultPortText.setText( "1521"); //+++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
        }

        GridData defaultPortTextGridData = new GridData();
        defaultPortTextGridData.horizontalSpan = 7;
        driverDescTextGridData.horizontalAlignment = GridData.FILL;

        defaultPortText.setLayoutData( defaultPortTextGridData);

        /*
        gridData = new GridData( GridData.FILL_HORIZONTAL);
        gridData.horizontalSpan = 3;
        driverClassText = createLabelText( parent, "Class name", mapNullToEmpty( m_settableDriverLocator.getDriverClassName()), SWT.BORDER | SWT.NONE, gridData);
        driverClassText.addModifyListener(new ModifyListener() {
            @Override
            public void modifyText(final ModifyEvent e) {
                onChangeProperty();
            }
        });

        driverURLText = createLabelText( parent, "Sample URL", mapNullToEmpty( "jdbc:*sql://HOST/DATABASE"), SWT.BORDER | SWT.NONE, gridData);
        driverURLText.addModifyListener(new ModifyListener() {
            @Override
            public void modifyText(final ModifyEvent e) {
                onChangeProperty();
            }
        });

        if ( true  ) { // TODO : pt++ : not in m_settableDriverLocator should be added
            createLabel( parent, "Website");
            Link urlLabel = createLink( parent, "<a> + m_settableDriverLocator.getWebURL() + </a>", new SelectionAdapter() { // TODO : pt++ Web URL is missing from m_settableDriverLocator
                                                                                                                    @Override
                                                                                                                    public void widgetSelected(final SelectionEvent e) {
                                                                                                                        launchProgram( "driver.getWebURL()"); // TODO : pt++ ^ same goes for this
                                                                                                                    }
                                                                                                                });

            urlLabel.setLayoutData( new GridData(GridData.FILL_HORIZONTAL));
        }

        gridData = new GridData(GridData.FILL_HORIZONTAL);
        defaultPortText = createLabelText( parent, "Default port", mapNullToEmpty( m_settableDriverLocator.getDriverDefaultPort()), SWT.BORDER | SWT.NONE, gridData);
        defaultPortText.setLayoutData(new GridData(SWT.NONE));
        defaultPortText.addModifyListener(new ModifyListener() {
                                                 @Override
                                                 public void modifyText(final ModifyEvent e) {
                                                     onChangeProperty();
                                                 }
                                             });

        driverDescText = createLabelText( parent, "Description", mapNullToEmpty( m_settableDriverLocator.getDriverDescription()), SWT.BORDER | SWT.NONE);
        // TODO : pt++ ^ addModifyListener() ???
        */
       createLibrariesGroup( parent);
    }

    private void createLibrariesGroup(final Composite parent) {

//        Composite libsComposite = new Composite( parent, SWT.NONE);
//        libsComposite.setLayout( new GridLayout( 4, false));
//        GridData librariesGroupGridData = new GridData();
//
//        librariesGroupGridData.horizontalSpan = 8;
//        librariesGroupGridData.horizontalAlignment = GridData.FILL;
//        librariesGroupGridData.grabExcessHorizontalSpace = true;
//
//        libsComposite.setLayoutData( librariesGroupGridData);
        // Additional libraries list
        // Libraries : TODO : pt++ : member variable ???

//        LibrarySelectorComposite librarySelectorComposite = new LibrarySelectorComposite( m_settableDriverLocator.getDriverFiles(), "Libraries", libsComposite, SWT.BORDER | SWT.NONE);
        LibrarySelectorComposite librarySelectorComposite = new LibrarySelectorComposite( m_settableDriverLocator.getDriverFiles(), "Libraries", parent, SWT.BORDER | SWT.NONE);
        GridData librarySelectorCompositeGridData = new GridData();
        librarySelectorCompositeGridData.horizontalSpan = 8;
        librarySelectorCompositeGridData.horizontalAlignment = GridData.FILL;
        librarySelectorCompositeGridData.grabExcessHorizontalSpace = true;

        librarySelectorComposite.setLayoutData( librarySelectorCompositeGridData);

        // Find driver class

//        Composite findClassGroup = new Composite( libsComposite, SWT.TOP);
        Composite findClassGroup = new Composite( parent, SWT.TOP);
        GridLayout gridLayout = new GridLayout(3, false);
        findClassGroup.setLayout( gridLayout);
        GridData findClassGroupGridData = new GridData();
        findClassGroupGridData.horizontalAlignment = GridData.FILL_HORIZONTAL;
        findClassGroupGridData.horizontalSpan = 8;
        findClassGroupGridData.grabExcessHorizontalSpace = true;
        findClassGroup.setLayoutData( findClassGroupGridData);

        // Driver class
        GuiHelper.createLabel(findClassGroup, "Driver class");
        classListCombo = new Combo(findClassGroup, SWT.DROP_DOWN | SWT.READ_ONLY);
        GridData classListComboGridData = new GridData();
        classListComboGridData.horizontalAlignment = GridData.FILL_HORIZONTAL;
        classListComboGridData.grabExcessHorizontalSpace = true;
        classListCombo.setLayoutData( classListComboGridData);
        classListCombo.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(final SelectionEvent e) {
                int selIndex = classListCombo.getSelectionIndex();
                if (selIndex >= 0) {
                    driverClassText.setText(classListCombo.getItem(selIndex));
                }
            }
        });

        classListCombo.setEnabled(true);

        findClassButton = new Button(findClassGroup, SWT.PUSH);
        findClassButton.setText("Find class");
//        findClassButton.addListener(SWT.Selection, new Listener() {
//            @Override
//            public void handleEvent(final Event event) {
//                try { //   \/ TODO : pt++ this is not what I'd expect (wrong)
//                    DriverClassFindJob classFinder = new DriverClassFindJob(m_settableDriverLocator.getDriverFiles(), "java/sql/Driver", true);
//
//                    new ProgressMonitorDialog(getShell()).run(true, true, classFinder);
//
//                    if (classListCombo != null && !classListCombo.isDisposed()) {
//                        java.util.List<String> classNames = classFinder.getDriverClassNames();
//                        classListCombo.setItems(classNames.toArray(new String[classNames.size()]));
//                        classListCombo.setListVisible(true);
//                    }
//
//                } catch (InvocationTargetException e) {
//                    //                    LOGGER.error(e.getTargetException());
//                } catch (InterruptedException e) {
//                    //                    LOGGER.error(e);
//                }
//            }
//        });
        findClassButton.addListener(SWT.Selection, event -> {
                                                                try { //   \/ TODO : pt++ this is not what I'd expect (wrong)
                                                                    DriverClassFindJob classFinder = new DriverClassFindJob(m_settableDriverLocator.getDriverFiles(), "java/sql/Driver", true);

                                                                    new ProgressMonitorDialog(getShell()).run(true, true, classFinder);

                                                                    if (classListCombo != null && !classListCombo.isDisposed()) {
                                                                        java.util.List<String> classNames = classFinder.getDriverClassNames();
                                                                        classListCombo.setItems(classNames.toArray(new String[classNames.size()]));
                                                                        classListCombo.setListVisible(true);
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

        findClassButton.setEnabled(true); // TODO : pt++ : change depending on the content of LibrarySelectorComposite
    }

    private void onChangeProperty() {
        /*
        Button button = getButton(IDialogConstants.OK_ID);

        if (button != null) {
            button.setEnabled( !isEmpty(driverNameText.getText()) && !isEmpty(driverClassText.getText()));
        }
        */
    }

    private void fillControlsFromDataMember() {
        /*
        driverNameText.setText( mapNullToEmpty( m_settableDriverLocator.getDriverName()));


        driverDescText.setText( mapNullToEmpty( m_settableDriverLocator.getDriverDescription()));

        driverClassText.setText( mapNullToEmpty( m_settableDriverLocator.getDriverClassName()));

        driverURLText.setText( "???"); // TODO : pt++ ???

        defaultPortText.setText( mapNullToEmpty( m_settableDriverLocator.getDriverDefaultPort())); //$NON-NLS-1$
        */
        //        embeddedDriverCheck.setSelection(driver.isEmbedded());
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

    @Override
    protected void okPressed() {
        // Set props
        m_settableDriverLocator.setDriverName(driverNameText.getText());
        DBType dBType = new DBType(dBTypeCombo.getText());
        m_settableDriverLocator.setdBType(dBType);

        //        driver.setDescription(notEmpty(driverDescText.getText()));
        //        driver.setDriverClassName(driverClassText.getText());
        //        driver.setSampleURL(driverURLText.getText());
        //        driver.setDriverDefaultPort(defaultPortText.getText());
        //        driver.setEmbedded(embeddedDriverCheck.getSelection());
        ///        driver.setAnonymousAccess(anonymousCheck.getSelection());
        //        driver.setModified(true);
        //
        //        driver.setDriverParameters(driverPropertySource.getProperties());
        //        driver.setConnectionProperties(connectionPropertySource.getProperties());
        //
        //        // Store client homes
        //        if (clientHomesPanel != null) {
        //            driver.setClientHomeIds(clientHomesPanel.getHomeIds());
        //        }

        // Finish
        //        if (provider.getDriver(driver.getId()) == null) {
        //            provider.addDriver(driver);
        //        }
        //        provider.getRegistry().saveDrivers();

        super.okPressed();
    }

    // TODO : pt++ : taken over stuff ****************************************************************************************************************
    // TODO : pt++ : UI specific common methods ------------------------------------------------------------------------------------------------------

    /**
     * @param path
     * @return
     */
    public static boolean launchProgram(final String path) {
        return Program.launch(path);
    }
}