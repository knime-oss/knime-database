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

package org.knime.database.node.manipulation.executor;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.SQLException;

import org.hamcrest.CoreMatchers;
import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.Test;
import org.knime.core.node.InvalidSettingsException;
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

    private static final String UNCONFIGURED_EXCEPTION = "Please provide a SQL statement";

    @Override
    protected NodeFactory<DBExecutorNodeModel> createNodeFactory() {
        return new DBExecutorNodeFactory();
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        try {
            connectToInPorts(new PortObjectSpec[]{createDBSessionPortObjectSpec()});
        } catch (InvalidSettingsException e) {
            //expected exception thrown by the configure method until node is properly configured
            if (!UNCONFIGURED_EXCEPTION.equals(e.getMessage())) {
                throw e;
            }
        }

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
        try {
            connectToInPorts(new PortObjectSpec[]{createDBSessionPortObjectSpec()});
        } catch (InvalidSettingsException e) {
            //expected exception thrown by the configure method until node is properly configured
            if (!UNCONFIGURED_EXCEPTION.equals(e.getMessage())) {
                throw e;
            }
        }
        final NodeSettings settings = new NodeSettings("node_settings");
        setSettings(settings, multiLine, statement, separator);

        closeConfigureDialog(settings, new PortObjectSpec[]{createDBSessionPortObjectSpec()});
    }

    @Test
    public void failExecuteNode_withOutMultiline() throws Throwable {
        // given
        configureSettings(false, "create table b(id int)! insert into b values(1)", "!");

        // when
        SQLException exception =
            assertThrows(SQLException.class, () -> executeNode(new PortObject[]{createDBSessionPortObject()}));

        // then
        MatcherAssert.assertThat("Should have the correct exception message", exception.getMessage(), containsString("Syntax error in SQL statement"));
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

    @Test
    public void canNotExecuteNode_withEmptyStatement() throws Throwable {
        // empty statement should fail
        try {
            configureSettings(false, "", ";");
            throw new Exception("Empty statment should fail");
        } catch (InvalidSettingsException e) {
            //expected exception
            if (!UNCONFIGURED_EXCEPTION.equals(e.getMessage())) {
                throw e;
            }
        }
        // only spaces statement should fail
        try {
            configureSettings(false, "     ", ";");
            throw new Exception("Only spaces in statment should fail");
        } catch (InvalidSettingsException e) {
            //expected exception
            if (!UNCONFIGURED_EXCEPTION.equals(e.getMessage())) {
                throw e;
            }
        }
    }

    private static void setSettings(final NodeSettings settings, final boolean multiLine, final String statement,
        final String separator) {
        settings.addBoolean(DBExecutorNodeModel.CFG_MULTIPLE_STATEMENT, multiLine);
        settings.addString(DBExecutorNodeModel.CFG_STATEMENT, statement);
        settings.addString(DBExecutorNodeModel.CFG_STATEMENT_SEPARATOR, separator);
    }

}
