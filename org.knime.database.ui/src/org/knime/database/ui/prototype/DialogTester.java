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
package org.knime.database.ui.prototype;

import java.util.Properties;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.MessageBox;
import org.eclipse.swt.widgets.Shell;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.SQLQuery;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.ui.DriverEditorDialog;
import org.knime.database.ui.data.SettableDriverLocator;

public final class DialogTester {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DialogTester.class);

    public static void main(final String[] args) {
        Display display = new Display();
        Shell shell = new Shell(display);

        shell.addListener(SWT.Close, new Listener() {
            @Override
            public void handleEvent(final Event event) {
                int style = SWT.APPLICATION_MODAL | SWT.YES | SWT.NO;
                MessageBox messageBox = new MessageBox(shell, style);
                messageBox.setText("Information");
                messageBox.setMessage("Close the shell?");
                event.doit = messageBox.open() == SWT.YES;
            }
        });

        Properties dbSpecificProperties = new Properties();
        dbSpecificProperties.put("propertyKey1", "propertyValue1");
        dbSpecificProperties.put("propertyKey2", "propertyValue2");
        dbSpecificProperties.put("propertyKey3", "propertyValue3");
        KNIMEDBProperties knimedbProperties =
            new KNIMEDBProperties(1, "identifierQuoteString", new SQLQuery("Some dummy query"), dbSpecificProperties);
        JdbcProperties jdbcProperties = new JdbcProperties(dbSpecificProperties);

        final SettableDriverLocator driverLocator = new SettableDriverLocator("Name 3",
            new String[]{"File 1", "File 2"}, "Class name 1", new DBType("DB Type 1"), "Description",
            "jdbc:oracle:<drivertype>:@<database>", "1502", knimedbProperties, jdbcProperties);

        LOGGER.info("main() : getJdbcProperties() = " + driverLocator.getJdbcProperties().getProperties());
        LOGGER.info("main() : getKNIMEDBProperties().getDBSpecificProperties() = "
            + driverLocator.getKNIMEDBProperties().getDBSpecificProperties());

        DriverEditorDialog driverEditorDialog = new DriverEditorDialog(shell, driverLocator, false);

        driverEditorDialog.open();

        while (!shell.isDisposed()) {
            if (!display.readAndDispatch()) {
                display.sleep();
            }
        }
    }

    private DialogTester() {
        throw new UnsupportedOperationException();
    }

}
