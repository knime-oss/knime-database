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
 *   Oct 16, 2017 (Tamas_Pacsay): created
 */
package org.knime.database.ui;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

import org.eclipse.core.runtime.Assert;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.MultiStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.events.SelectionListener;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.DirectoryDialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.List;
import org.eclipse.swt.widgets.Widget;
import org.knime.workbench.core.KNIMECorePlugin;

/**
 *
 * @author Tamas_Pacsay
 */
public class LibrarySelectorComposite extends Composite {
    private static final String FILE_EXTENSION_JAR = ".jar";

    private static final String FILE_EXTENSION_ZIP = ".zip";

    private static final int NUMBER_OF_GRIDLAYOUT_COLUMNS = 4;

    /**
     * The m_list widget; <code>null</code> if none (before creation or after disposal).
     */
    private List m_list;

    /**
     * The button box containing the Add, Remove, Up, and Down buttons; <code>null</code> if none (before creation or
     * after disposal).
     */
    private Composite m_buttonBoxComposite;

    /**
     * The Add file button.
     */
    private Button m_addFileButton;

    /**
     * The Add directory button.
     */
    private Button m_addDirectoryButton;

    /**
     * The Remove button.
     */
    private Button m_removeButton;

    /**
     * The Up button.
     */
    private Button m_upButton;

    /**
     * The Down button.
     */
    private Button m_downButton;

    /**
     * The selection listener.
     */
    private SelectionListener m_selectionListener;

    private String m_lastDirectoryPath = ".";

    private boolean m_contentChanged = false;

    /**
     * Creates a m_list field editor.
     *
     * @param driverFiles - the path names for the given driver
     * @param labelText - the label text of the field editor
     * @param parent - the parent of the field editor's control
     * @param style - the usual SWT style
     */
    public LibrarySelectorComposite(final String[] driverFiles, final String labelText, final Composite parent,
        final int style) {
        super(parent, style);

        GridLayout gridLayout = new GridLayout(NUMBER_OF_GRIDLAYOUT_COLUMNS, false);
        setLayout(gridLayout);

        GridData librarySelectorCompositeGridData = new GridData();
        librarySelectorCompositeGridData.grabExcessVerticalSpace = true;
        setLayoutData(librarySelectorCompositeGridData);

        createComposite(this);

        init(driverFiles);
    }

    /**
     * @param parent - the parent composite
     */
    protected void createComposite(final Composite parent) {
        Label filesLabel = new Label(parent, SWT.NONE);
        filesLabel.setText("Classpath");
        filesLabel
            .setToolTipText(".jar or .zip archives and directories whose non-recursive child archives to include.");

        GridData filesLabelGridData = new GridData();
        filesLabelGridData.horizontalSpan = NUMBER_OF_GRIDLAYOUT_COLUMNS;
        filesLabelGridData.grabExcessHorizontalSpace = true;
        filesLabelGridData.horizontalAlignment = GridData.FILL;
        filesLabel.setLayoutData(filesLabelGridData);

        m_list = createListControl(parent);

        GridData listGridData = new GridData(GridData.FILL_HORIZONTAL);
        listGridData.verticalAlignment = GridData.FILL;
        listGridData.horizontalSpan = NUMBER_OF_GRIDLAYOUT_COLUMNS - 1;
        listGridData.grabExcessHorizontalSpace = true;
        listGridData.grabExcessVerticalSpace = true;
        m_list.setLayoutData(listGridData);

        m_buttonBoxComposite = getButtonBoxComposite(parent);
        GridData buttonBoxCompositeGridData = new GridData();
        buttonBoxCompositeGridData.verticalAlignment = GridData.BEGINNING;
        buttonBoxCompositeGridData.horizontalSpan = 1;
        buttonBoxCompositeGridData.grabExcessHorizontalSpace = false;
        m_buttonBoxComposite.setLayoutData(buttonBoxCompositeGridData);
    }

    private void init(final String[] driverFiles) {
        if (driverFiles != null && m_list != null) {
            Stream.of(driverFiles).forEach(m_list::add);
        }
    }

    /**
     * Notifies that the Add button has been pressed.
     */
    private void addDirectory() {
        addToLibrary(selectDirectory());
    }

    private void addToLibrary(final String path) {
        if (path != null) {
            if (m_list.indexOf(path) == -1) {
                int index = m_list.getSelectionIndex();
                if (index >= 0) {
                    m_list.add(path, index + 1);
                } else {
                    m_list.add(path, 0);
                }
                m_contentChanged = true;
                selectionChanged();
            }
        }
    }

