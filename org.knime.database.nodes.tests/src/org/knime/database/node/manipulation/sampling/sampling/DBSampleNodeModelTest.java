/*
 * ------------------------------------------------------------------------
 *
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
 * ---------------------------------------------------------------------
 */

package org.knime.database.node.manipulation.sampling.sampling;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.junit.Assert.assertThat;

import java.sql.JDBCType;

import org.hamcrest.CoreMatchers;
import org.hamcrest.Matchers;
import org.junit.Ignore;
import org.junit.jupiter.api.Test;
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
public class DBSampleNodeModelTest extends DBNodeModelTest<DBSampleNodeModel> {

    @Override
    protected NodeFactory<DBSampleNodeModel> createNodeFactory() {
        return new DBSampleNodeFactory();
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
            closeConfigureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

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
        final PortObject[] portObjects = executeNode(new PortObject[]{createDBDataPortObject(getDBDataObject())});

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
        final PortObject[] portObjects = executeNode(new PortObject[]{createDBDataPortObject(getDBDataObject())});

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
        final PortObject[] portObjects = executeNode(new PortObject[]{createDBDataPortObject(getDBDataObject())});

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
        return createDBDataPortObjectSpec(getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USERID", IntCell.TYPE, JDBCType.INTEGER).with("USERNAME", StringCell.TYPE, JDBCType.VARCHAR).build();
    }

}
