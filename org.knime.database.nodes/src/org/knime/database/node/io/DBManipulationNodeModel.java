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
 *
 * History
 *   2018. febr. 22. (Mor Kalla): created
 */
package org.knime.database.node.io;

import static org.knime.database.node.util.PortSpecHelper.isClassNotEqual;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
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
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.core.node.util.filter.NameFilterConfiguration.FilterResult;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.WriterParameters;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.dml.DMLStatus;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;
import org.knime.database.datatype.converter.registry.impl.DefaultDBTypeConverterRegistry;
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
 * Node model class for database manipulation nodes.
 *
 * @author Mor Kalla
 * @param <P> {@link WriterParameters} for {@link DBWriter} execution methods
 */
public abstract class DBManipulationNodeModel<P extends WriterParameters> extends DBNodeModel {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBManipulationNodeModel.class);

    private final DBManipulationConfig m_config;

    private final String m_statusColumnPrefix;

    /**
     * Creates parameters for {@link DBWriter}.
     *
     * @param batchSize setting from UI
     * @param failOnError setting from UI
     * @param rowInput {@link DataTableRowInput}
     * @param setColumns UI selected set columns
     * @param whereColumns UI selected where columns
     * @param converters selected {@link KNIME2DBTypeConverterFactory}s from UI
     * @param statusListener
     * @return the created {@link WriterParameters} to work with {@link DBWriter}
     */
    protected abstract P createParameters(int batchSize, boolean failOnError, DataTableRowInput rowInput,
        String[] setColumns, String[] whereColumns, KNIME2DBTypeConverterFactory[] converters,
        DMLStatusListener statusListener);

    /**
     * Executes {@link DBWriter} with the specific method.
     *
     * @param writer {@link DBWriter} from the database session
     * @param params {@link WriterParameters} for writer execution
     * @param table {@link DefaultDBTable} a valid table name from database
     * @param exec {@link ExecutionContext} from the node
     * @return {@link DMLResult} result after execution
     * @throws Exception
     *
     */
    protected abstract DMLResult executeWriter(DBWriter writer, P params, DefaultDBTable table, ExecutionContext exec)
        throws Exception;

    /**
     * @param config the given {@link DBManipulationConfig} to help save load and validate data.
     * @param statusColumnPrefix prefix value for the additional columns (status + warning)
     *
     */
    public DBManipulationNodeModel(final DBManipulationConfig config, final String statusColumnPrefix) {
        super(new PortType[]{BufferedDataTable.TYPE, DBSessionPortObject.TYPE},
            new PortType[]{BufferedDataTable.TYPE, DBDataPortObject.TYPE});
        m_config = config;
        m_statusColumnPrefix = statusColumnPrefix;
    }

    private String getStatusColumnName() {
        return m_statusColumnPrefix + "Status";
    }

    private String getWarningColumnName() {
        return m_statusColumnPrefix + "Warning";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        DataTableSpec tableSpec = (DataTableSpec)inSpecs[0];

        validateInputs(inSpecs);
        validateColumnsSettings(tableSpec);

        if (m_config.getShowStatus().getBooleanValue()) {
            final ColumnRearranger columnRearranger = OutputTableHelper.addStatusAndWarningColumns(tableSpec,
                getStatusColumnName(), Collections.emptyList(), getWarningColumnName(), Collections.emptyList());
            tableSpec = columnRearranger.createSpec();
        }

        final DBSessionPortObjectSpec sessionPort = (DBSessionPortObjectSpec)inSpecs[1];
        final DBSession session = sessionPort.getDBSession();

        try {
            final DBAgent agent = session.getAgent();
            final DataManipulationLanguage dialect = agent.getDialect().dataManipulation();
            final SQLQuery query = dialect.createSelectStatement(m_config.getTableSelector().getSchema(),
                m_config.getTableSelector().getTable(), agent.getDialectParameters());
            final DBDataObject data = agent.getDBMetaDataReader().getDBDataObject(new ExecutionMonitor(), query);
            return new PortObjectSpec[]{tableSpec, new DBDataPortObjectSpec(session.getID(), data)};
        } catch (CanceledExecutionException | SQLException e) {
            throw new InvalidSettingsException(e);
        }

    }

    /**
     * Validate input parameters.
     *
     * @param inSpecs
     * @throws InvalidSettingsException
     */
    protected void validateInputs(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        if (isClassNotEqual(inSpecs[0], DataTableSpec.class)
            || isClassNotEqual(inSpecs[1], DBSessionPortObjectSpec.class)) {
            throw new IllegalArgumentException("Wrong input port specifications");
        }

        final DBSessionPortObjectSpec sessionSpec = (DBSessionPortObjectSpec)inSpecs[1];
        if (!sessionSpec.isSessionExists()) {
            throw new InvalidSettingsException("No valid database session provided via second input port");
        }

        //TODO add supports manipulation checking here

        if (StringUtils.isBlank(m_config.getTableSelector().getTable())) {
            throw new InvalidSettingsException("Configure node and enter a valid table name.");
        }
    }

    private void validateColumnsSettings(final DataTableSpec tableSpec) throws InvalidSettingsException {

        final FilterResult setFilters =
            m_config.isSetColumnsAllowed() ? m_config.getSetColumns().applyTo(tableSpec) : null;

        final FilterResult whereFilters =
            m_config.isWhereColumnsAllowed() ? m_config.getWhereColumns().applyTo(tableSpec) : null;

        if (hasInvalidIncludedColumn(setFilters, whereFilters)) {
            throw new InvalidSettingsException("Included column list contains invalid column(s)!");
        }

        final List<String> includedSetColumns =
            setFilters != null ? Arrays.asList(setFilters.getIncludes()) : Collections.emptyList();
        if (setFilters != null && includedSetColumns.isEmpty()) {
            throw new InvalidSettingsException("No SET column selected!");
        }

        final List<String> includedWhereColumns =
            whereFilters != null ? Arrays.asList(whereFilters.getIncludes()) : Collections.emptyList();
        if (whereFilters != null && includedWhereColumns.isEmpty()) {
            throw new InvalidSettingsException("No WHERE column selected!");
        }

        if (hasDuplicateColumns(setFilters, includedSetColumns, whereFilters, includedWhereColumns)) {
            throw new InvalidSettingsException("SET and WHERE column list contains duplicate columns!");
        }
    }

    private boolean hasInvalidIncludedColumn(final FilterResult setFilters, final FilterResult whereFilters) {
        return (setFilters != null && setFilters.getRemovedFromIncludes().length != 0)
            || (whereFilters != null && whereFilters.getRemovedFromIncludes().length != 0);
    }

    private boolean hasDuplicateColumns(final FilterResult setFilters, final List<String> includedSetColumns,
        final FilterResult whereFilters, final List<String> includedWhereColumns) {
        return whereFilters != null && setFilters != null
            && !Collections.disjoint(includedSetColumns, includedWhereColumns);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {
        final BufferedDataTable inTable = (BufferedDataTable)inData[0];
        final DBSessionPortObject sessionPort = (DBSessionPortObject)inData[1];
        final DBSession session = sessionPort.getDBSession();
        final DataTableRowInput rowInput = new DataTableRowInput(inTable);
        final DefaultDBTable table =
            new DefaultDBTable(m_config.getTableSelector().getTable(), m_config.getTableSelector().getSchema());
        final DataTableSpec inSpec = inTable.getSpec();
        final int batchSize = m_config.getBatchSize().getIntValue();
        final boolean failOnError = m_config.getFailOnError().getBooleanValue();

        final StatusListener statusListener = new StatusListener();

        final String[] includedwhereColumns =
            m_config.isWhereColumnsAllowed() ? m_config.getWhereColumns().applyTo(inSpec).getIncludes() : new String[0];
        final String[] includedSetColumns =
            m_config.isSetColumnsAllowed() ? m_config.getSetColumns().applyTo(inSpec).getIncludes() : new String[0];
        final String[] columns = ArrayUtils.addAll(includedSetColumns, includedwhereColumns);

        final KNIME2DBTypeConverterFactory[] converters = ConverterUIHelper.getConvertersForColumns(
            m_config.getTypeConverter(), DefaultDBTypeConverterRegistry.getInstance(), columns);

        final P params = createParameters(batchSize, failOnError, rowInput, includedSetColumns, includedwhereColumns,
            converters, statusListener);

        final DMLResult result = executeWriter(session.getAgent().getDBWriter(), params, table, exec);

        addExistingWarningsToNode(result);

        final BufferedDataTable outTable =
            getOutputTable(exec, inTable, statusListener.getStatuses(), statusListener.getWarnings());
        final DBDataObject data = getDBDataObject(exec, session, table);
        return new PortObject[]{outTable, new DBDataPortObject(session.getID(), data)};
    }

    private DBDataObject getDBDataObject(final ExecutionContext exec, final DBSession session,
        final DefaultDBTable table) throws CanceledExecutionException, SQLException {
        final DBAgent agent = session.getAgent();
        final DataManipulationLanguage dialect = agent.getDialect().dataManipulation();
        final SQLQuery query =
            dialect.createSelectStatement(table.getSchemaName(), table.getName(), agent.getDialectParameters());
        final DBDataObject data = agent.getDBMetaDataReader().getDBDataObject(exec, query);
        return data;
    }

    private BufferedDataTable getOutputTable(final ExecutionContext exec, final BufferedDataTable inTable,
        final List<Integer> statuses, final List<String> warnings) throws CanceledExecutionException {

        final boolean showStatuses = m_config.getShowStatus().getBooleanValue();

        if (!showStatuses) {
            return inTable;
        }

        final int rowCount = (int)inTable.size();
        if (rowCount != statuses.size() || rowCount != warnings.size()) {
            LOGGER.warn(
                "Append status columns were skipped, because input size and status column's size is not the same!");
            return inTable;

        } else {
            final ColumnRearranger columnRearranger = OutputTableHelper.addStatusAndWarningColumns(
                inTable.getDataTableSpec(), getStatusColumnName(), statuses, getWarningColumnName(), warnings);

            final BufferedDataTable outTable =
                exec.createColumnRearrangeTable(inTable, columnRearranger, exec.createSubProgress(1.0));
            return outTable;
        }

    }

    private void addExistingWarningsToNode(final DMLResult result) {
        if (result.hasWarnings()) {
            final String warningMessage = String.join("\n", result.getWarnings());
            super.setWarningMessage(warningMessage);
        }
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
        m_config.loadValidatedSettingsFrom(settings);
    }

    /**
     * This class describes the behavior of {@link DMLStatusListener} for execution. It also contains the results after
     * execution.
     *
     * @author Mor Kalla
     */
    private static class StatusListener implements DMLStatusListener {

        private final List<Integer> m_statuses = new ArrayList<>();

        private final List<String> m_warnings = new ArrayList<>();

        /**
         * @return the list of values to status column
         */
        public List<Integer> getStatuses() {
            return m_statuses;
        }

        /**
         * @return the list of values to warning column
         */
        public List<String> getWarnings() {
            return m_warnings;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public void accept(final DMLStatus[] executionStatuses) {
            for (DMLStatus status : executionStatuses) {
                m_statuses.add((int)status.getNoOfRowsAffected());

                if (status.hasWarning()) {
                    m_warnings.add(status.getWarning().getMessage());
                } else {
                    m_warnings.add(null);
                }
            }
        }
    }

}
