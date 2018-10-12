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

package org.knime.database.node.manipulation.sampling.sampling;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.junit.Assert.assertThat;

import java.sql.JDBCType;

import org.hamcrest.CoreMatchers;
import org.hamcrest.Matchers;
import org.junit.Ignore;
import org.junit.Test;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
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
public class DBSamplingNodeModelTest extends DBNodeModelTest<DBSamplingNodeModel> {

    @Override
    protected NodeFactory<DBSamplingNodeModel> createNodeFactory() {
        return new DBSamplingNodeFactory();
    }

    @Test
    public void canConnectToInPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE user_table (userid INTEGER, username varchar(20))");

        // when
        final PortObjectSpec[] portObjectSpec = connectToInPorts(new PortObjectSpec[]{getDataPortObjectSpec()});

        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(1));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DBDataPortObjectSpec.class));
    }

    @Test
    public void canConfigureNode_withAbsoluteLimit() throws Throwable {
        canConfigureNode(true, false);
    }

    @Test
    public void canConfigureNode_withRelativeLimit() throws Throwable {
        canConfigureNode(false, false);
    }

    @Test
    @Ignore
    public void canConfigureNode_withStratifiedSampling() throws Throwable {
        canConfigureNode(true, true);
    }

    private void canConfigureNode(final boolean isAbsolute, final boolean isStratifiedSampling) throws Throwable {
        // given
        canConnectToInPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings, isAbsolute);

        if (isStratifiedSampling) {
            settings.addString("samplingMethod", "STRATIFIED");
            settings.addString("classColumn", "USERNAME");
        }

        final PortObjectSpec[] portObjectSpec =
            closeConfiureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

        // then
        assertThat(portObjectSpec, arrayWithSize(1));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DBDataPortObjectSpec.class));
        final DBDataPortObjectSpec dataPortSpec = DBDataPortObjectSpec.class.cast(portObjectSpec[0]);

        final Object[][] dbResult = DBHelper.executeQuery(dataPortSpec.getData().getQuery().getQuery());
        assertThat(dbResult, arrayWithSize(0));
    }

    @Test
    public void canExecuteNode_withAbsoluteLimit() throws Throwable {
        // given
        canConfigureNode_withAbsoluteLimit();

        DBHelper.execute("INSERT INTO USER_TABLE VALUES (1, 'John')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (2, 'Anna')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (3, 'Emma')");

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{new DBDataPortObject(getSessionID(), getDBDataObject())});

        // then
        final DBDataPortObject dataPort = DBDataPortObject.class.cast(portObjects[0]);
        final String query = dataPort.getData().getQuery().getQuery();

        assertThat(portObjects, arrayWithSize(1));
        final Object[][] dbResult = DBHelper.executeQuery(query);
        assertThat(dbResult, arrayWithSize(2));
        assertThat(dbResult[1][1], CoreMatchers.is("Anna"));
    }

    @Test
    public void canExecuteNode_withRelativeLimit() throws Throwable {
        // given
        canConfigureNode_withRelativeLimit();

        DBHelper.execute("INSERT INTO USER_TABLE VALUES (1, 'John')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (2, 'Anna')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (3, 'Emma')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (4, 'Mark')");

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{new DBDataPortObject(getSessionID(), getDBDataObject())});

        // then
        final DBDataPortObject dataPort = DBDataPortObject.class.cast(portObjects[0]);
        final String query = dataPort.getData().getQuery().getQuery();

        assertThat(portObjects, arrayWithSize(1));
        final Object[][] dbResult = DBHelper.executeQuery(query);
        assertThat(dbResult, arrayWithSize(1));
        assertThat(dbResult[0][1], CoreMatchers.is("John"));
    }

    private static void updateDialogSettings(final NodeSettings settings, final boolean isAbsoulte) {
        settings.addString("method", isAbsoulte ? "ABSOLUTE" : "RELATIVE");
        settings.addString("samplingMethod", "FIRST");
        settings.addInt("count", 2);
        settings.addDouble("fraction", 25.0);
    }

    @Test
    @Ignore
    public void canExecuteNode_withStratifiedSampling() throws Throwable {
        // given
        canConfigureNode_withStratifiedSampling();

        DBHelper.execute("INSERT INTO USER_TABLE VALUES (1, 'Anna')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (2, 'John')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (3, 'Anna')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (4, 'Anna')");

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{new DBDataPortObject(getSessionID(), getDBDataObject())});

        // then
        final DBDataPortObject dataPort = DBDataPortObject.class.cast(portObjects[0]);
        final String query = dataPort.getData().getQuery().getQuery();

        assertThat(portObjects, arrayWithSize(1));
        final Object[][] dbResult = DBHelper.executeQuery(query);
        assertThat(dbResult, arrayWithSize(2));
        assertThat(dbResult[0][1], CoreMatchers.is("Anna"));
        assertThat(dbResult[1][1], CoreMatchers.is("Anna"));
    }

    private static DBDataPortObjectSpec getDataPortObjectSpec() throws InvalidSettingsException {
        return DBDataPortObjectSpec.create(getSessionID(), () -> getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USERID", IntCell.TYPE, JDBCType.INTEGER).with("USERNAME", StringCell.TYPE, JDBCType.VARCHAR).build();
    }

}
