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
 * ------------------------------------------------------------------------
 */
package org.knime.database.node.io.update;

import static org.knime.database.node.util.PortSpecHelper.isClassNotEqual;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.container.ColumnRearranger;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.UpdateParameters;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.dml.DMLStatus;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;
import org.knime.database.dialect.DBSQLDialect.DataManipulationLanguage;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.util.ConverterUIHelper;
import org.knime.database.node.util.OutputTableHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * NodeModel of the Database Update node.
 *
 * @author Thomas Gabriel, KNIME.com AG, Zurich
 * @since 2.7
 */
final class DBUpdateNodeModel extends DBNodeModel {

    private static final String COLUMN_NAME_UPDATE_STATUS = "UpdateStatus";

    private static final String COLUMN_NAME_UPDATE_WARNING = "UpdateWarning";

    private final DBUpdateConfig m_config = new DBUpdateConfig();

    /**
     * Constructor.
     */
    DBUpdateNodeModel() {
        super(new PortType[]{BufferedDataTable.TYPE, DBSessionPortObject.TYPE},
            new PortType[]{BufferedDataTable.TYPE, DBDataPortObject.TYPE});
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        DataTableSpec tableSpec = (DataTableSpec)inSpecs[0];

        validateInputs(inSpecs, tableSpec);

        if (m_config.getShowStatus().getBooleanValue()) {
            final ColumnRearranger columnRearranger = OutputTableHelper.addStatusAndWarningColumns(tableSpec,
                COLUMN_NAME_UPDATE_STATUS, new Integer[]{}, COLUMN_NAME_UPDATE_WARNING, new String[]{});
            tableSpec = columnRearranger.createSpec();
        }

        final DBSessionPortObjectSpec sessionPort = (DBSessionPortObjectSpec)inSpecs[1];
        final DBSession session = sessionPort.getDBSession();

        try {
            final String tableName = m_config.getTableSelector().getTable();
            final String schemaName = m_config.getTableSelector().getSchema();
            final DataManipulationLanguage dialect = session.getDialect().dataManipulation();
            final SQLQuery query = dialect.createSelectStatement(schemaName, tableName, session.getDialectParameters());
            final DBDataObject data = session.getDBMetaDataReader().getDBDataObject(new ExecutionMonitor(), query);
            return new PortObjectSpec[]{tableSpec, new DBDataPortObjectSpec(session.getID(), data)};
        } catch (CanceledExecutionException | SQLException e) {
            throw new InvalidSettingsException(e);
        }

    }

    private void validateInputs(final PortObjectSpec[] inSpecs, final DataTableSpec tableSpec)
        throws InvalidSettingsException {
        // checking type of  input ports
        if (isClassNotEqual(inSpecs[0], DataTableSpec.class)
            || isClassNotEqual(inSpecs[1], DBSessionPortObjectSpec.class)) {
            throw new IllegalArgumentException("Wrong input port specifications");
        }

        // DB Session should be present
        final DBSessionPortObjectSpec sessionSpec = (DBSessionPortObjectSpec)inSpecs[1];
        if (!sessionSpec.isSessionExists()) {
            throw new InvalidSettingsException("No valid database session provided via second input port");
        }

        // check output table name
        final String table = m_config.getTableSelector().getTable();
        if (StringUtils.isBlank(table)) {
            throw new InvalidSettingsException("Configure node and enter a valid table name.");
        }

        //TODO add supportsupdate checking here

        final List<String> setIncludes =
            new ArrayList<>(Arrays.asList(m_config.getSetColumns().applyTo(tableSpec).getIncludes()));
        if (setIncludes.isEmpty()) {
            throw new InvalidSettingsException("No SET column selected.");
        }
        final List<String> whereIncludes =
            new ArrayList<>(Arrays.asList(m_config.getWhereColumns().applyTo(tableSpec).getIncludes()));
        if (whereIncludes.isEmpty()) {
            throw new InvalidSettingsException("No WHERE column selected.");
        }

        if (!setIncludes.retainAll(whereIncludes)) {
            throw new InvalidSettingsException("SET and WHERE column list contain duplicate columns.");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {
        final BufferedDataTable inTable = (BufferedDataTable)inData[0];
        final DataTableSpec inSpec = inTable.getSpec();
        final String[] whereIncludes = m_config.getWhereColumns().applyTo(inSpec).getIncludes();
        final String[] setIncludes = m_config.getSetColumns().applyTo(inSpec).getIncludes();

        final DBSessionPortObject sessionPort = (DBSessionPortObject)inData[1];
        final DBSession session = sessionPort.getDBSession();
        final DBWriter writer = session.getDBWriter();

        final DataTableRowInput rowInput = new DataTableRowInput(inTable);
        final int batchSize = m_config.getBatchSize().getIntValue();
        final DefaultDBTable table =
            new DefaultDBTable(m_config.getTableSelector().getTable(), m_config.getTableSelector().getSchema());
        final boolean failOnError = m_config.getFailOnError().getBooleanValue();

        final List<Integer> updateStatuses = new ArrayList<>();
        final List<String> updateWarnings = new ArrayList<>();

        final DMLStatusListener statusListener = t -> {
            for (DMLStatus status : t) {
                updateStatuses.add((int)status.getNoOfRowsAffected());

                if (status.hasWarning()) {
                    updateWarnings.add(status.getWarning().getMessage());
                } else {
                    updateWarnings.add(null);
                }

            }
        };

        final String[] columns = ArrayUtils.addAll(setIncludes, whereIncludes);

        final KNIME2DBTypeConverterFactory[] converters = ConverterUIHelper
            .getConvertersForColumns(m_config.getTypeConverter(), session.getTypeConverterRegistry(), columns);

        final UpdateParameters updateParams = new UpdateParameters(batchSize, failOnError, rowInput, setIncludes,
            whereIncludes, converters, statusListener);

        final DMLResult result = writer.update(exec, table, updateParams);
        if (result.hasWarnings()) {
            final String warningMessage = String.join("", result.getWarnings());
            super.setWarningMessage(warningMessage);
        }

        final Integer[] updateStatusArray = updateStatuses.toArray(new Integer[updateStatuses.size()]);
        final String[] updateWarningArray = updateWarnings.toArray(new String[updateWarnings.size()]);

        final boolean showStatuses = m_config.getShowStatus().getBooleanValue();

        final ColumnRearranger columnRearranger = showStatuses
            ? OutputTableHelper.addStatusAndWarningColumns(inTable.getDataTableSpec(), COLUMN_NAME_UPDATE_STATUS,
                updateStatusArray, COLUMN_NAME_UPDATE_WARNING, updateWarningArray)
            : new ColumnRearranger(inTable.getDataTableSpec());

        final BufferedDataTable outTable =
            exec.createColumnRearrangeTable(inTable, columnRearranger, exec.createSubProgress(1.0));

        final DataManipulationLanguage dialect = session.getDialect().dataManipulation();
        final SQLQuery query =
            dialect.createSelectStatement(table.getSchemaName(), table.getName(), session.getDialectParameters());
        final DBDataObject data = session.getDBMetaDataReader().getDBDataObject(exec, query);

        return new PortObject[]{outTable, new DBDataPortObject(session.getID(), data)};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_config.saveSettingsTo(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadSettingsForModel(settings);
    }

}