    private String selectDirectory() {
        final DirectoryDialog dialog = new DirectoryDialog(getShell(), SWT.SHEET);
        dialog.setMessage("Select a directory with JDBC driver files");
        if (m_lastDirectoryPath != null) {
            if (Files.isDirectory(Paths.get(m_lastDirectoryPath), LinkOption.NOFOLLOW_LINKS)) {
                dialog.setFilterPath(m_lastDirectoryPath);
            }
        }
        String selectedPath = dialog.open();
        String result = null;
        if (selectedPath != null) {
            selectedPath = selectedPath.trim();
            if (!selectedPath.isEmpty()) {
                final Path directoryPath = Paths.get(selectedPath);
                if (Files.isDirectory(directoryPath, LinkOption.NOFOLLOW_LINKS)) {
                    try (DirectoryStream<Path> directoryStream = Files.newDirectoryStream(directoryPath)) {
                        for (Path filePath : directoryStream) {
                            final String fileName = filePath.toAbsolutePath().toString();
                            if (fileName.endsWith(FILE_EXTENSION_JAR) || fileName.endsWith(FILE_EXTENSION_ZIP)) {
                                result = selectedPath;
                                m_lastDirectoryPath = selectedPath;
                                break;
                            }
                        }
                    } catch (IOException | SecurityException exception) {
                        final Status status =
                            new Status(IStatus.ERROR, KNIMECorePlugin.getDefault().getBundle().getSymbolicName(), 0,
                                "An error occurred.", exception);
                        ErrorDialog.openError(Display.getCurrent().getActiveShell(), "Error",
                            "Directory inspection failed.", status);
                    }
                }
            }

            if (result == null) {
                Status status = new Status(IStatus.ERROR, "Error", 0,
                    "The directory (" + selectedPath + ") contained no JAR or ZIP file.", null);
                ErrorDialog.openError(Display.getCurrent().getActiveShell(), "Error", "The directory was not added.",
                    status);
            }
        }
        return result;
    }

    private void addFile() {
        addToLibrary(selectArchive());
    }

    private String selectArchive() {
        FileDialog dialog = new FileDialog(Display.getDefault().getActiveShell());
        dialog.setFilterExtensions(new String[]{"*.jar", "*.zip"});
        if (m_lastDirectoryPath != null) {
            if (Files.isDirectory(Paths.get(m_lastDirectoryPath), LinkOption.NOFOLLOW_LINKS)) {
                dialog.setFilterPath(m_lastDirectoryPath);
            }
        }
        String selectedPath = dialog.open();
        m_lastDirectoryPath = dialog.getFilterPath();
        if (selectedPath != null && m_list.indexOf(selectedPath) != -1) {
            Status status = new Status(IStatus.ERROR, "Error", 0, "The file has already been added.", null);
            ErrorDialog.openError(Display.getCurrent().getActiveShell(), "Error", "The file was not added.", status);
            selectedPath = null;
        }
        return selectedPath;
    }

    private void popUpMultiStatusErrorDialog(final Throwable throwable) {
        MultiStatus multiStatus = createMultiStatus(throwable.getLocalizedMessage(), throwable);
        ErrorDialog.openError(null, "Error while loading driver", throwable.getMessage(), multiStatus);
    }

    private static MultiStatus createMultiStatus(final String msg, final Throwable throwable) {

        java.util.List<Status> childStatuses = new java.util.ArrayList<>();
        StackTraceElement[] stackTraces = Thread.currentThread().getStackTrace();

        for (StackTraceElement stackTrace : stackTraces) {
            Status status = new Status(IStatus.ERROR, "com.example.e4.rcp.todo", stackTrace.toString());
            childStatuses.add(status);
        }

        MultiStatus multiStatus = new MultiStatus("com.example.e4.rcp.todo", IStatus.ERROR,
            childStatuses.toArray(new Status[]{}), throwable.toString(), throwable);
        return multiStatus;
    }

    /**
     * Creates the Add, Remove, Up, and Down button in the given button box.
     *
     * @param box the box for the buttons
     */
    private void createButtons(final Composite parentComposite) {
        m_addFileButton = createPushButton(parentComposite, "Add file");
        m_addDirectoryButton = createPushButton(parentComposite, "Add directory");
        m_removeButton = createPushButton(parentComposite, "Remove");
        m_upButton = createPushButton(parentComposite, "Up");
        m_downButton = createPushButton(parentComposite, "Down");
    }

    /**
     * Helper method to create a push button.
     *
     * @param parent the parent control
     * @param key the resource name used to supply the button's label text
     * @return Button
     */
    private Button createPushButton(final Composite parentComposite, final String text) {
        Button button = new Button(parentComposite, SWT.PUSH);
        button.setText(text);
        button.setFont(getFont());

        GridData pushButtonGridData = new GridData(GridData.FILL_HORIZONTAL);
        pushButtonGridData.horizontalSpan = 1;

        button.setLayoutData(pushButtonGridData);
        button.addSelectionListener(getSelectionListener());

        return button;
    }

    /**
     * Creates a selection listener.
     */
    private void createSelectionListener() {
        m_selectionListener = new SelectionAdapter() {
            @Override
            public void widgetSelected(final SelectionEvent event) {
                Widget widget = event.widget;
                if (widget == m_addFileButton) {
                    addFile();
                } else if (widget == m_addDirectoryButton) {
                    addDirectory();
                } else if (widget == m_removeButton) {
                    remove();
                } else if (widget == m_upButton) {
                    moveUp();
                } else if (widget == m_downButton) {
                    moveDown();
                } else if (widget == m_list) {
                    selectionChanged();
                }
            }
        };
    }

