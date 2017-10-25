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
 *   Oct 25, 2017 (Tamas_Pacsay): created
 */
package org.knime.database.ui;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.TableEditor;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;

/**
 * A separate listener that enables editing of an existing cell in the Table specified. It can be triggered by the
 * clicking into a cell.
 *
 * @author Tamas_Pacsay
 */
public class TableMouseDownListener implements Listener {

    private final Table m_table;

    private final TableEditor m_editor;

    private boolean m_contentChanged = false;

    /**
     * @param table the table to work on
     */
    public TableMouseDownListener(final Table table) {
        m_table = table;

        m_editor = new TableEditor( m_table);
        m_editor.horizontalAlignment = SWT.LEFT;
        m_editor.grabHorizontal = true;
    }

    @Override
    public void handleEvent(final Event event) {

        Rectangle clientArea = m_table.getClientArea();
        Point pointClicked = new Point(event.x, event.y);
        int index = m_table.getTopIndex();

        while (index < m_table.getItemCount()) {
            boolean visible = false;
            final TableItem item = m_table.getItem(index);

            for (int i = 0; i < m_table.getColumnCount(); i++) {
                Rectangle actualTableItemBounds = item.getBounds(i);
                if (actualTableItemBounds.contains(pointClicked)) {
                    final int column = i;
                    final Text text = new Text(m_table, SWT.NONE);
                    Listener textListener = (evt) -> {
                                                            switch (evt.type) {
                                                                case SWT.FocusOut:
                                                                    item.setText(column, text.getText());
                                                                    text.dispose();
                                                                    break;

                                                                case SWT.Traverse:
                                                                    switch (evt.detail) {
                                                                        case SWT.TRAVERSE_RETURN:
                                                                            item.setText(column, text.getText());
                                                                            // FALL THROUGH
                                                                        case SWT.TRAVERSE_ESCAPE:
                                                                            text.dispose();
                                                                            evt.doit = false;
                                                                        default:
                                                                    }
                                                                    break;

                                                                default:
                                                            };
                                                        };

                    text.addListener(SWT.FocusOut, textListener);
                    text.addListener(SWT.Traverse, textListener);
                    m_editor.setEditor(text, item, i);
                    text.setText(item.getText(i));
                    text.selectAll();
                    text.setFocus();

                    text.addModifyListener( evt -> { m_contentChanged = true;});

                    return;
                }

                if (!visible && actualTableItemBounds.intersects(clientArea)) {
                    visible = true;
                }
            }

            if (!visible) {
                return;
            }

            index++;
        }
    }

    public boolean isContentChanged() {
        return m_contentChanged;
    }
}