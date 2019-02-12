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

import java.util.Arrays;
import java.util.Properties;

import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.events.SelectionListener;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Widget;
import org.eclipse.ui.PlatformUI;
import org.knime.core.node.NodeLogger;

/**
 * The database properties editor.
 */
public class DatabasePropertiesEditor {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabasePropertiesEditor.class);

    /**
     * When adding a new, empty row this is used as content.
     */
    private static final String[] EMPTY_PROPERTY_TABLE_ROW = new String[]{"", ""};

    /**
     *
     */
    private static final int TABLE_COLUMN_WIDTH = 140;

    /**
     * Number of GridLayout columns.
     */
    protected static final int NO_OF_GRID_DATA_COLUMNS = 4;

    /**
     * The width of buttons columns (&lt; {@link #NO_OF_GRID_DATA_COLUMNS}).
     */
    protected static final int BUTTONS_WIDTH = 1;

    /**
     * Gap between label and control.
     */
    protected static final int HORIZONTAL_GAP = 8;

    /**
    *
    */
    private static final String REMOVE_BUTTON_LABEL = "Remove";

    /**
    *
    */
    private static final String ADD_BUTTON_LABEL = "Add";

    private boolean m_contentChanged = false;

    /**
     * The m_table widget; <code>null</code> if none (before creation or after disposal).
     */
    private Table m_table;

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
     * The selection listener.
     */
    private volatile SelectionListener m_selectionListener;

    private TableMouseDownListener m_tableMouseDownListener;

    /**
     * Creates a m_table field editor.
     *
     * @param name the name of the preference this field editor works on
     * @param labelText the label text of the field editor
     * @param parent the parent of the field editor's control
     * @param newProperties {@link Properties}
     */
    protected DatabasePropertiesEditor(final String name, final String labelText, final Composite parent,
        final Properties newProperties) {
        createControl(parent);

        fillInProperties(newProperties);
    }

    /**
     * Returns if whether or not the properties have been changed. The member variable is set when deleting an entry,
     * while the listener carries another variable for item changing : modification / adding.
     *
     * @return if properties have changed ...
     */
    public boolean isContentChanged() {
        boolean contentChanged = false;

        if (m_tableMouseDownListener != null) {
            contentChanged = m_contentChanged || m_tableMouseDownListener.isContentChanged();
        } else {
            contentChanged = m_contentChanged;
        }

        return contentChanged;
    }

    /**
     * @return the {@link Properties}
     */
    public Properties getProperties() {
        final Properties propertiesEdited = new Properties();
        final TableItem[] items = m_table.getItems();
        Arrays.stream(items).forEach(item -> propertiesEdited.setProperty(item.getText(0), item.getText(1)));
        return propertiesEdited;
    }

    /**
     * Creates this field editor's main control containing all of its basic controls.
     *
     * @param parent the parent control
     */
    protected void createControl(final Composite parent) {
        final GridLayout layout = new GridLayout();
        layout.numColumns = NO_OF_GRID_DATA_COLUMNS;
        layout.marginWidth = 0;
        layout.marginHeight = 0;
        layout.horizontalSpacing = HORIZONTAL_GAP;
        parent.setLayout(layout);

        m_table = createTableControl(parent);

        m_buttonComposite = createButtonComposite(parent);
    }

    private void fillInProperties(final Properties propertiesEdited) {
        final TableColumn propertyNameColumn = new TableColumn(m_table, SWT.CENTER);
        final TableColumn propertyValueColumn = new TableColumn(m_table, SWT.CENTER);

        propertyNameColumn.setText("Property name");
        propertyValueColumn.setText("Property value");

        propertyNameColumn.setWidth(TABLE_COLUMN_WIDTH);
        propertyValueColumn.setWidth(TABLE_COLUMN_WIDTH);

        if (propertiesEdited != null && !propertiesEdited.isEmpty()) {
            propertiesEdited.forEach((propertyName, value) -> {
                final TableItem ti = new TableItem(m_table, SWT.NONE);
                ti.setText(new String[]{(String)propertyName, (String)value});
            });
        }
    }

    /**
     * Notifies that the Add button has been pressed.
     */
    protected void addPressed() {
        LOGGER.debug("addPressed()");

        final int selectedRow = m_table.getItemCount();

        final TableItem item = new TableItem(m_table, SWT.NONE, selectedRow);
        item.setText(EMPTY_PROPERTY_TABLE_ROW);

        selectionChanged();

        triggerTableCellEditForNewLineFirstColumn(item);
    }

    /**
     * To show the user the new entry created mimic a click into its first cell, so that an editor will be opened.
     *
     * @param item the new row just created
     */
    protected void triggerTableCellEditForNewLineFirstColumn(final TableItem item) {
        final Event clickEvent = new Event();
        clickEvent.x = item.getBounds().x + item.getBounds().width / 2;
        clickEvent.y = item.getBounds().y + item.getBounds().height / 2;

        m_tableMouseDownListener.handleEvent(clickEvent);
    }

    /**
     * Creates the Add, Remove, Up, and Down button in the given button box.
     *
     * @param box the box for the buttons
     */
    private void createButtons(final Composite box) {
        m_addButton = createPushButton(box, ADD_BUTTON_LABEL);
        m_removeButton = createPushButton(box, REMOVE_BUTTON_LABEL);
    }

    /**
     * Helper method to create a push button.
     *
     * @param parent the parent control
     * @param key the resource name used to supply the button's label text
     * @return Button
     */
    private Button createPushButton(final Composite parent, final String key) {
        final Button button = new Button(parent, SWT.PUSH);
        button.setText(JFaceResources.getString(key));
        button.setFont(parent.getFont());

        final GridData gridData = new GridData(SWT.FILL, SWT.NONE, true, false);
        button.setLayoutData(gridData);
        button.addSelectionListener(getSelectionListener());
        return button;
    }

    /**
     * Returns this field editor's button box containing the Add, Remove, Up, and Down button.
     *
     * @param parent the parent control
     * @return the button box
     */
    private Composite createButtonComposite(final Composite parent) {
        LOGGER.debug("createButtonComposite() : ");

        m_buttonComposite = new Composite(parent, SWT.NULL);
        final GridLayout layout = new GridLayout();
        layout.marginWidth = 0;
        m_buttonComposite.setLayout(layout);

        final GridData buttonCompositeGridData = new GridData();
        buttonCompositeGridData.verticalAlignment = GridData.BEGINNING;
        m_buttonComposite.setLayoutData(buttonCompositeGridData);

        createButtons(m_buttonComposite);

        m_buttonComposite.addDisposeListener(event -> {
            m_addButton = null;
            m_removeButton = null;
            m_buttonComposite = null;
        });

        selectionChanged();

        return m_buttonComposite;
    }

    /**
     * Returns this field editor's m_table control.
     *
     * @param parent the parent control
     * @return the m_table control
     */
    public Table createTableControl(final Composite parent) {
        LOGGER.debug("createTableControl() : ");

        if (m_table == null) {
            LOGGER.debug("createTableControl() : m_table == null -> new Table() ");
            m_table = new Table(parent, SWT.BORDER | SWT.SINGLE | SWT.FULL_SELECTION | SWT.V_SCROLL | SWT.H_SCROLL);
            m_table.setHeaderVisible(true);
            m_table.setLinesVisible(true);

            final Display display = Display.getCurrent();
            final Color colorTitleBackground = display.getSystemColor(SWT.COLOR_LIST_BACKGROUND);
            m_table.setBackground(colorTitleBackground);

            m_table.setFont(parent.getFont());
            m_table.addSelectionListener(getSelectionListener());
            m_table.addDisposeListener(event -> m_table = null);

            final GridData tableControlGridData = new GridData(GridData.FILL_HORIZONTAL);
            tableControlGridData.verticalAlignment = GridData.FILL;
            tableControlGridData.horizontalSpan = NO_OF_GRID_DATA_COLUMNS - BUTTONS_WIDTH;
            tableControlGridData.grabExcessHorizontalSpace = true;
            tableControlGridData.grabExcessVerticalSpace = true;
            m_table.setLayoutData(tableControlGridData);

            m_tableMouseDownListener = new TableMouseDownListener(m_table);

            m_table.addListener(SWT.MouseDown, m_tableMouseDownListener);
        }

        return m_table;
    }

    /**
     * Returns this field editor's selection listener. The listener is created if necessary.
     *
     * @return the selection listener
     */
    private SelectionListener getSelectionListener() {
        SelectionListener selectionListener = m_selectionListener;
        if (selectionListener == null) {
            synchronized (this) {
                selectionListener = m_selectionListener;
                if (selectionListener == null) {
                    selectionListener = new SelectionAdapter() {
                        @Override
                        public void widgetSelected(final SelectionEvent event) {
                            final Widget widget = event.widget;
                            if (widget == m_addButton) {
                                addPressed();
                            } else if (widget == m_removeButton) {
                                removePressed();
                            } else if (widget == m_table) {
                                selectionChanged();
                            }
                        }
                    };
                    m_selectionListener = selectionListener;
                }
            }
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
     * Notifies that the Remove button has been pressed.
     */
    protected void removePressed() {
        LOGGER.debug("removePressed()");

        final int index = m_table.getSelectionIndex();
        if (index >= 0) {
            m_table.remove(index);
            m_table.select(index >= m_table.getItemCount() ? index - 1 : index);

            m_contentChanged = true;

            log("DatabasePropertiesEditor::removePressed() : m_contentChanged = true;");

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
     */
    protected void selectionChanged() {
        final int index = m_table.getSelectionIndex();

        LOGGER.debug("selectionChanged() : index=" + index + " size=" + m_table.getItemCount());
        m_removeButton.setEnabled(index >= 0);
    }

    /**
     * Return the Table.
     *
     * @return the m_table
     */
    protected Table getTable() {
        return m_table;
    }

    private static void log(final String logEntry) {
        LOGGER.debug(logEntry);
    }
}
