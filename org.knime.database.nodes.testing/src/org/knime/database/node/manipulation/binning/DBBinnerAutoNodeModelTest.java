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
import org.knime.database.node.manipulation.binning.auto.DBBinnerAutoNodeFactory;
import org.knime.database.node.manipulation.binning.auto.DBBinnerAutoNodeModel;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.node.testing.framework.helper.SettingsHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class DBBinnerAutoNodeModelTest extends DBNodeModelTest<DBBinnerAutoNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBBinnerAutoNodeModel> createNodeFactory() {
        return new DBBinnerAutoNodeFactory();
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
        assertThat(tableSpec.getColumnNames()[2], CoreMatchers.containsString("USER_ID [Binned]"));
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
        assertThat(dbResult[0][2], equalTo("Bin 1"));
        assertThat(dbResult[2][2], equalTo("Bin 3"));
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
        SettingsHelper.addConfigForColumnSelection(settings, "column-filter", new String[]{"USERID"}, new String[]{});
        setSettings(settings, 3, false, false, "NUMBERED");
    }

    private static void setSettings(final NodeSettings settings, final int binCount, final boolean integerBound,
        final boolean replaceColumn, final String binNaming) {

        final Config conf = settings.addConfig("SAMPLE_QUANTILES");
        conf.addInt("array-size", 5);
        conf.addDouble("0", 0.0);
        conf.addDouble("1", 0.25);
        conf.addDouble("2", 0.5);
        conf.addDouble("3", 0.75);
        conf.addDouble("4", 1.0);

        settings.addBoolean("advancedFormatting", false);
        settings.addString("outputFormat", "STANDARD");
        settings.addInt("precision", 3);
        settings.addString("precisionMode", "DECIMAL");
        settings.addString("roundingMode", "HALF_UP");
        settings.addString("method", "FIXED_NUMBER");
        settings.addString("equalityMethod", "WIDTH");
        settings.addInt("binCount", binCount);
        settings.addBoolean("integerBounds", integerBound);
        settings.addBoolean("replaceColumn", replaceColumn);
        settings.addString("binNaming", binNaming);
        //EDGES, MIDPOINTS, NUMBERED
    }

}
