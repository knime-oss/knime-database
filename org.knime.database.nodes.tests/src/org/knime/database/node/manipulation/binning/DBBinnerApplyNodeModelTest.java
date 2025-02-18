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
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.junit.jupiter.api.Test;
import org.knime.base.node.preproc.pmml.binner.BinnerColumnFactory.Bin;
import org.knime.base.node.preproc.pmml.binner.NumericBin;
import org.knime.base.node.preproc.pmml.binner.PMMLBinningTranslator;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.pmml.PMMLPortObject;
import org.knime.core.node.port.pmml.PMMLPortObjectSpec;
import org.knime.core.node.port.pmml.PMMLPortObjectSpecCreator;
import org.knime.core.node.port.pmml.preproc.DerivedFieldMapper;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.node.manipulation.binning.apply.DBBinnerApplyNodeFactory;
import org.knime.database.node.manipulation.binning.apply.DBBinnerApplyNodeModel;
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
public class DBBinnerApplyNodeModelTest extends DBNodeModelTest<DBBinnerApplyNodeModel> {

    @Override
    protected NodeFactory<DBBinnerApplyNodeModel> createNodeFactory() {
        return new DBBinnerApplyNodeFactory();
    }

    public void connectToInputPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (USER_ID INTEGER, USER_NAME varchar(20))");

        // when
        connectToInPorts(new PortObjectSpec[]{createPMMLPostObject().getSpec(), getDataPortObjectSpec()});
    }

    public PMMLPortObject createPMMLPostObject() throws InvalidSettingsException {
        final DBDataPortObjectSpec dataPortObjectSpec = getDataPortObjectSpec();
        final DataTableSpec inSpec = dataPortObjectSpec.getData().getKNIMETableSpec();
        final Map<String, String> appendMap = getColumnToAppend("USER_ID");

        final DataTableSpec outSpec = createNewDataTableSpec(inSpec, appendMap);
        return createPMMLPortObject(inSpec, outSpec, appendMap, getColumnToBins());
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        connectToInputPort();

        DBHelper.execute("INSERT INTO USER_TABLE VALUES (4, 'John')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (6, 'Anna')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (7, 'John')");

        final NodeSettings settings = new NodeSettings("node_settings");

        // when
        final PortObjectSpec[] portObjectSpec = closeConfigureDialog(settings,
            new PortObjectSpec[]{createPMMLPostObject().getSpec(), getDataPortObjectSpec()});

        assertThat(portObjectSpec, arrayWithSize(1));
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        // when
        final PortObject[] portObjects = executeNode(
            new PortObject[]{createPMMLPostObject(), createDBDataPortObject(getDBDataObject())});

        // then
        final SQLQuery binnerQuery = ((DBDataPortObject)portObjects[0]).getData().getQuery();

        assertThat(portObjects, arrayWithSize(1));

        final Object[][] dbResult = DBHelper.executeQuery(binnerQuery.getQuery());
        assertThat(dbResult, arrayWithSize(3));
        assertThat(dbResult[0][1], equalTo(4));
        assertThat(dbResult[0][0], equalTo("John"));
        assertThat(dbResult[0][2], equalTo("Bin1"));
        assertThat(dbResult[1][2], equalTo("Bin2"));
        assertThat(dbResult[2][2], equalTo("Bin2"));
    }

    private static PMMLPortObject createPMMLPortObject(final DataTableSpec inDataTableSpec,
        final DataTableSpec outDataTableSpec, final Map<String, String> appendColumns,
        final Map<String, Bin[]> columnsToBIn) {

        final PMMLPortObjectSpec initPMMLSpec = new PMMLPortObjectSpecCreator(outDataTableSpec).createSpec();
        final PMMLPortObject initPMMLPortObject = new PMMLPortObject(initPMMLSpec, null, outDataTableSpec);
        final PMMLBinningTranslator pmmlBinningTranslator =
            new PMMLBinningTranslator(columnsToBIn, appendColumns, new DerivedFieldMapper(initPMMLPortObject));
        final PMMLPortObject outPMMLPortObject = new PMMLPortObject(initPMMLSpec, initPMMLPortObject, inDataTableSpec);
        outPMMLPortObject.addGlobalTransformations(pmmlBinningTranslator.exportToTransDict());
        return outPMMLPortObject;
    }

    private static DataTableSpec createNewDataTableSpec(final DataTableSpec dataTableSpec,
        final Map<String, String> columnToAppend) {
        final List<DataColumnSpec> origDataColumnSpecs = new LinkedList<>();
        for (int i = 0; i < dataTableSpec.getNumColumns(); i++) {
            origDataColumnSpecs.add(dataTableSpec.getColumnSpec(i));
        }
        final List<DataColumnSpec> addDataColumnSpecs = new LinkedList<>();
        for (final Entry<String, String> entry : columnToAppend.entrySet()) {
            final String replacedColumnName = entry.getValue();
            if (replacedColumnName != null) {
                addDataColumnSpecs.add(new DataColumnSpecCreator(replacedColumnName, StringCell.TYPE).createSpec());
            }
        }
        origDataColumnSpecs.addAll(addDataColumnSpecs);
        return new DataTableSpec(origDataColumnSpecs.toArray(new DataColumnSpec[0]));
    }

    private static Map<String, Bin[]> getColumnToBins() {
        final Map<String, Bin[]> columns = new HashMap<>();

        final Bin[] bins = new Bin[]{new NumericBin("Bin1", false, Double.NEGATIVE_INFINITY, true, 5),
            new NumericBin("Bin2", false, 5, true, 8),
            new NumericBin("Bin3", false, 8, true, Double.POSITIVE_INFINITY)};

        columns.put("USER_ID", bins);

        return columns;
    }

    private static Map<String, String> getColumnToAppend(final String... columns) {
        final Map<String, String> appendColumns = new HashMap<>();
        for (final String column : columns) {
            appendColumns.put(column, column + "_binned");
        }
        return appendColumns;
    }

    private static DBDataPortObjectSpec getDataPortObjectSpec() throws InvalidSettingsException {
        return createDBDataPortObjectSpec(getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USER_ID", IntCell.TYPE, JDBCType.INTEGER).with("USER_NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();
    }

}
