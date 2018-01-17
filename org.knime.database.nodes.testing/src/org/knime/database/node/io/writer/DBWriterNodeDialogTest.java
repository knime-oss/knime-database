/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.node.io.writer;

import static org.knime.database.node.component.typeconverter.SettingsModelTypeConverter.KEY_NAME;
import static org.knime.database.node.component.typeconverter.SettingsModelTypeConverter.KEY_TYPE;
import static org.knime.database.node.component.typeconverter.SettingsModelTypeConverter.KEY_TYPE_CONVERT_ID;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.def.IntCell;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.config.Config;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.testing.framework.DBNodeDialogTest;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBSessionPortObjectSpec;

@SuppressWarnings("javadoc")
public class DBWriterNodeDialogTest extends DBNodeDialogTest<DBWriterNodeDialog, DBWriterNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBWriterNodeModel> createNodeFactory() {
        return new DBWriterNodeFactory();
    }

    @Test
    public void failOpenDialog_whenDBSessionPortIsNotPresent() throws Throwable {
        // given

        final NodeSettings settings = new NodeSettings("node_settings");
        settings.addConfig("dbTable");

        final PortObjectSpec[] specs = new PortObjectSpec[]{DataHelper.dataTableSpecBulder().build(), null};

        // expect
        m_thrown.expect(NotConfigurableException.class);
        m_thrown.expectMessage("Wrong input port specifications");

        // when
        openDialogPane(settings, specs);

        // then no exceptions
    }

    @Test
    public void canOpenDialog() throws Throwable {
        // given
        registerDBSession();

        final NodeSettings settings = new NodeSettings("node_settings");

        final Config dbTable = settings.addConfig("dbTable");
        dbTable.addString("schema", "PUBLIC");
        dbTable.addString("table", "USER_TABLE");

        settings.addInt("batchSize", 3);

        settings.addBoolean("failOnError", true);

        // Type Converter table...
        final Config elements = settings.addConfig("DBWriterRowElements");

        // USERID
        final Config row0 = elements.addConfig("row_0");
        row0.addString(KEY_NAME, "USERID");
        IntCell.TYPE.save(row0.addConfig(KEY_TYPE));
        row0.addString(KEY_TYPE_CONVERT_ID, "intConverter");

        final PortObjectSpec[] specs = new PortObjectSpec[]{DataHelper.dataTableSpecBulder().build(), new DBSessionPortObjectSpec(SESSION_ID)};

        // when
        openDialogPane(settings, specs);

        // then no exceptions
    }

}
