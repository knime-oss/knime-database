/*
 * ------------------------------------------------------------------------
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 * -------------------------------------------------------------------
 *
 */
package org.knime.database.node.manipulation.groupby;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.util.Pair;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.groupby.GroupByParameters;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.database.node.manipulation.ColumnNamePolicy;
import org.knime.database.node.manipulation.groupby.dialog.DBAggregationFunctionProvider;
import org.knime.database.node.manipulation.groupby.dialog.GroupByUIAggregationFunctionParameters;
import org.knime.database.node.manipulation.groupby.dialog.GroupedAggregationFunctions;
import org.knime.database.node.manipulation.groupby.dialog.GroupedAggregationFunctions.GroupedAggregationFunctionsResult;
import org.knime.database.node.manipulation.groupby.dialog.column.DBColumnAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.dialog.pattern.DBPatternAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.dialog.type.DBDataTypeAggregationFunctionRow;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Node model class for database group by node.
 *
 * @author Mor Kalla
 */
final class DBGroupByNodeModel extends DBNodeModel {

    private static final double STAGE_RETRIEVING_METADATA = 0.6;

    private static final double STAGE_CREATING_QUERY = 0.8;

    private static final double STAGE_RETRIEVING_RESULT = 0.9;

    private static String createGroupByColumnName(final String columnName, final DBAggregationFunction function,
        final ColumnNamePolicy columnNamePolicy) {
        final String method = function.getColumnName();
        switch (columnNamePolicy) {
            case KEEP_ORIGINAL_NAME:
                return columnName;
            case AGGREGATION_METHOD_COLUMN_NAME:
                return method + "(" + columnName + ")";
            case COLUMN_NAME_AGGREGATION_METHOD:
                return columnName + "(" + method + ")";
            default:
                return columnName;
        }
    }

    private static void handleProgress(final ExecutionMonitor exec, final double progress, final String message)
        throws CanceledExecutionException {
        exec.setProgress(progress, message);
        exec.checkCanceled();
    }

    private final DBGroupByConfig m_config = new DBGroupByConfig();

    private List<DBColumnAggregationFunctionRow> m_aggregationFunction2Use;

    private final SettingsModelDatabaseDataTypeMapping m_outputTypeMappingModel =
        new SettingsModelDatabaseDataTypeMapping("output_type_mapping", DataTypeMappingDirection.EXTERNAL_TO_KNIME);

    private NodeSettings m_settings = null;

    /**
     * Constructor for DBGroupByNodeModel.
     */
    DBGroupByNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DBDataPortObjectSpec dbSpec = (DBDataPortObjectSpec)inSpecs[0];
        final DataTableSpec tableSpec = dbSpec.getData().getKNIMETableSpec();
        final DBSession session = dbSpec.getDBSession();

        final DBAggregationFunctionProvider functionProvider =
            new DBAggregationFunctionProvider(session.getAggregationFunctions());

        final List<String> includedGroupByCols = m_config.getGroupByCols().getIncludeList();
        final List<DBColumnAggregationFunctionRow> columnFunctions = DBColumnAggregationFunctionRow
            .loadFunctions(m_settings, DBGroupByConfig.CFG_AGGREGATION_FUNCTIONS, functionProvider, tableSpec);
        final List<DBPatternAggregationFunctionRow> patternFunctions = DBPatternAggregationFunctionRow
            .loadFunctions(m_settings, DBGroupByConfig.CFG_PATTERN_AGGREGATION_FUNCTIONS, functionProvider, tableSpec);
        final List<DBDataTypeAggregationFunctionRow> typeFunctions = DBDataTypeAggregationFunctionRow
            .loadFunctions(m_settings, DBGroupByConfig.CFG_TYPE_AGGREGATION_FUNCTIONS, functionProvider, tableSpec);

        final GroupByUIAggregationFunctionParameters groupBySettings =
            new GroupByUIAggregationFunctionParameters(includedGroupByCols, columnFunctions, patternFunctions,
                typeFunctions, m_config.getAddCountStar().getBooleanValue());

        final GroupedAggregationFunctions functions = new GroupedAggregationFunctions();
        final GroupedAggregationFunctionsResult result =
            functions.getGroupedAggregationFunctions(tableSpec, groupBySettings);