    /**
     * Notifies that the Down button has been pressed.
     */
    private void moveDown() {
        swap(false);
    }

    /**
     * Returns this field editor's Composite containing Add, Remove, Up, and Down buttons.
     *
     * @param parent the parent control
     * @return the button box
     */
    private Composite getButtonBoxComposite(final Composite parent) {
        if (m_buttonBoxComposite == null) {
            m_buttonBoxComposite = new Composite(parent, SWT.NULL);
            GridLayout buttonBoxCompositeLayout = new GridLayout(1, true);
            m_buttonBoxComposite.setLayout(buttonBoxCompositeLayout);
            createButtons(m_buttonBoxComposite);
            m_buttonBoxComposite.addDisposeListener(event -> {
                m_addFileButton = null;
                m_addDirectoryButton = null;
                m_removeButton = null;
                m_upButton = null;
                m_downButton = null;
                m_buttonBoxComposite = null;
            });

        }

        selectionChanged();

        return m_buttonBoxComposite;
    }

    /**
     * Returns this field editor's m_list control.
     *
     * @param parent the parent control
     * @return the m_list control
     */
    private List getListControl(final Composite parent) {
        if (m_list == null) {
            m_list = createListControl(parent);
        }

        return m_list;
    }

    private List createListControl(final Composite parent) {
        final List newList;

        newList = new List(parent, SWT.BORDER | SWT.SINGLE | SWT.V_SCROLL | SWT.H_SCROLL);
        newList.setFont(parent.getFont());
        newList.addSelectionListener(getSelectionListener());
        newList.addDisposeListener(event -> m_list = null);

        return newList;

    }

    /**
     * Returns this field editor's selection listener. The listener is created if necessary.
     *
     * @return the selection listener
     */
    private SelectionListener getSelectionListener() {
        if (m_selectionListener == null) {
            createSelectionListener();
        }
        return m_selectionListener;
    }

    /**
     * Notifies that the Remove button has been pressed.
     */
    private void remove() {
        int index = m_list.getSelectionIndex();

        if (index >= 0) {
            m_list.remove(index);
            m_list.select(index >= m_list.getItemCount() ? index - 1 : index);

            m_contentChanged = true;

            selectionChanged();
        }
    }

    /**
     * Invoked when the selection in the m_list has changed.
     *
     * <p>
     * The default implementation of this method utilizes the selection index and the size of the m_list to toggle the
     * enablement of the up, down and remove buttons.
     * </p>
     *
     * <p>
     * Sublcasses may override.
     * </p>
     *
     *
     */
    protected void selectionChanged() {
        int index = m_list.getSelectionIndex();
        int size = m_list.getItemCount();
        m_removeButton.setEnabled(index >= 0);
        m_upButton.setEnabled(size > 1 && index > 0);
        m_downButton.setEnabled(size > 1 && index >= 0 && index < size - 1);
    }

    @Override
    public boolean setFocus() {
        if (m_list != null) {
            m_list.setFocus();
        }

        return false;
    }

    /**
     * Moves the currently selected item up or down.
     *
     * @param up <code>true</code> if the item should move up, and <code>false</code> if it should move down
     */
    private void swap(final boolean up) {
        int index = m_list.getSelectionIndex();
        int target = index + (up ? -1 : 1);
        if (index > -1) {
            String[] selection = m_list.getSelection();
            Assert.isTrue(selection.length == 1);
            m_list.remove(index);
            m_list.add(selection[0], target);
            m_list.setSelection(target);
            m_contentChanged = true;
            selectionChanged();
        }
    }

    /**
     * Notifies that the Up button has been pressed.
     */
    private void moveUp() {
        swap(true);
    }

    /**
     * @param enabled - sets enabled state according to this variable for all buttons
     * @param parent - the parent Composite
     */
    public void setEnabled(final boolean enabled, final Composite parent) {
        getListControl(parent).setEnabled(enabled);
        m_addFileButton.setEnabled(enabled);
        m_addDirectoryButton.setEnabled(enabled);
        m_removeButton.setEnabled(enabled);
        m_upButton.setEnabled(enabled);
        m_downButton.setEnabled(enabled);
    }

    /**
     * Returns the driver files.
     *
     * @return the driver files
     */
    public String[] getDriverFiles() {
        return m_list.getItems();
    }

    /**
     * Returns if whether or not the contents of this composite have changed.
     *
     * @return if contents have changed ...
     */
    public boolean isContentChanged() {
        return m_contentChanged;
    }

    /**
     * Returns the number of pixels corresponding to the given number of horizontal dialog units.
     * <p>
     * Clients may call this framework method, but should not override it.
     * </p>
     *
     * @param control the control being sized
     * @param dlus the number of horizontal dialog units
     * @return the number of pixels
     */
    protected int convertHorizontalDLUsToPixels(final Control control, final int dlus) {
        GC gc = new GC(control);
        gc.setFont(control.getFont());
        int averageWidth = gc.getFontMetrics().getAverageCharWidth();
        gc.dispose();

        double horizontalDialogUnitSize = averageWidth * 0.25;

        return (int)Math.round(dlus * horizontalDialogUnitSize);
    }
}
