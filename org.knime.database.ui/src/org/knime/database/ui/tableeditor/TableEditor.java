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
 *   Oct 9, 2017 (Tamas_Pacsay): created
 */
package org.knime.database.ui.tableeditor;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.preference.FieldEditor;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.events.SelectionListener;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Widget;
import org.eclipse.ui.PlatformUI;
import org.knime.core.node.NodeLogger;

/**
 *
 * @author Tamas_Pacsay
 */
public abstract class TableEditor extends FieldEditor {

    /**
     *
     */
    private static final String DOWN_BUTTON_LABEL = "Down";

    /**
     *
     */
    private static final String UP_BUTTON_LABEL = "Up";

    /**
     *
     */
    private static final String REMOVE_BUTTON_LABEL = "Remove";

    /**
     *
     */
    private static final String ADD_BUTTON_LABEL = "Add";

    private static final NodeLogger LOGGER = NodeLogger.getLogger(TableEditor.class);

    /**
     * The table widget; <code>null</code> if none (before creation or after disposal).
     */
    private Table table; // pt++ : List -> Table

    /**
     * The button box containing the Add, Remove, Up, and Down buttons; <code>null</code> if none (before creation or
     * after disposal).
     */
    private Composite buttonComposite;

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

    /**
     * Creates a new table field editor
     */
    protected TableEditor() {
    }

    /**
     * Creates a table field editor.
     *
     * @param name the name of the preference this field editor works on
     * @param labelText the label text of the field editor
     * @param parent the parent of the field editor's control
     */
    protected TableEditor(final String name, final String labelText, final Composite parent) {
        init(name, labelText);
        createControl(parent);
    }

    /**
     * Notifies that the Add button has been pressed.
     */
    protected void addPressed() {
        LOGGER.debug("addPressed()");
        setPresentsDefaultValue(false);

        selectionChanged();
    }

    @Override
    protected void adjustForNumColumns(final int numColumns) {
        Control control = getLabelControl();
        ((GridData)control.getLayoutData()).horizontalSpan = numColumns;
        ((GridData)table.getLayoutData()).horizontalSpan = numColumns - 1;
    }

