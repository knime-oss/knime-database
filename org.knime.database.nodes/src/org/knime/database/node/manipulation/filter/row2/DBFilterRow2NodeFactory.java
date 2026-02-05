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

package org.knime.database.node.manipulation.filter.row2;

import java.sql.SQLException;
import java.util.Optional;

import org.knime.base.data.filter.row.dialog.component.DefaultGroupTypes;
import org.knime.base.data.filter.row.dialog.model.ColumnSpec;
import org.knime.base.data.filter.row.dialog.model.Condition;
import org.knime.base.data.filter.row.dialog.model.Group;
import org.knime.base.data.filter.row.dialog.model.Node;
import org.knime.base.data.filter.row.dialog.model.Operation;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.KNIMEException;
import org.knime.core.node.message.Message;
import org.knime.core.node.util.CheckUtils;
import org.knime.database.DBDataObject;
import org.knime.database.DBType;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.rowfilter.DBRowFilter;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionSummary;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.DefaultModel.ConfigureInput;
import org.knime.node.DefaultModel.ConfigureOutput;
import org.knime.node.DefaultModel.ExecuteInput;
import org.knime.node.DefaultModel.ExecuteOutput;
import org.knime.node.DefaultNode;
import org.knime.node.DefaultNodeFactory;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * Node factory for the DB Row Filter node.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 * @since 5.12
 */
public final class DBFilterRow2NodeFactory extends DefaultNodeFactory {

    private static final DefaultNode NODE = DefaultNode.create() //
        .name("DB Row Filter") //
        .icon("./db_row_filter.png") //
        .shortDescription("The DB Row Filter allows rows to be excluded from the input DB Data table.") //
        .fullDescription("""
                This node allows rows to be filtered from the input DB Data table so that the resulting DB Data table
                will only contain the rows that match the specified filter criteria.
                <br/>Within the dialog, an SQL WHERE clause is interactively created by adding and connecting
                filter criteria.
                """) //
        .sinceVersion(5, 12, 0) //
        .ports(p -> p //
            .addInputPort("DB Data", "DB Data to apply filtering.", DBDataPortObject.TYPE)
            .addOutputPort("Filtered DB Data", "DB Data with matching rows.", DBDataPortObject.TYPE)) //
        .model(m -> m //
            .parametersClass(DBFilterRow2NodeParameters.class) //
            .configure(DBFilterRow2NodeFactory::configure) //
            .execute(DBFilterRow2NodeFactory::execute)) //
        .nodeType(NodeType.Manipulator) //
        .keywords("database", "db", "WHERE");

    /**
     * Default constructor for the node factory.
     */
    public DBFilterRow2NodeFactory() {
        super(NODE);
    }

    static void configure(final ConfigureInput input, final ConfigureOutput output) throws InvalidSettingsException {
        final DBDataPortObjectSpec inSpec = input.getInPortSpec(0);
        if (inSpec == null) {
            return;
        }

        // KNIMETableSpec cannot be null, if inSpec not null
        final var dbType = extractDBType(inSpec).orElseThrow(() -> new InvalidSettingsException(
            // can happen when using stale DB Data port objects created prior to KNIME 4.4 (!) -- unlikely
            // since the problem also resolves if the DB Connector is executed and the session is available
            "Unable to determine the connected database type. Ensure that a valid DB Data port is connected, e.g. "
            + "by executing the connected predecessor nodes."));
        validateSettings(input.getParameters(), inSpec.getData().getKNIMETableSpec(), dbType);

        // since this is a filter, the output spec is the same as the input spec
        output.setOutSpec(0, inSpec);
    }

    static void execute(final ExecuteInput input, final ExecuteOutput output)
        throws KNIMEException, CanceledExecutionException {
        final DBDataPortObject inObject = input.getInPortObject(0);
        if (inObject == null) {
            return;
        }

        final DBFilterRow2NodeParameters settings = input.getParameters();
        // this follows deprecated DB Row Filter logic:
        // if no predicates are specified, the original query is returned with a warning on the node
        if (settings.m_predicates == null || settings.m_predicates.length == 0) {
            output.setWarningMessage("Filters were not specified. Returning original query.");
            output.setOutData(0, inObject);
            return;
        }

        CheckUtils.check(inObject.isSessionExists(), KNIMEException::new,
            "DB session is not available. Execute connector node upstream.");

        try {
            final var filteredData = createFilteredDataObject(//
                input.getExecutionContext(), //
                inObject.getExternalToKnimeTypeMapping(), //
                inObject.getDBSession(), //
                inObject.getData(), //
                settings //
            );
            output.setOutData(0, new DBDataPortObject(inObject, filteredData));
        } catch (InvalidSettingsException e) {
            throw KNIMEException.of(Message.fromSummaryWithResolution(
                e.getMessage() != null ? e.getMessage() : "Invalid settings", "Reconfigure the filter criteria."), e);
        } catch (SQLException e) {
            throw KNIMEException.of(Message.fromSummaryWithResolution(
                e.getMessage() != null ? e.getMessage() : "Failed to apply filter due to a database error.",
                "Check the database connection and verify the filter criteria are supported by the connected "
                    + "database."),
                e);
        }
    }

