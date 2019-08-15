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

package org.knime.database.ui;

import static java.util.Arrays.asList;
import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.strip;

import java.lang.reflect.InvocationTargetException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.ProgressMonitorDialog;
import org.eclipse.jface.dialogs.TrayDialog;
import org.eclipse.jface.fieldassist.ControlDecoration;
import org.eclipse.jface.fieldassist.FieldDecorationRegistry;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.MessageBox;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TabFolder;
import org.eclipse.swt.widgets.TabItem;
import org.eclipse.swt.widgets.Text;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.driver.DBDriverDefinition.Origin;
import org.knime.database.driver.UserDriverLocator;
import org.knime.database.ui.generalhelper.DriverClassFinder;

/**
 *
 * @author Tamas_Pacsay
 */
public class DriverEditorDialog extends TrayDialog {

    private static final Image DECORATOR_IMAGE_ERROR =
        FieldDecorationRegistry.getDefault().getFieldDecoration(FieldDecorationRegistry.DEC_ERROR).getImage();

    private static final Image DECORATOR_IMAGE_REQUIRED =
        FieldDecorationRegistry.getDefault().getFieldDecoration(FieldDecorationRegistry.DEC_REQUIRED).getImage();

    private static final String DECORATOR_MESSAGE_BLANK = "Must not be empty or whitespace only.";

    private static final Pattern DRIVER_ID_PATTERN = Pattern.compile("^\\w+$");

    private static final String[] EMPTY_STRING_ARRAY = new String[0];

    private static final int HSPAN_DRIVER_CLASS_COMBO = 4;

    private static final int HSPAN_DRIVER_ID_TEXT_FIELD = 3;

    private static final int HSPAN_DRIVER_NAME_TEXT_FIELD = 7;

