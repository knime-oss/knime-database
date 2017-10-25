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
 *   Oct 20, 2017 (Tamas_Pacsay): created
 */
package org.knime.database.ui.guihelper;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionListener;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Link;
import org.eclipse.swt.widgets.MessageBox;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

/**
 * Some helper functions for creation of
 * - Label + Text
 * - Label + Combo
 * ...
 *
 * @author Tamas_Pacsay
 */
public class GuiHelper {

    public static Group createControlGroup(final Composite parent, final String label, final int columns, final int layoutStyle, final int widthHint) {
        Group group = new Group(parent, SWT.NONE);
        group.setText(label);

        GridData gridData = new GridData(layoutStyle);
        if (widthHint > 0) {
            gridData.widthHint = widthHint;
        }
        group.setLayoutData(gridData);

        GridLayout gridLayout = new GridLayout(columns, false);
        group.setLayout(gridLayout);

        return group;
    }

    public static Text createLabelText(final Composite parent, final String label, final String value) {
        return createLabelText(parent, label, value, SWT.BORDER);
    }

    public static Text createLabelText(final Composite parent, final String label, final String value,
        final int style) {
        return createLabelText(parent, label, value, style, new GridData(GridData.FILL_HORIZONTAL));
    }

    public static Text createLabelText(final Composite parent, final String labelText, final String value,
        final int style, final Object layoutData) {
        createLabel(parent, labelText);

        Text text = new Text(parent, style);

        if (value != null) {
            text.setText(value);
        }

        if (layoutData != null) {
            text.setLayoutData(layoutData);
        }

        return text;
    }

    public static Combo createLabelCombo(final Composite parent, final String label, final int style) {
        return createLabelCombo(parent, label, null, style);
    }

    public static Combo createLabelCombo(final Composite parent, final String label, final String tooltip,
        final int style) {
        Label labelControl = createLabel(parent, label);
        if (tooltip != null) {
            labelControl.setToolTipText(tooltip);
        }

        final Combo combo = new Combo(parent, style);
        combo.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));
        if (tooltip != null) {
            combo.setToolTipText(tooltip);
        }

        return combo;
    }

    public static Label createLabel(final Composite parent, final String label) {
        Label textLabel = new Label(parent, SWT.NONE);
        textLabel.setText(label + ": "); //$NON-NLS-1$
        GridData gridData = new GridData(GridData.VERTICAL_ALIGN_BEGINNING);
        //        gridData.horizontalSpan = 1;
        textLabel.setLayoutData(gridData);
        return textLabel;
    }

    public static Button createToolButton(final Composite parent, final String text,
        final SelectionListener selectionListener) {
        Button button = new Button(parent, SWT.PUSH);
        button.setText(text);
        button.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));
        if (selectionListener != null) {
            button.addSelectionListener(selectionListener);
        }
        return button;
    }

    public static boolean confirmAction(final String title, final String message) {
        //        MessageDialog messageDialog;
        Shell activeShell = Display.getDefault().getActiveShell(); // TODO : pt++ : will do it hopefully Window::shell ???
        MessageBox messageBox = new MessageBox(activeShell, SWT.ICON_QUESTION | SWT.YES | SWT.NO);
        ;
        messageBox.setText(title);
        messageBox.setMessage(message);
        int userSelection = messageBox.open();

        return userSelection == SWT.YES;
    }

    // TODO : pt++ bad naming SOME COMMON UTILS --------------------------------------------------------------------------------------------------------------------------------------
    public static String mapNullToEmpty(final String value) {
        return value == null ? "" : value;
    }

    public static boolean isEmpty(final CharSequence value) {
        return value == null || value.length() == 0;
    }

    public static Link createLink(final Composite parent, final String text, final SelectionListener listener) {
        Link link = new Link(parent, SWT.NONE);
        link.setText(text);
        link.addSelectionListener(listener);
        return link;
    }

}