    private static void validateSettings(final DBFilterRow2NodeParameters settings, final DataTableSpec spec,
        final DBType dbType) throws InvalidSettingsException {
        if (settings.m_predicates == null || settings.m_predicates.length == 0) {
            return; // empty filter is valid in this method (case handled already)
        }

        final var operatorRegistry = dbType != null ? DBOperatorRegistry.getInstance(dbType) : null;
        for (final var criterion : settings.m_predicates) {
            criterion.validate();
            final var actualColumnSpec = spec.getColumnSpec(criterion.m_column);
            if (actualColumnSpec == null) {
                throw new InvalidSettingsException(
                    "Column \"%s\" could not be found in input table".formatted(criterion.m_column));
            }
            if (!actualColumnSpec.getType().equals(criterion.m_columnType)) {
                throw new InvalidSettingsException(
                    ("Column \"%s\" has an unsupported data type \"%s\" - the connected database provides it as "
                        + "\"%s\". Re-open the dialog to reconfigure this criterion.").formatted(criterion.m_column,
                            criterion.m_columnType.getName(), actualColumnSpec.getType().getName()));
            }
            final var dbOperator = DBFilterOperatorRegistry.toDBOperator(criterion.m_operator).orElseThrow(
                () -> new InvalidSettingsException("Unknown filter operator \"%s\".".formatted(criterion.m_operator)));
            if (operatorRegistry != null
                && !operatorRegistry.findRegisteredOperators(actualColumnSpec.getType()).contains(dbOperator)) {
                throw new InvalidSettingsException(
                    ("Filter operator \"%s\" is not supported for column \"%s\" of type \"%s\" by the connected "
                        + "database. Re-open the dialog to choose a supported operator.")
                            .formatted(criterion.m_operator, criterion.m_column, actualColumnSpec.getType().getName()));
            }
        }
    }

    /**
     * Extracts the DB type from the given spec. In case of a live DB session it gets it from the session, otherwise
     * from the session summary. For very old port objects (prior KNIME 4.4), the type could be missing.
     *
     * @param spec the DB data port object spec
     * @return the DB type, if available
     */
    private static Optional<DBType> extractDBType(final DBDataPortObjectSpec spec) {
        if (spec.isSessionExists()) {
            return Optional.of(spec.getDBSession().getDBType());
        }
        return spec.getSessionSummary() //
            .map(DBSessionSummary::getDBType);
    }

    /**
     * Takes the filter criteria specified in the given parameters and creates a new {@link DBDataObject query object}
     * based on the passed {@link DBDataObject query object}.
     *
     * @param exec execution context for progress and cancellation
     * @param typeMapping type mapping configuration for the input data object
     * @param session the DB session to use for creating the new query object
     * @param data the input data object to create the new query object from
     * @param settings the filter parameters containing the filter criteria to apply
     * @return a new data object containing the new query with the filter criteria applied
     *
     * @throws InvalidSettingsException in case the filter criteria are invalid, e.g. unknown operator or column
     * @throws CanceledExecutionException if the execution was canceled while creating the new query object
     * @throws SQLException an exception from the database system
     */
    private static DBDataObject createFilteredDataObject(final ExecutionMonitor exec,
        final DataTypeMappingConfigurationData typeMapping, final DBSession session, final DBDataObject data,
        final DBFilterRow2NodeParameters settings)
        throws InvalidSettingsException, CanceledExecutionException, SQLException {

        final var root = convertToLegacyNode(settings);

        final var rowFilterAgent = session.getAgent(DBRowFilter.class);
        final var dbType = session.getDBType();
        final var operatorRegistry = DBOperatorRegistry.getInstance(dbType);
        final var newQuery = rowFilterAgent.createFilteredQuery(data.getQuery(), root, operatorRegistry);

        final var externalToKnime =
            typeMapping.resolve(DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType),
                DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, newQuery, externalToKnime);
    }

    static Node convertToLegacyNode(final DBFilterRow2NodeParameters settings) throws InvalidSettingsException {
        CheckUtils.checkArgument(settings.m_predicates != null && settings.m_predicates.length > 0,
            "No filter criteria specified"); // already checked by execute earlier
        if (settings.m_predicates.length == 1) {
            return new Node(convertToLegacyCondition(settings.m_predicates[0], 1));
        }

        final var group = new Group(0);
        final var groupType = settings.m_matchCriteria.isAnd() ? DefaultGroupTypes.AND : DefaultGroupTypes.OR;
        group.setType(groupType);
        final var groupNode = new Node(group);
        var conditionId = 1;
        for (final var criterion : settings.m_predicates) {
            final var conditionNode = new Node(convertToLegacyCondition(criterion, conditionId));
            conditionId++;
            groupNode.addChild(conditionNode);
        }
        return groupNode;
    }

    private static Condition convertToLegacyCondition(final DBFilterRow2NodeParameters.FilterCriterion criterion,
        final int id) throws InvalidSettingsException {
        final var condition = new Condition(id);
        condition.setColumnSpec(new ColumnSpec(criterion.m_column, criterion.m_columnType));
        final var operator = DBFilterOperatorRegistry.toDBOperator(criterion.m_operator).orElseThrow(
            () -> new InvalidSettingsException(String.format("Unknown filter operator \"%s\"", criterion.m_operator)));
        condition.setOperation(new Operation(operator,
            // stringify the parameters for the legacy condition in order to produce SQL code
            criterion.m_parameters == null ? new String[0] : criterion.m_parameters.toStringValues()));
        return condition;
    }
}
