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
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.junit.Ignore;
import org.junit.Test;
import org.knime.base.node.preproc.pmml.binner.BinnerColumnFactory.Bin;
import org.knime.base.node.preproc.pmml.binner.NumericBin;
import org.knime.base.node.preproc.pmml.binner.PMMLBinningTranslator;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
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
import org.knime.database.node.manipulation.binning.apply.DBApplyBinnerNodeFactory;
import org.knime.database.node.manipulation.binning.apply.DBApplyBinnerNodeModel;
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
public class DBApplyBinnerNodeModelTest extends DBNodeModelTest<DBApplyBinnerNodeModel> {

    @Override
    protected NodeFactory<DBApplyBinnerNodeModel> createNodeFactory() {
        return new DBApplyBinnerNodeFactory();
    }

    public void connectToInputPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (USER_ID INTEGER, USER_NAME varchar(20))");

        // when
        connectToInPorts(new PortObjectSpec[]{createPMMLPostObject().getSpec(), getDataPortObjectSpec()});
    }

    public PMMLPortObject createPMMLPostObject() {
        final DBDataPortObjectSpec dataPortObjectSpec = getDataPortObjectSpec();
        final DataTableSpec inSpec = dataPortObjectSpec.getData().getKNIMETableSpec();
        final Map<String, String> appendMap = getColumnToAppend("USER_ID");

        final DataTableSpec outSpec = createNewDataTableSpec(inSpec, appendMap);
        return createPMMLPortObject(inSpec, outSpec, appendMap, getColumnToBins());
    }

    //TODO check the configure method
    @Test
    @Ignore
    public void canConfigureNode() throws Throwable {
        // given
        connectToInputPort();

        DBHelper.execute("INSERT INTO USER_TABLE VALUES (4, 'John')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (6, 'Anna')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (7, 'John')");

        final NodeSettings settings = new NodeSettings("node_settings");

        // when
        final PortObjectSpec[] portObjectSpec = closeConfiureDialog(settings,
            new PortObjectSpec[]{createPMMLPostObject().getSpec(), getDataPortObjectSpec()});

        assertThat(portObjectSpec, arrayWithSize(1));

        final DataTableSpec tableSpec = ((DBDataPortObjectSpec)portObjectSpec[0]).getData().getKNIMETableSpec();
        assertThat(tableSpec.getNumColumns(), equalTo(2));
    }

    @Test
    @Ignore
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{createPMMLPostObject(), new DBDataPortObject(getSessionID(), getDBDataObject())});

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

    public static DataTableSpec createNewDataTableSpec(final DataTableSpec dataTableSpec,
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
        final DataTableSpec newDataTableSpec =
            new DataTableSpec(origDataColumnSpecs.toArray(new DataColumnSpec[origDataColumnSpecs.size()]));
        return newDataTableSpec;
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

    private static DBDataPortObjectSpec getDataPortObjectSpec() {
        return new DBDataPortObjectSpec(getSessionID(), getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USER_ID", IntCell.TYPE, JDBCType.INTEGER).with("USER_NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();
    }

}
