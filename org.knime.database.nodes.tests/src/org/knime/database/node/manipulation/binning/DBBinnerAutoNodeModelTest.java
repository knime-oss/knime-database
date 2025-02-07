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
            closeConfigureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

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
        final PortObject[] portObjects = executeNode(new PortObject[]{createDBDataPortObject(getDBDataObject())});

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
        return createDBDataPortObjectSpec(getDBDataObject());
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
