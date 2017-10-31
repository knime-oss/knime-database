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
     * The m_table widget; <code>null</code> if none (before creation or after disposal).
     */
    private Table m_table; // pt++ : List -> Table

    /**
     * The button box containing the Add, Remove, Up, and Down buttons; <code>null</code> if none (before creation or
     * after disposal).
     */
    private Composite m_buttonComposite;

    /**
     * The Add button.
     */
    private Button m_addButton;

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

    /**
     * Creates a new m_table field editor
     */
    protected TableEditor() {
    }

    /**
     * Creates a m_table field editor.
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
        ((GridData)m_table.getLayoutData()).horizontalSpan = numColumns - 1;
    }

    /**
     * Creates the Add, Remove, Up, and Down button in the given button box.
     *
     * @param box the box for the buttons
     */
    private void createButtons(final Composite box) {
        m_addButton = createPushButton(box, ADD_BUTTON_LABEL);
        m_removeButton = createPushButton(box, REMOVE_BUTTON_LABEL);
        m_upButton = createPushButton(box, UP_BUTTON_LABEL);
        m_downButton = createPushButton(box, DOWN_BUTTON_LABEL);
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
        m_selectionListener = new SelectionAdapter() {
            @Override
            public void widgetSelected(final SelectionEvent event) {
                Widget widget = event.widget;
                if (widget == m_addButton) {
                    addPressed();
                } else if (widget == m_removeButton) {
                    removePressed();
                } else if (widget == m_upButton) {
                    upPressed();
                } else if (widget == m_downButton) {
                    downPressed();
                } else if (widget == m_table) {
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

        m_table = getTableControl(parent);
        gd = new GridData(GridData.FILL_HORIZONTAL);
        gd.verticalAlignment = GridData.FILL;
        gd.horizontalSpan = numColumns - 1;
        gd.grabExcessHorizontalSpace = true;
        m_table.setLayoutData(gd);

        m_buttonComposite = getButtonComposite(parent);
        gd = new GridData();
        gd.verticalAlignment = GridData.BEGINNING;
        m_buttonComposite.setLayoutData(gd);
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
        if (m_buttonComposite == null) {
            m_buttonComposite = new Composite(parent, SWT.NULL);
            GridLayout layout = new GridLayout();
            layout.marginWidth = 0;
            m_buttonComposite.setLayout(layout);
            createButtons(m_buttonComposite);
            m_buttonComposite.addDisposeListener(event -> {
                m_addButton = null;
                m_removeButton = null;
                m_upButton = null;
                m_downButton = null;
                m_buttonComposite = null;
            });

        } else {
            checkParent(m_buttonComposite, parent);
        }

        selectionChanged();
        return m_buttonComposite;
    }

    /**
     * Returns this field editor's m_table control.
     *
     * @param parent the parent control
     * @return the m_table control
     */
    public Table getTableControl(final Composite parent) {
        LOGGER.debug("getTableControl() : ");

        if (m_table == null) {
            LOGGER.debug("getTableControl() : m_table == null -> new Table() ");
            m_table = new Table(parent, SWT.BORDER | SWT.SINGLE | SWT.FULL_SELECTION | SWT.V_SCROLL | SWT.H_SCROLL);
            m_table.setHeaderVisible(true);
            m_table.setFont(parent.getFont());
            m_table.addSelectionListener(getSelectionListener());
            m_table.addDisposeListener(event -> m_table = null);
            m_table.setHeaderVisible(true);
        } else {
            LOGGER.debug("getTableControl() : m_table != null -> checkParent() ");
            checkParent(m_table, parent);
        }

        return m_table;
    }

    /**
     * Creates and returns a new item for the m_table.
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
        if (m_selectionListener == null) {
            createSelectionListener();
        }
        return m_selectionListener;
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
     * Splits the given string into a m_table of strings. This method is the converse of <code>createList</code>.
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
     * Combines the given m_table of items into a single string. This method is the converse of <code>parseString</code>.
     * <p>
     * Subclasses must implement this method.
     * </p>
     *
     * @param items the m_table of items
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

        int index = m_table.getSelectionIndex();
        if (index >= 0) {
            m_table.remove(index);
            m_table.select(index >= m_table.getItemCount() ? index - 1 : index);
            selectionChanged();
        }
    }

    /**
     * Invoked when the selection in the m_table has changed.
     *
     * <p>
     * The default implementation of this method utilizes the selection index and the size of the m_table to toggle the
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

        int index = m_table.getSelectionIndex();
        int size = m_table.getItemCount();
        LOGGER.debug("selectionChanged() : index=" + index + " size=" + size);
        m_removeButton.setEnabled(index >= 0);
        m_upButton.setEnabled(size > 1 && index > 0);
        m_downButton.setEnabled(size > 1 && index >= 0 && index < size - 1);
    }

    @Override
    public void setFocus() {
        if (m_table != null) {
            m_table.setFocus();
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
        //        int currentIndex = m_table.getSelectionIndex();
        //        int targetIndex  = up ? currentIndex - 1 : currentIndex + 1;
        //
        //
        //        if (currentIndex >= 0) {
        //            TableItem[] selection = m_table.getSelection();
        //
        //            Assert.isTrue(selection.length == 1);
        //            m_table.remove( currentIndex);
        //            m_table.add(selection[0], targetIndex);
        //            m_table. add(selection, targetIndex);
        //            m_table.setSelection(targetIndex);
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
        m_addButton.setEnabled(enabled);
        m_removeButton.setEnabled(enabled);
        m_upButton.setEnabled(enabled);
        m_downButton.setEnabled(enabled);
    }

    /**
     * Return the Add button.
     *
     * @return the button
     * @since 3.5
     */
    protected Button getAddButton() {
        return m_addButton;
    }

    /**
     * Return the Remove button.
     *
     * @return the button
     * @since 3.5
     */
    protected Button getRemoveButton() {
        return m_removeButton;
    }

    /**
     * Return the Up button.
     *
     * @return the button
     * @since 3.5
     */
    protected Button getUpButton() {
        return m_upButton;
    }

    /**
     * Return the Down button.
     *
     * @return the button
     * @since 3.5
     */
    protected Button getDownButton() {
        return m_downButton;
    }

    /**
     * Return the Table.
     *
     * @return the m_table
     * @since 3.5
     */
    protected Table getTable() {
        return m_table;
    }

}
