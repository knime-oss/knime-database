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
import java.util.Collection;
import java.util.Properties;
import java.util.TreeSet;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.ProgressMonitorDialog;
import org.eclipse.jface.dialogs.TrayDialog;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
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
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.agent.impl.DBAgentRegistry;
import org.knime.database.ui.data.MutableDriverLocator;
import org.knime.database.ui.generalhelper.DriverClassFinder;
import org.knime.database.ui.guihelper.GuiHelper;

/**
 *
 * @author Tamas_Pacsay
 */
public class DriverEditorDialog extends TrayDialog {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DriverEditorDialog.class);

    /**
     *
     */
    private static final int DRIVER_NAME_TEXT_FIELD_WIDTH = 3;

    private final boolean m_newDriver; // In case of a new driver the user can edit the drivers' name

    private boolean m_contentChanged = false;

    private final MutableDriverLocator m_driverLocator;

    private Button m_findClassButton;

    private Combo m_dbTypeCombo;

    private Text m_driverNameText;

    private Text m_driverDescText;

    private Text m_driverURLText;

    private Combo m_classListCombo;

    // TODO: This is to be replaced with attributes, not to be a properties table.
    private DatabasePropertiesEditor m_knimePropertiesEditor;

    private DatabasePropertiesEditor m_jDbcPropertiesEditor;

    private GeneralTabModifyListener m_generalTabModifyListener = new GeneralTabModifyListener();

    private LibrarySelectorComposite m_librarySelectorComposite;

    /**
     * @param shell the parent object
     * @param driverLocator the data to create / edit
     * @param newDriver creation of a new driver / modification of an existing driver (in latter case the user cannot
     *            change the drivers' name)
     */
    public DriverEditorDialog(final Shell shell, final MutableDriverLocator driverLocator, final boolean newDriver) {
        super(shell);
        m_driverLocator = driverLocator;
        m_newDriver = newDriver;
    }

    /**
     * Gets the result of this dialog.
     *
     * @return the MutableDriverLocator that has been created / modified in this dialog.
     */
    public MutableDriverLocator getSettableDriverLocator() {
        return m_driverLocator;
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
        final Composite rootComposite = (Composite)super.createDialogArea(parent);
        GridData gridData = new GridData(GridData.FILL_BOTH);
        rootComposite.setLayoutData(gridData);
        TabFolder tabFolder = new TabFolder(rootComposite, SWT.NONE);
        tabFolder.setLayoutData(new GridData(GridData.FILL_BOTH));
        createDriverTab(tabFolder);
        createJdbcPropertiesTab(tabFolder);
        createAdvancedTab(tabFolder);
        tabFolder.setSelection(0);
        fillControlsFromDataMember();
        // TODO: Enable these tabs when they are implemented properly.
        final Control[] controls = tabFolder.getTabList();
        controls[1].setEnabled(false);
        controls[2].setEnabled(false);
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
        newShell.setText("Edit database driver settings for " + m_driverLocator.getDriverName());
    }

    @Override
    protected void createButtonsForButtonBar(final Composite parent) {
        createButton(parent, IDialogConstants.OK_ID, IDialogConstants.OK_LABEL, true);
        createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CANCEL_LABEL, false);
    }

    private void createAdvancedTab(final TabFolder tabFolder) {
        TabItem tab = new TabItem(tabFolder, SWT.NONE);
        tab.setText("Advanced");
        tab.setToolTipText("KNIME specific parameters");
        Group knimePropsGroup = GuiHelper.createControlGroup(tabFolder, "", 4, -1, -1);
        m_knimePropertiesEditor = new DatabasePropertiesEditor("KNIME properties", "KNIME specific properties",
            knimePropsGroup, new Properties());
        tab.setControl(knimePropsGroup);
    }

    private void createDriverTab(final TabFolder tabFolder) {
        Composite generalComposite = new Composite(tabFolder, SWT.NONE);
        GridLayout gridLayout = new GridLayout(8, false);
        generalComposite.setLayout(gridLayout);
        createSettingsGroup(generalComposite);
        TabItem generalTabItem = new TabItem(tabFolder, SWT.NONE);
        generalTabItem.setText("Driver");
        generalTabItem.setToolTipText("General parameters");
        generalTabItem.setControl(generalComposite);
    }

    private void createJdbcPropertiesTab(final TabFolder tabFolder) {
        TabItem tab = new TabItem(tabFolder, SWT.NONE);
        tab.setText("JDBC Parameters");
        tab.setToolTipText("JDBC specific parameters");
        Group jdbcPropsGroup = GuiHelper.createControlGroup(tabFolder, "", 4, -1, -1);
        Properties props = null;
        if (m_driverLocator.getJdbcProperties() != null) {
            props = m_driverLocator.getJdbcProperties().getProperties();
        }
        m_jDbcPropertiesEditor =
            new DatabasePropertiesEditor("KNIME properties", "KNIME specific properties", jdbcPropsGroup, props);
        tab.setControl(jdbcPropsGroup);
    }

    private void createSettingsGroup(final Composite parent) {
        // Name
        Label driverNameLabel = new Label(parent, SWT.NONE);
        driverNameLabel.setText("Name:");

        GridData driverNameLabelGridData = new GridData();
        driverNameLabelGridData.horizontalSpan = 1;
        driverNameLabelGridData.horizontalAlignment = GridData.BEGINNING;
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

        // Database type
        Label comboLabel = new Label(parent, SWT.NONE);
        comboLabel.setText("Database type:");
        GridData comboLabelGridData = new GridData();
        comboLabelGridData.horizontalSpan = 2;
        comboLabel.setLayoutData(comboLabelGridData);

        m_dbTypeCombo = new Combo(parent, SWT.NONE | SWT.READ_ONLY);
        GridData dBTypeComboGridData = new GridData();
        dBTypeComboGridData.horizontalSpan = 2;
        m_dbTypeCombo.setLayoutData(dBTypeComboGridData);

        m_dbTypeCombo.addModifyListener(m_generalTabModifyListener);

        // Description
        Label driverDescLabel = new Label(parent, SWT.NONE);
        driverDescLabel.setText("Description:");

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

        // URL template
        Label urlTemplateLabel = new Label(parent, SWT.NONE);
        urlTemplateLabel.setText("URL template:");
        GridData uRlTemplateLabelGridData = new GridData();
        uRlTemplateLabelGridData.horizontalSpan = 1;
        uRlTemplateLabelGridData.horizontalAlignment = GridData.BEGINNING;
        urlTemplateLabel.setLayoutData(uRlTemplateLabelGridData);

        m_driverURLText = new Text(parent, SWT.BORDER | SWT.NONE);

        GridData driverURLTextGridData = new GridData();
        driverURLTextGridData.horizontalSpan = 7;
        driverURLTextGridData.horizontalAlignment = GridData.FILL;
        driverURLTextGridData.grabExcessHorizontalSpace = true;
        m_driverURLText.setLayoutData(driverURLTextGridData);

        m_driverURLText.addModifyListener(m_generalTabModifyListener);

        createLibrariesGroup(parent);
    }

    private void createLibrariesGroup(final Composite parent) {
        m_librarySelectorComposite = new LibrarySelectorComposite(m_driverLocator.getDriverFiles(), "Libraries",
            parent, SWT.BORDER | SWT.NONE);
        final GridData librarySelectorCompositeGridData = new GridData(GridData.FILL, GridData.FILL, true, true);
        librarySelectorCompositeGridData.horizontalSpan = 8;
        m_librarySelectorComposite.setLayoutData(librarySelectorCompositeGridData);
        // Driver class
        final Label driverClassLabel = new Label(parent, SWT.NONE);
        driverClassLabel.setText("Driver class:");
        driverClassLabel.setLayoutData(new GridData());
        m_classListCombo = new Combo(parent, SWT.DROP_DOWN);
        final GridData classListComboGridData = new GridData(GridData.FILL, GridData.CENTER, true, false);
        classListComboGridData.horizontalSpan = DRIVER_NAME_TEXT_FIELD_WIDTH;
        m_classListCombo.setLayoutData(classListComboGridData);
        m_findClassButton = new Button(parent, SWT.PUSH);
        m_findClassButton.setText("Find driver classes");
        m_findClassButton.addListener(SWT.Selection, event -> loadDriverClassNames());
        changeLibContent();
    }

    private void loadDriverClassNames() {
        try {
            final DriverClassFinder classFinder =
                new DriverClassFinder(m_librarySelectorComposite.getDriverFiles());
            new ProgressMonitorDialog(getShell()).run(true, true, classFinder);
            if (m_classListCombo != null && !m_classListCombo.isDisposed()) {
                final String selected = m_classListCombo.getText();
                m_classListCombo.removeAll();
                final Collection<String> driverClassNames = classFinder.getDriverClassNames();
                driverClassNames.forEach(m_classListCombo::add);
                if (driverClassNames.contains(selected)) {
                    m_classListCombo.select(m_classListCombo.indexOf(selected));
                }
            }
        } catch (InvocationTargetException e) {
            LOGGER.error(e.getTargetException());
        } catch (InterruptedException e) {
            LOGGER.error(e);
        }
    }

    private void changeLibContent() {
        m_findClassButton.setEnabled(true);
    }

    private void fillControlsFromDataMember() {
        if (m_driverLocator.getDriverName() != null) {
            m_driverNameText.setText(m_driverLocator.getDriverName());
        }

        // Database type
        DBType dBType = m_driverLocator.getDBType();
        final Collection<String> dbTypeNames = new TreeSet<>(DBAgentRegistry.getInstance().getDBTypeNames());
        final String name = dBType == null ? null : dBType.getName();
        if (name != null) {
            dbTypeNames.add(name);
        }
        m_dbTypeCombo.removeAll();
        for (final String dbTypeName : dbTypeNames) {
            m_dbTypeCombo.add(dbTypeName);
        }
        m_dbTypeCombo.select(m_dbTypeCombo.indexOf(name));

        if (m_driverLocator.getDriverDescription() != null) {
            m_driverDescText.setText(m_driverLocator.getDriverDescription());
        }

        if (m_driverLocator.getUrlTemplate() != null) {
            m_driverURLText.setText(m_driverLocator.getUrlTemplate());
        }

        loadDriverClassNames();
        final String driverClassName = m_driverLocator.getDriverClassName();
        if (driverClassName != null && !driverClassName.isEmpty()) {
            m_classListCombo.select(m_classListCombo.indexOf(driverClassName));
        }
    }

    @Override
    protected void buttonPressed(final int buttonId) {
        if (buttonId == IDialogConstants.RETRY_ID) {
            fillControlsFromDataMember();
        } else {
            super.buttonPressed(buttonId);
        }
    }

    /**
     * Returns if whether or not the properties have been changed. The member variable is set when deleting an entry,
     * while the listener carries another variable for item changing : modification / adding.
     *
     * @return if properties have changed ...
     */
    public boolean isContentChanged() {
        return m_contentChanged || m_knimePropertiesEditor != null && m_knimePropertiesEditor.isContentChanged()
            || m_jDbcPropertiesEditor != null && m_jDbcPropertiesEditor.isContentChanged()
            || m_librarySelectorComposite != null && m_librarySelectorComposite.isContentChanged();
    }

    @Override
    protected void okPressed() {
        // Set props
        m_driverLocator.setDriverName(m_driverNameText.getText());
        DBType dBType = new DBType(m_dbTypeCombo.getText());
        m_driverLocator.setdBType(dBType);

        m_driverLocator.setDriverDescription(m_driverDescText.getText());

        m_driverLocator.setUrlTemplate(m_driverURLText.getText());

        m_driverLocator.setDriverFiles(m_librarySelectorComposite.getDriverFiles());

        m_driverLocator.setDriverClassName(m_classListCombo.getText());

        // TODO: Define the derived attributes.
        //if (m_knimePropertiesEditor != null && m_knimePropertiesEditor.isContentChanged()) {
        //    Properties changedKnimeProperties = m_knimePropertiesEditor.getProperties();
        //    m_driverLocator.getKNIMEDBProperties().getDBSpecificProperties().clear();
        //    m_driverLocator.getKNIMEDBProperties().getDBSpecificProperties().putAll(changedKnimeProperties);
        //}

        if (m_jDbcPropertiesEditor != null && m_jDbcPropertiesEditor.isContentChanged()) {
            Properties changedJdbcProperties = m_jDbcPropertiesEditor.getProperties();

            m_driverLocator.getJdbcProperties().getProperties().clear();
            m_driverLocator.getJdbcProperties().getProperties().putAll(changedJdbcProperties);
        }

        super.okPressed();
    }

    // Dialog::cancelPressed()/Dialog::okPressed() calls this after setting returnCode to Window.CANCEL Window.OK
    @Override
    public boolean close() {
        return (getReturnCode() == Window.OK || confirmCancel() == SWT.YES) && super.close();
    }

    protected int confirmCancel() {
        int response = SWT.YES;
        if (isContentChanged()) {
            MessageBox messageBox = new MessageBox(getParentShell(), SWT.ICON_QUESTION | SWT.YES | SWT.NO);
            messageBox.setMessage("Data changed. Exit without saving?");
            messageBox.setText("KNIME - Driver editor dialog");
            response = messageBox.open();
        }
        return response;
    }

    class GeneralTabModifyListener implements ModifyListener {
        @Override
        public void modifyText(final ModifyEvent e) {
            m_contentChanged = true;
        }
    }
}
