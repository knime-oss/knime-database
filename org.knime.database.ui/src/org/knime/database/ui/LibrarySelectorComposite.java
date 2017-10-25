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

import java.io.File;
import java.io.IOException;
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
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.List;
import org.eclipse.swt.widgets.Widget;
import org.knime.core.node.port.database.DatabaseDriverLoader;

/**
 *
 * @author Tamas_Pacsay
 */
public class LibrarySelectorComposite extends Composite {

        private static final int NUMBER_OF_GRIDLAYOUT_COLUMNS = 4;

        /**
         * The list widget; <code>null</code> if none
         * (before creation or after disposal).
         */
        private List list;

        /**
         * The button box containing the Add, Remove, Up, and Down buttons;
         * <code>null</code> if none (before creation or after disposal).
         */
        private Composite buttonBoxComposite;

        /**
         * The Add button.
         */
        private Button addButton;

        /**
         * The Remove button.
         */
        private Button removeButton;

        /**
         * The Up button.
         */
        private Button upButton;

        /**
         * The Down button.
         */
        private Button downButton;

        /**
         * The selection listener.
         */
        private SelectionListener selectionListener;

        private String lastPath = ".";

        /**
         * Creates a list field editor.
         * @param driverNames - the path names for the given driver
         * @param labelText - the label text of the field editor
         * @param parent - the parent of the field editor's control
         * @param style - the usual SWT style
         */
        public LibrarySelectorComposite(final String[] driverNames, final String labelText, final Composite parent, final int style) {
            super( parent, style);

            GridLayout gridLayout = new GridLayout( NUMBER_OF_GRIDLAYOUT_COLUMNS, false);
            setLayout( gridLayout);

            GridData librarySelectorCompositeGridData = new GridData();
            librarySelectorCompositeGridData.grabExcessVerticalSpace = true;
            setLayoutData( librarySelectorCompositeGridData);

            createComposite( this);

            init( driverNames);
        }

        // TODO : pt++ : FieldEditor
        /**
         * @param parent - the parent composite
         * @param numColumns - in how many columns shall created controls ordered
         */
        protected void createComposite( final Composite parent) {

            Label filesLabel = new Label( parent, SWT.NONE);
            filesLabel.setText( "Files"); //$NON-NLS-1$

            GridData filesLabelGridData = new GridData();
            filesLabelGridData.horizontalSpan = NUMBER_OF_GRIDLAYOUT_COLUMNS;
            filesLabelGridData.grabExcessHorizontalSpace = true;
            filesLabelGridData.horizontalAlignment = GridData.FILL;
            filesLabel.setLayoutData( filesLabelGridData);

            list = createListControl( parent);

            GridData listGridData = new GridData( GridData.FILL_HORIZONTAL);
            listGridData.verticalAlignment = GridData.FILL;
            listGridData.horizontalSpan = NUMBER_OF_GRIDLAYOUT_COLUMNS - 1;
            listGridData.grabExcessHorizontalSpace = true;
            listGridData.grabExcessVerticalSpace = true;
            list.setLayoutData( listGridData);

            buttonBoxComposite = getButtonBoxComposite( parent);
            GridData buttonBoxCompositeGridData = new GridData();
            buttonBoxCompositeGridData.verticalAlignment = GridData.BEGINNING;
            buttonBoxCompositeGridData.horizontalSpan = 1;
            buttonBoxCompositeGridData.grabExcessHorizontalSpace = false;
            buttonBoxComposite.setLayoutData( buttonBoxCompositeGridData);
        }

        private void init( final String[] driverNames) {
            if ( driverNames != null && list != null ) {
                Stream.of( driverNames).forEach( driverName -> list.add( driverName));
            }
        }

        /**
         * Notifies that the Add button has been pressed.
         */
        private void addPressed() {

            String input = "getNewInputObject()";

            if ( input != null ) {
                int index = list.getSelectionIndex();
                if (index >= 0) {
                    list.add(input, index + 1);
                }
                else {
                    list.add(input, 0);
                }
                selectionChanged();
            }
        }

        protected String getNewInputObject() {
            final DirectoryDialog dialog = new DirectoryDialog(getShell(), SWT.SHEET);

            dialog.setMessage( "Select directory with JDBC driver files");

            if ( lastPath != null ) {
                if ( new File(lastPath).exists() ) {
                    dialog.setFilterPath( lastPath);
                }
            }

            String dir = dialog.open();
            if ( dir != null ) {
                dir = dir.trim();

                if ( dir.isEmpty() ) {
                    return null;
                }

                lastPath = dir;
            }

            try {
                DatabaseDriverLoader.loadDriver( new File( dir));
                return dir;
            }
            catch ( IOException ioException) {
//                m_page.setErrorMessage(ioe.getMessage());
                MultiStatus multiStatus = createMultiStatus( ioException.getLocalizedMessage(),ioException);
                ErrorDialog.openError( null, "Error while loading driver", ioException.getMessage(), multiStatus);

                return null;
            }
        }