    /**
     * Creates the Add, Remove, Up, and Down button in the given button box.
     *
     * @param box the box for the buttons
     */
    private void createButtons(final Composite box) {
        addButton = createPushButton(box, ADD_BUTTON_LABEL);
        removeButton = createPushButton(box, REMOVE_BUTTON_LABEL);
        upButton = createPushButton(box, UP_BUTTON_LABEL);
        downButton = createPushButton(box, DOWN_BUTTON_LABEL);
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
        button.setText(JFaceResources.getString(key));
        button.setFont(parent.getFont());
        GridData data = new GridData(GridData.FILL_HORIZONTAL);
        int widthHint = convertHorizontalDLUsToPixels(button, IDialogConstants.BUTTON_WIDTH);
        data.widthHint = Math.max(widthHint, button.computeSize(SWT.DEFAULT, SWT.DEFAULT, true).x);
        button.setLayoutData(data);
        button.addSelectionListener(getSelectionListener());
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
                } else if (widget == table) {
                    selectionChanged();
                }
            }
        };
    }

    @Override
    protected void doFillIntoGrid(final Composite parent, final int numColumns) {
        Control control = getLabelControl(parent);
        GridData gd = new GridData();
        gd.horizontalSpan = numColumns;
        control.setLayoutData(gd);

        table = getTableControl(parent);
        gd = new GridData(GridData.FILL_HORIZONTAL);
        gd.verticalAlignment = GridData.FILL;
        gd.horizontalSpan = numColumns - 1;
        gd.grabExcessHorizontalSpace = true;
        table.setLayoutData(gd);

        buttonComposite = getButtonComposite(parent);
        gd = new GridData();
        gd.verticalAlignment = GridData.BEGINNING;
        buttonComposite.setLayoutData(gd);
    }

    /**
     * Notifies that the Down button has been pressed.
     */
    private void downPressed() {
        LOGGER.debug("downPressed() : ");
        swap(false);
    }

    /**
     * Returns this field editor's button box containing the Add, Remove, Up, and Down button.
     *
     * @param parent the parent control
     * @return the button box
     */
    public Composite getButtonComposite(final Composite parent) {
        LOGGER.debug("getButtonComposite() : ");
        if (buttonComposite == null) {
            buttonComposite = new Composite(parent, SWT.NULL);
            GridLayout layout = new GridLayout();
            layout.marginWidth = 0;
            buttonComposite.setLayout(layout);
            createButtons(buttonComposite);
            buttonComposite.addDisposeListener(event -> {
                addButton = null;
                removeButton = null;
                upButton = null;
                downButton = null;
                buttonComposite = null;
            });

        } else {
            checkParent(buttonComposite, parent);
        }

        selectionChanged();
        return buttonComposite;
    }

    /**
     * Returns this field editor's table control.
     *
     * @param parent the parent control
     * @return the table control
     */
    public Table getTableControl(final Composite parent) {
        LOGGER.debug("getTableControl() : ");

        if (table == null) {
            LOGGER.debug("getTableControl() : table == null -> new Table() ");
            table = new Table(parent, SWT.BORDER | SWT.SINGLE | SWT.FULL_SELECTION | SWT.V_SCROLL | SWT.H_SCROLL);
            table.setHeaderVisible(true);
            table.setFont(parent.getFont());
            table.addSelectionListener(getSelectionListener());
            table.addDisposeListener(event -> table = null);
            table.setHeaderVisible(true);
        } else {
            LOGGER.debug("getTableControl() : table != null -> checkParent() ");
            checkParent(table, parent);
        }

        return table;
    }

    /**
     * Creates and returns a new item for the table.
     * <p>
     * Subclasses must implement this method.
     * </p>
     *
     * @return a new item
     */
    protected abstract String getNewInputObject();

    @Override
    public int getNumberOfControls() {
        return 2;
    }

    /**
     * Returns this field editor's selection listener. The listener is created if necessary.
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
     * This method is internal to the framework; subclasses should not call this method.
     * </p>
     *
     * @return the shell
     */
    protected Shell getShell() {
        return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell();
    }

    /**
     * Splits the given string into a table of strings. This method is the converse of <code>createList</code>.
     * <p>
     * Subclasses must implement this method.
     * </p>
     *
     * @param stringList the string
     * @return an array of <code>String</code>
     * @see #createString
     */
    protected abstract String[][] parseString(String stringList);

    /**
     * Combines the given table of items into a single string. This method is the converse of <code>parseString</code>.
     * <p>
     * Subclasses must implement this method.
     * </p>
     *
     * @param items the table of items
     * @return the combined string
     * @see #parseString
     */
    protected abstract String createString(String[][] items); // TODO : pt++ : reflects the state when it was a ListEditor, must be updated

    /**
     * Notifies that the Remove button has been pressed.
     */
    protected void removePressed() {
        LOGGER.debug("removePressed()");

        setPresentsDefaultValue(false);

        int index = table.getSelectionIndex();
        if (index >= 0) {
            table.remove(index);
            table.select(index >= table.getItemCount() ? index - 1 : index);
            selectionChanged();
        }
    }

    /**
     * Invoked when the selection in the table has changed.
     *
     * <p>
     * The default implementation of this method utilizes the selection index and the size of the table to toggle the
     * enablement of the up, down and remove buttons.
     * </p>
     *
     * <p>
     * Sublcasses may override.
     * </p>
     *
     * @since 3.5
     */
    protected void selectionChanged() {

        int index = table.getSelectionIndex();
        int size = table.getItemCount();
        LOGGER.debug("selectionChanged() : index=" + index + " size=" + size);
        removeButton.setEnabled(index >= 0);
        upButton.setEnabled(size > 1 && index > 0);
        downButton.setEnabled(size > 1 && index >= 0 && index < size - 1);
    }

    @Override
    public void setFocus() {
        if (table != null) {
            table.setFocus();
        }
    }

    /**
     * Moves the currently selected item up or down.
     *
     * @param up <code>true</code> if the item should move up, and <code>false</code> if it should move down
     */
    private void swap(final boolean up) {
        LOGGER.debug("swap() : up=" + up + " NOT IMPLEMENTED ***********************");
        //TODO : pt++ : unfortunately you cannot specify the index of an item :
        //except when you create a TableItem() with specific index / (appended to end if no index constructor is used)

        // setColumnOrder(int[] order) <<<<<<< what about this ?

        //        setPresentsDefaultValue(false);
        //        int currentIndex = table.getSelectionIndex();
        //        int targetIndex  = up ? currentIndex - 1 : currentIndex + 1;
        //
        //
        //        if (currentIndex >= 0) {
        //            TableItem[] selection = table.getSelection();
        //
        //            Assert.isTrue(selection.length == 1);
        //            table.remove( currentIndex);
        //            table.add(selection[0], targetIndex);
        //            table. add(selection, targetIndex);
        //            table.setSelection(targetIndex);
        //        }
        //        selectionChanged();
    }

    /**
     * Notifies that the Up button has been pressed.
     */
    private void upPressed() {
        LOGGER.debug("upPressed()");
        swap(true);
    }

    /*
     * @see FieldEditor.setEnabled(boolean,Composite).
     */
    @Override
    public void setEnabled(final boolean enabled, final Composite parent) {
        LOGGER.debug("setEnabled()");
        super.setEnabled(enabled, parent);
        getTableControl(parent).setEnabled(enabled);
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
     * Return the Table.
     *
     * @return the table
     * @since 3.5
     */
    protected Table getTable() {
        return table;
    }

}
