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

package org.knime.database.node.manipulation.executor;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;

import java.sql.SQLException;

import org.hamcrest.CoreMatchers;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class DBExecutorNodeModelTest extends DBNodeModelTest<DBExecutorNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBExecutorNodeModel> createNodeFactory() {
        return new DBExecutorNodeFactory();
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        connectToInPorts(new PortObjectSpec[]{createDBSessionPortObjectSpec()});

        final NodeSettings settings = new NodeSettings("node_settings");
        setSettings(settings, true,
            "create table CUSTOMER(customerid int, customername varchar(30), "
                + "contactname varchar(20), country varchar(20))! \n " + "insert into CUSTOMER values(1,'a','a','b')!",
            "!");

        final PortObjectSpec[] inPortSpecs = new PortObjectSpec[]{createDBSessionPortObjectSpec()};

        // when
        final PortObjectSpec[] portObjectSpec = closeConfigureDialog(settings, inPortSpecs);

        assertThat(portObjectSpec, arrayWithSize(1));
        assertThat(portObjectSpec, CoreMatchers.is(inPortSpecs));
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        final PortObject[] inPorts = new PortObject[]{createDBSessionPortObject()};

        // when
        final PortObject[] portObjects = executeNode(inPorts);

        // then
        assertThat(portObjects, arrayWithSize(1));
        assertThat(portObjects, CoreMatchers.is(inPorts));

        final Object[][] dbResult = DBHelper.executeQuery("SELECT * FROM CUSTOMER");
        assertThat(dbResult, arrayWithSize(1));
        assertThat(dbResult[0][2], equalTo("a"));
        assertThat(dbResult[0][3], equalTo("b"));
    }

    public void configureSettings(final boolean multiLine, final String statement, final String separator)
        throws Throwable {
        registerDBSession();
        createNodeWithInputPorts();

        connectToInPorts(new PortObjectSpec[]{createDBSessionPortObjectSpec()});

        final NodeSettings settings = new NodeSettings("node_settings");
        setSettings(settings, multiLine, statement, separator);

        closeConfigureDialog(settings, new PortObjectSpec[]{createDBSessionPortObjectSpec()});
    }

    @Test
    public void failExecuteNode_withOutMultiline() throws Throwable {
        // given
        configureSettings(false, "create table b(id int)! insert into b values(1)", "!");

        m_thrown.expect(SQLException.class);
        m_thrown.expectMessage("Syntax error in SQL statement");

        // when
        executeNode(new PortObject[]{createDBSessionPortObject()});
    }

    @Test
    public void canExecuteNode_withMultipleStatements() throws Throwable {
        // given
        configureSettings(true, "create table B(id int)! insert into b values(1)", "!");

        // when
        executeNode(new PortObject[]{createDBSessionPortObject()});

        final Object[][] dbResult = DBHelper.executeQuery("SELECT * FROM B");
        assertThat(dbResult, arrayWithSize(1));
        assertThat(dbResult[0][0], equalTo(1));
    }

    @Test
    public void canExecuteNode_withEmptyLine_andSeparatorNotContainingLineBreak() throws Throwable {
        // given
        configureSettings(true, "\n! \ncreate table B(id int)! insert into b values(1) \n", "!");

        // when
        executeNode(new PortObject[]{createDBSessionPortObject()});

        final Object[][] dbResult = DBHelper.executeQuery("SELECT * FROM B");
        assertThat(dbResult, arrayWithSize(1));
        assertThat(dbResult[0][0], equalTo(1));
    }

    @Test
    public void canExecuteNode_withEmptyLine_andSeparatorContainingLineBreak() throws Throwable {
        // given
        configureSettings(true, "\n!\n \ncreate table B(id int)!\n insert into b values(1) \n", "!\n");

        // when
        executeNode(new PortObject[]{createDBSessionPortObject()});

        final Object[][] dbResult = DBHelper.executeQuery("SELECT * FROM B");
        assertThat(dbResult, arrayWithSize(1));
        assertThat(dbResult[0][0], equalTo(1));
    }

    private static void setSettings(final NodeSettings settings, final boolean multiLine, final String statement,
        final String separator) {
        settings.addBoolean(DBExecutorNodeModel.CFG_MULTIPLE_STATEMENT, multiLine);
        settings.addString(DBExecutorNodeModel.CFG_STATEMENT, statement);
        settings.addString(DBExecutorNodeModel.CFG_STATEMENT_SEPARATOR, separator);
    }

}