        // TODO : pt++ : Vogella \/
        private static MultiStatus createMultiStatus( final String msg, final Throwable throwable) {

            java.util.List<Status> childStatuses = new java.util.ArrayList<>();
            StackTraceElement[] stackTraces = Thread.currentThread().getStackTrace();

            for ( StackTraceElement stackTrace : stackTraces ) {
                Status status = new Status( IStatus.ERROR, "com.example.e4.rcp.todo", stackTrace.toString());
                childStatuses.add( status);
            }

            MultiStatus multiStatus = new MultiStatus( "com.example.e4.rcp.todo", IStatus.ERROR, childStatuses.toArray(new Status[] {}), throwable.toString(), throwable);
            return multiStatus;
        }

        /**
         * Creates the Add, Remove, Up, and Down button in the given button box.
         *
         * @param box the box for the buttons
         */
        private void createButtons(final Composite parentComposite) {
            addButton = createPushButton( parentComposite, "Add");//$NON-NLS-1$
            removeButton = createPushButton( parentComposite, "Remove");//$NON-NLS-1$
            upButton = createPushButton( parentComposite, "Up");//$NON-NLS-1$
            downButton = createPushButton( parentComposite, "Down");//$NON-NLS-1$
        }

        /**
         * Helper method to create a push button.
         *
         * @param parent the parent control
         * @param key the resource name used to supply the button's label text
         * @return Button
         */
        private Button createPushButton( final Composite parentComposite, final String text) {
            Button button = new Button( parentComposite, SWT.PUSH);
            button.setText( text);
            button.setFont( getFont());

            GridData pushButtonGridData = new GridData( GridData.FILL_HORIZONTAL);
            pushButtonGridData.horizontalSpan = 1;
//            int widthHint = convertHorizontalDLUsToPixels( button, IDialogConstants.BUTTON_WIDTH);
//            data.widthHint = Math.max( widthHint, button.computeSize(SWT.DEFAULT, SWT.DEFAULT, true).x);
            button.setLayoutData( pushButtonGridData);
            button.addSelectionListener( getSelectionListener());

            return button;
        }

        /**
         * Creates a selection listener.
         */
        public void createSelectionListener() {
            selectionListener = new SelectionAdapter() {
                @Override
                public void widgetSelected(final SelectionEvent event) {
                    Widget widget = event.widget;
                    if (widget == addButton) {
                        addPressed();
                    } else if (widget == removeButton) {
                        removePressed();
                    } else if (widget == upButton) {
                        upPressed();
                    } else if (widget == downButton) {
                        downPressed();
                    } else if (widget == list) {
                        selectionChanged();
                    }
                }
            };
        }

        /**
         * Notifies that the Down button has been pressed.
         */
        private void downPressed() {
            swap(false);
        }

        /**
         * Returns this field editor's Composite containing Add, Remove, Up, and Down buttons.
         *
         * @param parent the parent control
         * @return the button box
         */
        public Composite getButtonBoxComposite(final Composite parent) {
            if ( buttonBoxComposite == null ) {
                buttonBoxComposite = new Composite( parent, SWT.NULL);
                GridLayout buttonBoxCompositeLayout = new GridLayout( 1, true); // pt++ : buttons are in the same column
//                layout.marginWidth = 1;
                buttonBoxComposite.setLayout( buttonBoxCompositeLayout);
                createButtons( buttonBoxComposite);
                buttonBoxComposite.addDisposeListener(event -> {
                                                           addButton = null;
                                                           removeButton = null;
                                                           upButton = null;
                                                           downButton = null;
                                                           buttonBoxComposite = null;
                                                       });

            }

            selectionChanged();

            return buttonBoxComposite;
        }

        /**
         * Returns this field editor's list control.
         *
         * @param parent the parent control
         * @return the list control
         */
        public List getListControl(final Composite parent) {
            if (list == null) {
                list = createListControl( parent);
            }

            return list;
        }

        private List createListControl( final Composite parent) {
            final List newList;

            newList = new List( parent, SWT.BORDER | SWT.SINGLE | SWT.V_SCROLL | SWT.H_SCROLL);
            newList.setFont( parent.getFont());
            newList.addSelectionListener(getSelectionListener());
            newList.addDisposeListener( event -> list = null);

            return newList;

        }

        /**
         * Returns this field editor's selection listener.
         * The listener is created if necessary.
         *
         * @return the selection listener
         */
        private SelectionListener getSelectionListener() {
            if (selectionListener == null) {
                createSelectionListener();
            }
            return selectionListener;
        }

        /**
         * Returns this field editor's shell.
         * <p>
         * This method is internal to the framework; subclassers should not call
         * this method.
         * </p>
         *
         * @return the shell
         */
//        @Override
//        public Shell getShell() {
//            return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell();
//        }

