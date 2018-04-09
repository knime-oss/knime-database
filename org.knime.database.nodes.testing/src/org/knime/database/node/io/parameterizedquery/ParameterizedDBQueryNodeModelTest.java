/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.node.io.parameterizedquery;

import static org.junit.Assert.assertThat;

import java.sql.JDBCType;

import org.hamcrest.Matchers;
import org.junit.Test;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObjectSpec;

@SuppressWarnings("javadoc")
public class ParameterizedDBQueryNodeModelTest extends DBNodeModelTest<ParameterizedDBQueryNodeModel> {

    @Override
    protected NodeFactory<ParameterizedDBQueryNodeModel> createNodeFactory() {
        return new ParameterizedDBQueryNodeFactory();
    }

    //TODO: AP-9085: Implement proper node model tests for the ParameterizedDBQueryNodeModel

    @Test
    public void canConnectToInPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE user_table (userid INTEGER, username varchar(20))");

        // when
        final PortObjectSpec[] portObjectSpec = connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), getDataPortObjectSpec()});

        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(2));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DataTableSpec.class));
        assertThat(portObjectSpec[1], Matchers.instanceOf(DataTableSpec.class));
    }

    // DataTable

    private DataTableSpec getDataTableSpec() {
        return DataHelper.dataTableSpecBulder().with("USERID", IntCell.TYPE).with("USERNAME", StringCell.TYPE).build();
    }

    // DataPortObject

    private DBDataPortObjectSpec getDataPortObjectSpec() {
        return new DBDataPortObjectSpec(SESSION_ID, getDBDataObject());
    }

    private DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE").with("USERID", IntCell.TYPE, JDBCType.INTEGER)
            .with("USERNAME", StringCell.TYPE, JDBCType.VARCHAR).build();
    }

}