        m_aggregationFunction2Use = result.getAggregationFunction2Use();

        final int invalidColAggrCount = result.getInvalidColAggrs().size();
        if (invalidColAggrCount > 0) {
            setWarningMessage(invalidColAggrCount + "aggregation functions ignored due to incompatible columns.");
        }

        DBDataPortObjectSpec resultSpec;
        try {
            resultSpec = createDbOutSpec(dbSpec, new ExecutionMonitor());
        } catch (CanceledExecutionException e) {
            resultSpec = null;
        }
        return new PortObjectSpec[]{resultSpec};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec)
        throws CanceledExecutionException, Exception {
        handleProgress(exec, STAGE_RETRIEVING_METADATA, "Retrieving metadata from database.");
        final DBDataPortObject dbObject = (DBDataPortObject)inData[0];
        final DBDataPortObjectSpec spec = createDbOutSpec(dbObject.getSpec(), exec);
        final DBDataPortObject outObject = new DBDataPortObject(spec.getSessionID(), spec.getData());
        return new PortObject[]{outObject};
    }

    private DBDataPortObjectSpec createDbOutSpec(final DBDataPortObjectSpec inSpec, final ExecutionMonitor exec)
        throws InvalidSettingsException, CanceledExecutionException {

        final DBSession session = inSpec.getDBSession();
        final DBDataObject data = inSpec.getData();

        handleProgress(exec, STAGE_CREATING_QUERY, "Creating query.");
        final SQLQuery newQuery = createQuery(data.getQuery(), session.getDialect().dataManipulation());

        handleProgress(exec, STAGE_RETRIEVING_RESULT, "Retrieving result specification.");
        final DBDataObject newData = getDBDataObject(inSpec, newQuery, exec);
        return new DBDataPortObjectSpec(session.getID(), newData);
    }

    private SQLQuery createQuery(final SQLQuery query, final DBSQLDialect.DataManipulationLanguage dmlDialect) {

        final SettingsModelBoolean addCountStar = m_config.getAddCountStar();
        final DefaultDBTable tableName = new DefaultDBTable("table_" + System.identityHashCode(this));
        final List<String> groupByCols = m_config.getGroupByCols().getIncludeList();

        final ColumnNamePolicy columnNamePolicy =
            ColumnNamePolicy.getPolicy4Label(m_config.getColumnNamePolicy().getStringValue());

        final List<Pair<String, DBAggregationFunction>> aggValues = m_aggregationFunction2Use.stream()
            .map(f -> new Pair<>(f.getColumnSpec().getName(), f.getFunction())).collect(Collectors.toList());

        final String countStarColumnName = m_config.getCountStarColName().getStringValue();
        final GroupByParameters parameters =
            new GroupByParameters(query, tableName, groupByCols, addCountStar.getBooleanValue(), countStarColumnName,
                aggValues, (columnName, function) -> createGroupByColumnName(columnName, function, columnNamePolicy));

        return dmlDialect.createGroupByStatement(parameters);
    }

    private DBDataObject getDBDataObject(final DBDataPortObjectSpec inSpec, final SQLQuery query,
        final ExecutionMonitor exec) throws InvalidSettingsException, CanceledExecutionException {

        final DBSession session = inSpec.getDBSession();
        final DBDataObject dbDataObject;

        try {
            dbDataObject = session.getAgent(DBMetadataReader.class).getDBDataObject(exec, query,
                m_outputTypeMappingModel.getDataTypeMappingConfiguration());
        } catch (SQLException e) {
            throw new InvalidSettingsException("Error in the automatically built SQL statement: " + e.getMessage());
        }

        return dbDataObject;
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        if (m_settings != null) {
            m_settings.copyTo(settings);
        } else {
            m_config.saveSettingsTo(settings);
            m_outputTypeMappingModel.saveSettingsTo(settings);
        }
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
        m_outputTypeMappingModel.validateSettings(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadValidatedSettingsFrom(settings);
        m_outputTypeMappingModel.loadSettingsFrom(settings);
        m_settings = new NodeSettings("copy");
        settings.copyTo(m_settings);
    }

}