    private static final int HSPAN_FIND_DRIVERS_BUTTON = 3;

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DriverEditorDialog.class);

    private static void showError(final ControlDecoration decoration, final String description, final Image image) {
        requireNonNull(decoration, "decoration").setDescriptionText(description);
        if (decoration.getImage() != image) {
            decoration.setImage(image);
        }
        decoration.show();
    }

    private Combo m_classCombo;

    private ControlDecoration m_classDecorator;

    private Label m_classVersionLabel;

    private Map<String, String> m_classVersions = new HashMap<>();

    private boolean m_contentChanged = false;

    private Combo m_dbTypeCombo;

    private Text m_driverDescText;

    private ControlDecoration m_driverIdDecorator;

    private Text m_driverIdText;

    private UserDriverLocator m_driverLocator;

    private ControlDecoration m_driverNameDecorator;

    private Text m_driverNameText;

    private Text m_driverURLText;

    private final Set<String> m_extensionDriverIds;

    private final Set<String> m_extensionDriverNames;

    private Button m_findClassButton;

    private ModifyListener m_generalModifyListener = event -> {
        m_contentChanged = true;
        final Button okButton = getButton(IDialogConstants.OK_ID);
        if (okButton != null) {
            okButton.setEnabled(isDataValid());
        }
    };

    private DatabasePropertiesEditor m_jdbcPropertiesEditor;

    // TODO: This is to be replaced with attributes, not to be a properties table.
    private DatabasePropertiesEditor m_knimePropertiesEditor;

    private LibrarySelectorComposite m_librarySelectorComposite;

    /**
     * The IDs of the stored drivers (possibly {@linkplain Set#isEmpty() empty}) when a new one is edited, or
     * {@code null} if the edited driver has already been stored.
     */
    private final Set<String> m_userDriverIds;

    private final Set<String> m_userDriverNames;

    /**
     * Constructs a {@link DriverEditorDialog} object.
     *
     * @param shell the parent shell.
     * @param driverLocator the user driver locator being created or edited.
     * @param extensionDriverIds the IDs of the extension drivers.
     * @param extensionDriverNames the names of the extension drivers.
     * @param userDriverIds the IDs of the stored user drivers when a locator is created, or {@code null} if a the
     *            locator is edited.
     * @param userDriverNames the names of the stored user drivers when a locator is created, and those except the
     *            current locator's when it is edited.
     */
    public DriverEditorDialog(final Shell shell, final UserDriverLocator driverLocator,
        final Set<String> extensionDriverIds, final Set<String> extensionDriverNames, final Set<String> userDriverIds,
        final Set<String> userDriverNames) {
        super(shell);
        m_driverLocator = driverLocator;
        m_extensionDriverIds = requireNonNull(extensionDriverIds, "extensionDriverIds");
        m_extensionDriverNames = requireNonNull(extensionDriverNames, "extensionDriverNames");
        m_userDriverIds = userDriverIds;
        m_userDriverNames = requireNonNull(userDriverNames, "userDriverNames");
    }

    /**
     * Gets the result of this dialog.
     *
     * @return the MutableDriverLocator that has been created / modified in this dialog.
     */
    public UserDriverLocator getDriverLocator() {
        return m_driverLocator;
    }

    // Dialog::cancelPressed()/Dialog::okPressed() calls this after setting returnCode to Window.CANCEL Window.OK
    @Override
    public boolean close() {
        return (getReturnCode() == Window.OK || confirmCancel() == SWT.YES) && super.close();
    }

    private void createLibrariesGroup(final Composite parent) {
        m_librarySelectorComposite = new LibrarySelectorComposite(
            m_driverLocator.getDriverPaths().toArray(EMPTY_STRING_ARRAY), "Libraries", parent, SWT.BORDER | SWT.NONE);
        final GridData librarySelectorCompositeGridData = new GridData(GridData.FILL, GridData.FILL, true, true);
        librarySelectorCompositeGridData.horizontalSpan = 8;
        m_librarySelectorComposite.setLayoutData(librarySelectorCompositeGridData);
        // Driver class
        final Label driverClassLabel = new Label(parent, SWT.NONE);
        driverClassLabel.setText("Driver class:");
        driverClassLabel.setLayoutData(new GridData());
        m_classCombo = new Combo(parent, SWT.DROP_DOWN | SWT.READ_ONLY);
        m_classDecorator = new ControlDecoration(m_classCombo, SWT.TOP | SWT.LEFT);
        m_classDecorator.setDescriptionText("A driver class is required.");
        m_classDecorator.setImage(DECORATOR_IMAGE_REQUIRED);
        m_classCombo.addModifyListener(m_generalModifyListener);
        m_classCombo.addModifyListener(this::driverClassChanged);
        final GridData classListComboGridData = new GridData(GridData.FILL, GridData.CENTER, true, false);
        classListComboGridData.horizontalSpan = HSPAN_DRIVER_CLASS_COMBO;
        m_classCombo.setLayoutData(classListComboGridData);
        m_findClassButton = new Button(parent, SWT.PUSH);
        m_findClassButton.setText("Find driver classes");
        m_findClassButton.addListener(SWT.Selection, event -> loadDriverClasses());
        final GridData findClassButtonGridData = new GridData();
        findClassButtonGridData.horizontalSpan = HSPAN_FIND_DRIVERS_BUTTON;
        m_findClassButton.setLayoutData(findClassButtonGridData);
        m_findClassButton.setEnabled(true);
        final Label driverVersionLabel = new Label(parent, SWT.NONE);
        driverVersionLabel.setText("Driver version:");
        driverVersionLabel.setLayoutData(new GridData());
        m_classVersionLabel = new Label(parent, SWT.NONE);
        final GridData classVersionLabelGridData = new GridData(GridData.FILL, GridData.CENTER, true, false);
        classVersionLabelGridData.horizontalSpan = 7;
        m_classVersionLabel.setLayoutData(classVersionLabelGridData);
    }

    /**
     * Returns if whether or not the properties have been changed. The member variable is set when deleting an entry,
     * while the listener carries another variable for item changing : modification / adding.
     *
     * @return if properties have changed ...
     */
    public boolean isContentChanged() {
        return m_contentChanged || m_knimePropertiesEditor != null && m_knimePropertiesEditor.isContentChanged()
            || m_jdbcPropertiesEditor != null && m_jdbcPropertiesEditor.isContentChanged()
            || m_librarySelectorComposite != null && m_librarySelectorComposite.isContentChanged();
    }

    @Override
    protected void buttonPressed(final int buttonId) {
        if (buttonId == IDialogConstants.RETRY_ID) {
            fillControlsFromDataMember();
        } else {
            super.buttonPressed(buttonId);
        }
    }

    // Set the dialog title
    @Override
    protected void configureShell(final Shell newShell) {
        super.configureShell(newShell);
        final String title;
        if (m_driverLocator.getDriverName().isEmpty()) {
            title = "Register new database driver";
        } else {
            title = "Edit database driver settings for " + m_driverLocator.getDriverName();
        }
        newShell.setText(title);
    }

    @Override
    protected Control createContents(final Composite parent) {
        final Control ctl = super.createContents(parent);
        ctl.requestLayout();
        return ctl;
    }

    @Override
    protected Control createDialogArea(final Composite parent) {
        final Composite rootComposite = (Composite)super.createDialogArea(parent);
        final GridData gridData = new GridData(GridData.FILL_BOTH);
        rootComposite.setLayoutData(gridData);
        final TabFolder tabFolder = new TabFolder(rootComposite, SWT.NONE);
        tabFolder.setLayoutData(new GridData(GridData.FILL_BOTH));
        createDriverTab(tabFolder);
        //createJdbcPropertiesTab(tabFolder);
        //createAdvancedTab(tabFolder);
        tabFolder.setSelection(0);
        fillControlsFromDataMember();
        // TODO: Enable these tabs when they are implemented properly.
        //final Control[] controls = tabFolder.getTabList();
        //controls[1].setEnabled(false);
        //controls[2].setEnabled(false);
        m_contentChanged = false;
        return rootComposite;
    }

    @Override
    protected void createButtonsForButtonBar(final Composite parent) {
        super.createButtonsForButtonBar(parent);
        getButton(IDialogConstants.OK_ID).setEnabled(isDataValid());
    }

    @Override
    protected Point getInitialSize() {
        return new Point(600, 600);
    }

    @Override
    protected boolean isResizable() {
        return true;
    }

    @Override
    protected void okPressed() {
        final String driverClassName = m_classCombo.getText();
        loadDriverClasses();
        if (!driverClassName.equals(m_classCombo.getText())) {
            ErrorDialog.openError(Display.getCurrent().getActiveShell(), "Error",
                "Please select a database driver class.",
                new Status(IStatus.ERROR, DatabaseUIPlugin.getInstance().getBundle().getSymbolicName(), 0,
                    "The previously selected driver class can no longer be found.", null));
            return;
        }

        final DBType dbType = DBTypeRegistry.getInstance().getRegisteredOrUnregisteredDBType(m_dbTypeCombo.getText());
        m_driverLocator = new UserDriverLocator(strip(m_driverIdText.getText()), strip(m_driverNameText.getText()),
            asList(m_librarySelectorComposite.getDriverFiles()), driverClassName, dbType, m_driverDescText.getText(),
            m_driverURLText.getText(), m_classVersions.getOrDefault(driverClassName, ""), Origin.USER);

        // TODO (AP-9134): Define the derived attributes.
        //if (m_knimePropertiesEditor != null && m_knimePropertiesEditor.isContentChanged()) {
        //    Properties changedKnimeProperties = m_knimePropertiesEditor.getProperties();
        //    m_driverLocator.getKNIMEDBProperties().getDBSpecificProperties().clear();
        //    m_driverLocator.getKNIMEDBProperties().getDBSpecificProperties().putAll(changedKnimeProperties);
        //}

        //if (m_jDbcPropertiesEditor != null && m_jDbcPropertiesEditor.isContentChanged()) {
        //    Properties changedJdbcProperties = m_jDbcPropertiesEditor.getProperties();
        //    m_driverLocator.getJdbcProperties().getProperties().clear();
        //    m_driverLocator.getJdbcProperties().getProperties().putAll(changedJdbcProperties);
        //}

        super.okPressed();
    }

    boolean isDataValid() {
        final String id = m_driverIdText.getText();
        final boolean newDriver = m_userDriverIds != null;
        boolean idValid = false;
        if (isBlank(id)) {
            showError(m_driverIdDecorator, DECORATOR_MESSAGE_BLANK, DECORATOR_IMAGE_REQUIRED);
        } else if (m_extensionDriverIds.contains(id)) {
            showError(m_driverIdDecorator,
                "An extension driver with the same ID already exists. This driver cannot be used.",
                DECORATOR_IMAGE_ERROR);
        } else if (newDriver && m_userDriverIds.contains(id)) {
            showError(m_driverIdDecorator, "A driver with the same ID already exists. Please edit that driver.",
                DECORATOR_IMAGE_ERROR);
        } else if (newDriver && !DRIVER_ID_PATTERN.matcher(id).matches()) {
            showError(m_driverIdDecorator, "The driver ID may consist of only alphanumeric characters and underscores.",
                DECORATOR_IMAGE_ERROR);
        } else {
            idValid = true;
            m_driverIdDecorator.hide();
        }
        final String name = m_driverNameText.getText();
        boolean nameValid = false;
        if (isBlank(name)) {
            showError(m_driverNameDecorator, DECORATOR_MESSAGE_BLANK, DECORATOR_IMAGE_REQUIRED);
        } else if (m_extensionDriverNames.contains(name)) {
            showError(m_driverNameDecorator,
                "An extension driver with the same name already exists. Please choose a different name.",
                DECORATOR_IMAGE_ERROR);
        } else if (m_userDriverNames.contains(name)) {
            showError(m_driverNameDecorator,
                "A driver with the same name already exists. Please choose a different name.", DECORATOR_IMAGE_ERROR);
        } else {
            nameValid = true;
            m_driverNameDecorator.hide();
        }
        final boolean driverValid = !isBlank(m_classCombo.getText());
        if (driverValid) {
            m_classDecorator.hide();
        } else {
            m_classDecorator.show();
        }
        return idValid && nameValid && driverValid;
    }

    private int confirmCancel() {
        int response = SWT.YES;
        if (isContentChanged()) {
            final MessageBox messageBox = new MessageBox(getParentShell(), SWT.ICON_QUESTION | SWT.YES | SWT.NO);
            messageBox.setMessage("Data changed. Exit without saving?");
            messageBox.setText("KNIME - Driver editor dialog");
            response = messageBox.open();
        }
        return response;
    }

    private void createDriverTab(final TabFolder tabFolder) {
        final Composite generalComposite = new Composite(tabFolder, SWT.NONE);
        final GridLayout gridLayout = new GridLayout(8, false);
        generalComposite.setLayout(gridLayout);
        createSettingsGroup(generalComposite);
        final TabItem generalTabItem = new TabItem(tabFolder, SWT.NONE);
        generalTabItem.setText("Driver");
        generalTabItem.setToolTipText("General parameters");
        generalTabItem.setControl(generalComposite);
    }

    private void createSettingsGroup(final Composite parent) {
        // ID
        // Label
        final Label driverIdLabel = new Label(parent, SWT.NONE);
        driverIdLabel.setText("ID:");
        final GridData driverIdLabelGridData = new GridData();
        driverIdLabelGridData.horizontalSpan = 1;
        driverIdLabelGridData.horizontalAlignment = GridData.BEGINNING;
        driverIdLabel.setLayoutData(driverIdLabelGridData);
        // Field
        m_driverIdText = new Text(parent, SWT.BORDER | SWT.NONE);
        final boolean newDriver = m_userDriverIds != null;
        m_driverIdText.setEditable(newDriver);
        m_driverIdDecorator = new ControlDecoration(m_driverIdText, SWT.TOP | SWT.LEFT);
        m_driverIdDecorator.setImage(DECORATOR_IMAGE_REQUIRED);
        final GridData driverIdTextGridData = new GridData();
        driverIdTextGridData.horizontalSpan = HSPAN_DRIVER_ID_TEXT_FIELD;
        driverIdTextGridData.horizontalAlignment = GridData.FILL;
        driverIdTextGridData.grabExcessHorizontalSpace = true;
        m_driverIdText.setLayoutData(driverIdTextGridData);
        if (newDriver) {
            m_driverIdText.addModifyListener(m_generalModifyListener);
        }

        // Database type
        final Label comboLabel = new Label(parent, SWT.NONE);
        comboLabel.setText("Database type:");
        final GridData comboLabelGridData = new GridData();
        comboLabelGridData.horizontalSpan = 2;
        comboLabel.setLayoutData(comboLabelGridData);

        m_dbTypeCombo = new Combo(parent, SWT.NONE | SWT.READ_ONLY);
        final GridData dBTypeComboGridData = new GridData();
        dBTypeComboGridData.horizontalSpan = 2;
        m_dbTypeCombo.setLayoutData(dBTypeComboGridData);
        m_dbTypeCombo.addModifyListener(m_generalModifyListener);

        // Name
        // Label
        final Label driverNameLabel = new Label(parent, SWT.NONE);
        driverNameLabel.setText("Name:");
        final GridData driverNameLabelGridData = new GridData();
        driverNameLabelGridData.horizontalSpan = 1;
        driverNameLabelGridData.horizontalAlignment = GridData.BEGINNING;
        driverNameLabel.setLayoutData(driverNameLabelGridData);
        // Field
        m_driverNameText = new Text(parent, SWT.BORDER | SWT.NONE);
        m_driverNameDecorator = new ControlDecoration(m_driverNameText, SWT.TOP | SWT.LEFT);
        m_driverNameDecorator.setImage(DECORATOR_IMAGE_REQUIRED);
        final GridData driverNameTextGridData = new GridData();
        driverNameTextGridData.horizontalSpan = HSPAN_DRIVER_NAME_TEXT_FIELD;
        driverNameTextGridData.horizontalAlignment = GridData.FILL;
        driverNameTextGridData.grabExcessHorizontalSpace = true;
        m_driverNameText.setLayoutData(driverNameTextGridData);
        m_driverNameText.addModifyListener(m_generalModifyListener);

        // Description
        final Label driverDescLabel = new Label(parent, SWT.NONE);
        driverDescLabel.setText("Description:");

        final GridData driverDescLabelGridData = new GridData();
        driverDescLabelGridData.horizontalSpan = 1;
        driverDescLabelGridData.horizontalAlignment = GridData.BEGINNING;
        driverDescLabel.setLayoutData(driverDescLabelGridData);

        m_driverDescText = new Text(parent, SWT.BORDER | SWT.NONE);

        final GridData driverDescTextGridData = new GridData();
        driverDescTextGridData.horizontalSpan = HSPAN_DRIVER_NAME_TEXT_FIELD;
        driverDescTextGridData.horizontalAlignment = GridData.FILL;
        driverDescTextGridData.grabExcessHorizontalSpace = true;

        m_driverDescText.setLayoutData(driverDescTextGridData);

        m_driverDescText.addModifyListener(m_generalModifyListener);

        // URL template
        final Label urlTemplateLabel = new Label(parent, SWT.NONE);
        urlTemplateLabel.setText("URL template:");
        final GridData uRlTemplateLabelGridData = new GridData();
        uRlTemplateLabelGridData.horizontalSpan = 1;
        uRlTemplateLabelGridData.horizontalAlignment = GridData.BEGINNING;
        urlTemplateLabel.setLayoutData(uRlTemplateLabelGridData);

        m_driverURLText = new Text(parent, SWT.BORDER | SWT.NONE);

        final GridData driverURLTextGridData = new GridData();
        driverURLTextGridData.horizontalSpan = HSPAN_DRIVER_NAME_TEXT_FIELD;
        driverURLTextGridData.horizontalAlignment = GridData.FILL;
        driverURLTextGridData.grabExcessHorizontalSpace = true;
        m_driverURLText.setLayoutData(driverURLTextGridData);

        m_driverURLText.addModifyListener(m_generalModifyListener);

        createLibrariesGroup(parent);
    }

    private void driverClassChanged(@SuppressWarnings("unused") final ModifyEvent ignored) {
        final String driverClassName = m_classCombo.getText();
        if (driverClassName != null && !driverClassName.isEmpty()) {
            final String version = m_classVersions.get(driverClassName);
            m_classVersionLabel.setText(version == null || version.isEmpty() ? "Unknown" : version);
        } else {
            m_classVersionLabel.setText("");
        }
    }

    private void fillControlsFromDataMember() {
        final String driverId = m_driverLocator.getDriverId();
        if (driverId != null) {
            m_driverIdText.setText(driverId);
        }

        final String driverName = m_driverLocator.getDriverName();
        if (driverId != null) {
            m_driverNameText.setText(driverName);
        }

        // Database type
        final DBType dBType = m_driverLocator.getDBType();
        final Collection<String> dbTypeIds = DBTypeRegistry.getInstance().getRegisteredDBTypes().stream()
            .map(DBType::getId).collect(Collectors.toCollection(TreeSet::new));
        final String dbTypeId = dBType == null ? null : dBType.getId();
        if (dbTypeId != null) {
            dbTypeIds.add(dbTypeId);
        }
        m_dbTypeCombo.removeAll();
        for (final String id : dbTypeIds) {
            m_dbTypeCombo.add(id);
        }
        m_dbTypeCombo.select(m_dbTypeCombo.indexOf(dbTypeId));

        final String description = m_driverLocator.getDriverDescription();
        if (description != null) {
            m_driverDescText.setText(description);
        }

        m_driverURLText.setText(m_driverLocator.getURLTemplate());

        loadDriverClasses();
        final String driverClassName = m_driverLocator.getDriverClassName();
        if (driverClassName != null && !driverClassName.isEmpty()) {
            m_classCombo.select(m_classCombo.indexOf(driverClassName));
        }
        driverClassChanged(null);
    }

    private void loadDriverClasses() {
        try {
            final DriverClassFinder classFinder = new DriverClassFinder(m_librarySelectorComposite.getDriverFiles());
            new ProgressMonitorDialog(getShell()).run(true, true, classFinder);
            if (m_classCombo != null && !m_classCombo.isDisposed()) {
                final String selected = m_classCombo.getText();
                m_classVersions.clear();
                m_classCombo.removeAll();
                final Map<String, String> driverClassVersions = classFinder.getDriverClassVersions();
                if (!driverClassVersions.isEmpty()) {
                    m_classVersions.putAll(driverClassVersions);
                    driverClassVersions.keySet().forEach(m_classCombo::add);
                    // Select the first if the previously selected is no longer available.
                    m_classCombo.select(driverClassVersions.containsKey(selected) ? m_classCombo.indexOf(selected) : 0);
                }
            }
        } catch (InvocationTargetException e) {
            LOGGER.error(e.getTargetException());
        } catch (InterruptedException e) {
            LOGGER.error(e);
        }
    }

}