         /**
         * Notifies that the Remove button has been pressed.
         */
        private void removePressed() {
            int index = list.getSelectionIndex();

            if (index >= 0) {
                list.remove(index);
                list.select(index >= list.getItemCount() ? index - 1 : index);
                selectionChanged();
            }
        }

        /**
         * Invoked when the selection in the list has changed.
         *
         * <p>
         * The default implementation of this method utilizes the selection index
         * and the size of the list to toggle the enablement of the up, down and
         * remove buttons.
         * </p>
         *
         * <p>
         * Sublcasses may override.
         * </p>
         *
         * @since 3.5
         */
        protected void selectionChanged() {

            int index = list.getSelectionIndex();
            int size = list.getItemCount();

            removeButton.setEnabled(index >= 0);
            upButton.setEnabled(size > 1 && index > 0);
            downButton.setEnabled(size > 1 && index >= 0 && index < size - 1);
        }

        @Override
        public boolean setFocus() {
            if (list != null) {
                list.setFocus();
            }

            return false;
        }

        /**
         * Moves the currently selected item up or down.
         *
         * @param up <code>true</code> if the item should move up,
         *  and <code>false</code> if it should move down
         */
        private void swap(final boolean up) {
            int index = list.getSelectionIndex();
            int target = up ? index - 1 : index + 1;

            if (index >= 0) {
                String[] selection = list.getSelection();
                Assert.isTrue(selection.length == 1);
                list.remove(index);
                list.add(selection[0], target);
                list.setSelection(target);
            }
            selectionChanged();
        }

        /**
         * Notifies that the Up button has been pressed.
         */
        private void upPressed() {
            swap(true);
        }

        /**
         * @param enabled - sets enabled state according to this variable for all buttons
         * @param parent  - the parent Composite
         */
        public void setEnabled(final boolean enabled, final Composite parent) {
            getListControl(parent).setEnabled(enabled);
            addButton.setEnabled(enabled);
            removeButton.setEnabled(enabled);
            upButton.setEnabled(enabled);
            downButton.setEnabled(enabled);
        }

        /**
         * Return the Add button.
         *
         * @return the button
         * @since 3.5
         */
        protected Button getAddButton() {
            return addButton;
        }

        /**
         * Return the Remove button.
         *
         * @return the button
         * @since 3.5
         */
        protected Button getRemoveButton() {
            return removeButton;
        }

        /**
         * Return the Up button.
         *
         * @return the button
         * @since 3.5
         */
        protected Button getUpButton() {
            return upButton;
        }

        /**
         * Return the Down button.
         *
         * @return the button
         * @since 3.5
         */
        protected Button getDownButton() {
            return downButton;
        }

        /**
         * Return the List.
         *
         * @return the list
         * @since 3.5
         */
        protected List getList() {
            return list;
        }

// TODO : pt++ : uncomment this \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/ \/
//        private void addLibraryFolder() {
//            DirectoryDialog fd = new DirectoryDialog(getShell(), SWT.MULTI);
//            fd.setText( "CoreMessages.dialog_edit_driver_dialog_open_driver_directory");
//            fd.setFilterPath(curFolder);
//            String selected = fd.open();
//            if (selected != null) {
//                curFolder = fd.getFilterPath();
//                driver.addDriverLibrary(DriverLibraryAbstract.createFromPath(
//                    driver,
//                    DBPDriverLibrary.FileType.jar,
//                    selected,
//                    null));
//                changeLibContent();
//            }
//        }
//
//        private void addLibraryFiles() {
//            FileDialog fd = new FileDialog(getShell(), SWT.OPEN | SWT.MULTI);
//            fd.setText( "CoreMessages.dialog_edit_driver_dialog_open_driver_library");
//            fd.setFilterPath(curFolder);
//            String[] filterExt = {"*.jar;*.zip", "*.dll;*.so", "*", "*.*"}; //$NON-NLS-1$ //$NON-NLS-2$
//            fd.setFilterExtensions(filterExt);
//            String selected = fd.open();
//            if (selected != null) {
//                curFolder = fd.getFilterPath();
//                String[] fileNames = fd.getFileNames();
//                if (!ArrayUtils.isEmpty(fileNames)) {
//                    File folderFile = new File(curFolder);
//                    for (String fileName : fileNames) {
//                        driver.addDriverLibrary(
//                            DriverLibraryAbstract.createFromPath(
//                                driver,
//                                fileName.endsWith(".jar") || fileName.endsWith(".zip") ? DBPDriverLibrary.FileType.jar : DBPDriverLibrary.FileType.lib,
//                                new File(folderFile, fileName).getAbsolutePath(),
//                                null));
//                    }
//                    changeLibContent();
//                }
//            }
//        }
// TODO : pt++ : /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\ /\


        /**
         * Returns the number of pixels corresponding to the
         * given number of horizontal dialog units.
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

            return (int) Math.round(dlus * horizontalDialogUnitSize);
        }
}
