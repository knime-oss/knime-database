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

package org.knime.database.node.manipulation.binning;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;

import java.sql.JDBCType;

import org.hamcrest.CoreMatchers;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.config.Config;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.node.manipulation.binning.numeric.DBNumericBinnerNodeFactory;
import org.knime.database.node.manipulation.binning.numeric.DBNumericBinnerNodeModel;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class DBNumericBinnerNodeModelTest extends DBNodeModelTest<DBNumericBinnerNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBNumericBinnerNodeModel> createNodeFactory() {
        return new DBNumericBinnerNodeFactory();
    }

    public void connectToInputPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (USER_ID INTEGER, USER_NAME varchar(20))");

        // when
        connectToInPorts(new PortObjectSpec[]{getDataPortObjectSpec()});
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        connectToInputPort();

        DBHelper.execute("INSERT INTO USER_TABLE VALUES (10, 'John')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (20, 'Anna')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (30, 'John')");

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialog(settings);

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfiureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

        assertThat(portObjectSpec, arrayWithSize(2));

        final DataTableSpec tableSpec = ((DBDataPortObjectSpec)portObjectSpec[0]).getData().getKNIMETableSpec();
        assertThat(tableSpec.getNumColumns(), equalTo(3));
        assertThat(tableSpec.getColumnNames()[2], CoreMatchers.containsString("userid_binned"));
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{new DBDataPortObject(getSessionID(), getDBDataObject())});

        // then
        final SQLQuery binnerQuery = ((DBDataPortObject)portObjects[0]).getData().getQuery();

        assertThat(portObjects, arrayWithSize(2));

        final Object[][] dbResult = DBHelper.executeQuery(binnerQuery.getQuery());
        assertThat(dbResult, arrayWithSize(3));
        assertThat(dbResult[0][1], equalTo(10));
        assertThat(dbResult[0][0], equalTo("John"));
        assertThat(dbResult[0][2], equalTo("asd"));
        assertThat(dbResult[1][2], equalTo("Bin1"));
        assertThat(dbResult[2][2], equalTo("Bin1"));
    }

    private static DBDataPortObjectSpec getDataPortObjectSpec() throws InvalidSettingsException {
        return DBDataPortObjectSpec.create(getSessionID(), () -> getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USER_ID", IntCell.TYPE, JDBCType.INTEGER).with("USER_NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();
    }

    private static void updateDialog(final NodeSettings settings) {
        final Config userIdConf = settings.addConfig("USER_ID");

        Config conf = userIdConf.addConfig("asd_0");
        conf.addString("bin_name", "asd");
        conf.addBoolean("left_open", true);
        conf.addDouble("left_value", Double.NEGATIVE_INFINITY);
        conf.addBoolean("right_open", true);
        conf.addDouble("right_value", 20);

        conf = userIdConf.addConfig("Bin1_1");
        conf.addString("bin_name", "Bin1");
        conf.addBoolean("left_open", false);
        conf.addDouble("left_value", 20);
        conf.addBoolean("right_open", false);
        conf.addDouble("right_value", Double.POSITIVE_INFINITY);

        settings.addString("USER_ID_is_appended", "userid_binned");

        conf = settings.addConfig("binned_columns");
        conf.addInt("array-size", 1);
        conf.addString("0", "USER_ID");
    }

}
