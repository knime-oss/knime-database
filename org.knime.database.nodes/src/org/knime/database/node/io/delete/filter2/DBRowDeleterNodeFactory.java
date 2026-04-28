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
 */
package org.knime.database.node.io.delete.filter2;

import java.io.IOException;
import java.util.ArrayList;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.data.filter.row.dialog.model.Node;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataTableSpecCreator;
import org.knime.core.data.DataType;
import org.knime.core.data.RowKey;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.v2.RowRead;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.KNIMEException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.message.Message;
import org.knime.database.agent.deletefilter.DBDeleteFilter;
import org.knime.database.agent.deletefilter.DBDeleteFilterResult;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.manipulation.filter.row2.DBRowFilterUtil;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.webui.dbtableselection.DBTableSelectionWidgetUtil;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.DefaultModel.ConfigureInput;
import org.knime.node.DefaultModel.ConfigureOutput;
import org.knime.node.DefaultModel.ExecuteInput;
import org.knime.node.DefaultModel.ExecuteOutput;
import org.knime.node.DefaultNode;
import org.knime.node.DefaultNodeFactory;

/**
 * Node factory for the <em>DB Row Deleter</em> node.
 *
 * The node deletes rows from a database table that match configurable AND/OR filter criteria and outputs a one-row
 * status table plus a pass-through DB connection.
 *
 * @since 5.12
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
public final class DBRowDeleterNodeFactory extends DefaultNodeFactory {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBRowDeleterNodeFactory.class);

    private static final DefaultNode NODE = DefaultNode.create() //
        .name("DB Row Deleter") //
        .icon("./db_delete_filter.png") //
        .shortDescription("Deletes rows from a database table matching configurable filter criteria.") //
        .fullDescription("""
                <a href="https://en.wikipedia.org/wiki/Delete_(SQL)">Deletes</a> rows from a selected database \
                table that match the specified filter criteria.
                <br/>The filter criteria define an SQL WHERE clause using flat AND/OR logic. If no filter criteria
                are configured, all rows in the table will be deleted.
                <br/>The node outputs a one-row status table with the number of deleted rows and any warning,
                and a pass-through DB Connection port for downstream nodes.
                """) //
        .sinceVersion(5, 12, 0) //
        .ports(p -> p //
            .addInputPort("DB Connection", "A live database connection.", DBSessionPortObject.TYPE) //
            .addOutputPort("Delete Status", "One-row table with optional status and error columns.",
                BufferedDataTable.TYPE) //
            .addOutputPort("DB Connection (Pass-through)", "Pass-through of the input DB connection.",
                DBSessionPortObject.TYPE)) //
        .model(m -> m //
            .parametersClass(DBRowDeleterNodeParameters.class) //
            .configure(DBRowDeleterNodeFactory::configure) //
            .execute(DBRowDeleterNodeFactory::execute)) //
        .nodeType(NodeType.Sink) //
        .keywords("database", "db", "delete", "WHERE", "filter", "rows");

    /**
     * Default constructor.
     */
    public DBRowDeleterNodeFactory() {
        super(NODE);
    }

    static void configure(final ConfigureInput input, final ConfigureOutput output) throws InvalidSettingsException {
        final var inSpec = input.getInPortSpec(0);
        if (inSpec == null) {
            return;
        }

        // settings themselves are already validated by DefaultModelToNodeModelAdapter#defaultValidateSettings
        final DBRowDeleterNodeParameters settings = input.getParameters();

        output.setOutSpec(0, createStatusTableSpec(settings));
        output.setOutSpec(1, inSpec);

        if (settings.m_predicates == null || settings.m_predicates.length == 0) {
            output
                .setWarningMessage("No filter criteria specified. All rows in table \"%s\" will be deleted on execute."
                    .formatted(settings.m_tableSelection.getTableName()));
            return;
        }

        // Validate settings against DB metadata:

        // this follows the same pattern as the deprecated DBDeleteFilterNodeModel which uses ConfigureExecutionMonitor
        // so that the query is skipped if "Retrieve metadata in configure" is disabled or times out on the connector
        final var dbPortOpt = DBTableSelectionWidgetUtil.findDBInSpec(input.getInPortSpecs());
        if (dbPortOpt.isEmpty() || !dbPortOpt.get().isSessionExists()) {
            return;
        }
        final var dbPort = dbPortOpt.get();
        final var session = dbPort.getDBSession();
        validateCriteriaAgainstDB(dbPort, session, settings, output);
    }

    private static void validateCriteriaAgainstDB(final DBPortObject dbPort, final DBSession session,
            final DBRowDeleterNodeParameters settings, final ConfigureOutput output) throws InvalidSettingsException {
        final var tableSelection = settings.m_tableSelection;
        final var mappingService = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        final var externalToKnimeMappingService =
            dbPort.getExternalToKnimeTypeMapping().resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        // DefaultDBTable handles "" schema correctly
        final var table = new DefaultDBTable(tableSelection.getTableName(), tableSelection.getSchemaName());
        final var query = session.getDialect().dataManipulation().createSelectStatement(table);
        final var exec = new ConfigureExecutionMonitor(session);
        final var dataSpec = DBDataPortObjectSpec.create(exec, dbPort,
            () -> session.getAgent(DBMetadataReader.class).getDBDataObject(exec, query, externalToKnimeMappingService));

        if (dataSpec == null) {
            LOGGER.debug("Metadata retrieval in configure timed out or was disabled. Skipping criteria validation.");
            return;
        }

        final var tableSpec = dataSpec.getData().getKNIMETableSpec();
        for (final var criterion : settings.m_predicates) {
            final var columnSpec = tableSpec.getColumnSpec(criterion.column());
            if (columnSpec == null) {
                throw new InvalidSettingsException(
                    ("Column \"%s\" does not exist in table \"%s\". Re-open the dialog to reconfigure "
                        + "this criterion.").formatted(criterion.column(), tableSelection.getTableName()));
            }
            if (criterion.columnType() != null && !columnSpec.getType().equals(criterion.columnType())) {
                output.setWarningMessage(
                    "Column \"%s\" has a different type than configured. Re-open the dialog to reconfigure."
                        .formatted(criterion.column()));
            }
        }
    }

    static void execute(final ExecuteInput input, final ExecuteOutput output)
            throws KNIMEException, CanceledExecutionException {
        final DBSessionPortObject inPort = input.getInPortObject(0);
        if (inPort == null) {
            return;
        }
        if (!inPort.isSessionExists()) {
            throw KNIMEException
                .of(Message.fromSummary("DB session is not available. Execute connector node upstream."));
        }

        final DBRowDeleterNodeParameters settings = input.getParameters();
        final var tableSelection = settings.m_tableSelection;
        try {
            final Node conditionRoot;
            if (settings.m_predicates == null || settings.m_predicates.length == 0) {
                output.setWarningMessage("No filter criteria specified. Deleting all rows in table \"%s\"."
                    .formatted(tableSelection.getTableName()));
                conditionRoot = null;
            } else {
                conditionRoot =
                    DBRowFilterUtil.convertToLegacyNode(settings.m_predicates, settings.m_matchCriteria.isAnd());
            }
            final var session = inPort.getDBSession();
            // DefaultDBTable handles "" schema correctly
            final var table = new DefaultDBTable(tableSelection.getTableName(), tableSelection.getSchemaName());
            final var deleteResult = session.getAgent(DBDeleteFilter.class).executeDelete(
                input.getExecutionContext(), table, conditionRoot, DBOperatorRegistry.getInstance(session.getDBType()));
            output.setOutData(0, buildStatusTable(input, deleteResult, settings));
            output.setOutData(1, inPort);
        } catch (final InvalidSettingsException | IOException e) {
            throw KNIMEException.of(Message.fromSummaryWithResolution(
                e.getMessage() != null ? e.getMessage() : "Invalid settings", "Reconfigure the filter criteria."), e);
        }
    }

    private static DataTableSpec createStatusTableSpec(final DBRowDeleterNodeParameters settings) {
        final var c = new DataTableSpecCreator();
        if (settings.m_appendStatus) {
            c.addColumns(new DataColumnSpecCreator(settings.m_statusColumn, IntCell.TYPE).createSpec());
        }
        if (settings.m_appendError) {
            c.addColumns(new DataColumnSpecCreator(settings.m_errorColumn, StringCell.TYPE).createSpec());
        }
        return c.createSpec();
    }

    private static BufferedDataTable buildStatusTable(final ExecuteInput input, final DBDeleteFilterResult result,
            final DBRowDeleterNodeParameters settings) throws IOException {
        final var spec = createStatusTableSpec(settings);
        try (var container = input.getExecutionContext().createRowContainer(spec);
                var cursor = container.createCursor()) {
            final var row = container.createRowBuffer();
            final var cells = new ArrayList<DataCell>();
            if (settings.m_appendStatus) {
                cells.add(new IntCell(result.getNoOfRowsAffected()));
            }
            if (settings.m_appendError) {
                final var warn = result.getWarning();
                cells.add(StringUtils.isNotBlank(warn) ? new StringCell(warn) : DataType.getMissingCell());
            }
            row.setFrom(RowRead.from(new DefaultRow(RowKey.createRowKey(0L), cells)));
            cursor.commit(row);
            return container.finish();
        }
    }

    @Override
    public boolean hasKaiNodeInterface() {
        return false;
    }
}
