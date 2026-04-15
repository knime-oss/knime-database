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
 *   Feb 10, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.manipulation.joiner;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.util.Pair;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeModel;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.joiner.DBJoiner;
import org.knime.database.agent.joiner.DBJoinerColumnMappingParameters;
import org.knime.database.agent.joiner.DBJoinerQueryParameters;
import org.knime.database.agent.joiner.DuplicateHandling;
import org.knime.database.agent.joiner.JoinType;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.manipulation.joiner.DBJoinNodeSettings.CompositionMode;
import org.knime.database.node.manipulation.joiner.DBJoinNodeSettings.MatchingCriterion;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionID;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DBJoinNodeModel extends WebUINodeModel<DBJoinNodeSettings> {

    DBJoinNodeModel(final WebUINodeConfiguration configuration) {
        super(configuration, DBJoinNodeSettings.class);
    }

    private DBDataPortObjectSpec m_dataSpec;

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs, final DBJoinNodeSettings modelSettings)
        throws InvalidSettingsException {
        final DBDataPortObjectSpec leftPortObjectSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[0]);

        final DBDataPortObjectSpec rightPortObjectSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[1]);

        validateJoinColumns(leftPortObjectSpec.getData().getKNIMETableSpec(),
            rightPortObjectSpec.getData().getKNIMETableSpec(), modelSettings);

        if (modelSettings.m_matchingCriteria.length == 0) {
            throw new InvalidSettingsException("At least one pair of columns to join on has to be selected");
        }

        final DBSession session = leftPortObjectSpec.getDBSession();

        final ConfigureExecutionMonitor exec = new ConfigureExecutionMonitor(session);

        m_dataSpec = DBDataPortObjectSpec.create(exec, leftPortObjectSpec,
            () -> createDataObject(exec, session, leftPortObjectSpec, rightPortObjectSpec, modelSettings));
        return new PortObjectSpec[]{m_dataSpec};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec,
        final DBJoinNodeSettings modelSettings) throws Exception {
        exec.setMessage("Retrieving metadata from database");
        final DBDataPortObjectSpec dbObjectLeft = ((DBDataPortObject)inObjects[0]).getSpec();
        final DBDataPortObjectSpec dbObjectRight = ((DBDataPortObject)inObjects[1]).getSpec();

        final DBSession session = dbObjectLeft.getDBSession();

        final DBDataObject data = m_dataSpec == null
            ? createDataObject(exec, session, dbObjectLeft, dbObjectRight, modelSettings) : m_dataSpec.getData();

        return new PortObject[]{new DBDataPortObject(dbObjectLeft, data)};
    }

    private void validateJoinColumns(final DataTableSpec leftSpec, final DataTableSpec rightSpec,
        final DBJoinNodeSettings modelSettings) throws InvalidSettingsException {

        final List<String> leftColumns = Arrays.asList(leftSpec.getColumnNames());
        for (String joinColumn : Arrays.stream(modelSettings.m_matchingCriteria)
            .map(MatchingCriterion::getLeftTableColumn).toArray(String[]::new)) {
            if (!leftColumns.contains(joinColumn)) {
                throw new InvalidSettingsException("Top table is missing join column " + joinColumn);
            }
        }

        final List<String> rightColumns = Arrays.asList(rightSpec.getColumnNames());
        for (String joinColumn : Arrays.stream(modelSettings.m_matchingCriteria)
            .map(MatchingCriterion::getRightTableColumn).toArray(String[]::new)) {
            if (!rightColumns.contains(joinColumn)) {
                throw new InvalidSettingsException("Bottom table is missing join column " + joinColumn);
            }
        }
    }

    private DBDataObject createDataObject(final ExecutionMonitor exec, final DBSession session,
        final DBDataPortObjectSpec inSpecLeft, final DBDataPortObjectSpec inSpecRight,
        final DBJoinNodeSettings modelSettings)
        throws InvalidSettingsException, CanceledExecutionException, SQLException {

        validateDatabaseConnections(inSpecLeft, inSpecRight);

        final DBDataObject leftDBDataObject = inSpecLeft.getData();
        final DBDataObject rightDBDataObject = inSpecRight.getData();

        final DataTableSpec leftSpec = leftDBDataObject.getKNIMETableSpec();
        final DataTableSpec rightSpec = rightDBDataObject.getKNIMETableSpec();

        final DBJoinerColumnMappingParameters columnMappingParameters =
            getColumnMapingParameters(leftSpec, rightSpec, modelSettings);

        final DBJoiner joinerAgent = session.getAgent(DBJoiner.class);

        final Pair<Map<String, String>, Map<String, String>> columnMappings =
            joinerAgent.createJoinResultOutputColumnMappings(leftSpec, rightSpec, columnMappingParameters);

        validateMapping(columnMappings);

        final DBJoinerQueryParameters queryParameters =
            getQueryAgentParameters(leftDBDataObject, rightDBDataObject, columnMappings, modelSettings);
        final SQLQuery newQuery = joinerAgent.createJoinQuery(queryParameters);

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, newQuery, inSpecLeft
            .getExternalToKnimeTypeMapping().resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME));
    }

    private DBJoinerColumnMappingParameters getColumnMapingParameters(final DataTableSpec leftSpec,
        final DataTableSpec rightSpec, final DBJoinNodeSettings modelSettings) {

        final String[] leftColumns = modelSettings.m_leftColumnSelectionConfig.filterFromFullSpec(leftSpec);
        final String[] rightColumns = modelSettings.m_rightColumnSelectionConfig.filterFromFullSpec(rightSpec);

        final boolean filterLeftColumns = modelSettings.m_filterJoinColumnsFromLeftTable;
        final List<String> leftFilterColumns =
            filterLeftColumns ? Arrays.asList(Arrays.stream(modelSettings.m_matchingCriteria)
                .map(MatchingCriterion::getLeftTableColumn).toArray(String[]::new)) : Collections.emptyList();

        final boolean filterRightColumns = modelSettings.m_filterJoinColumnsFromRightTable;
        final List<String> rightFilterColumns =
            filterRightColumns ? Arrays.asList(Arrays.stream(modelSettings.m_matchingCriteria)
                .map(MatchingCriterion::getRightTableColumn).toArray(String[]::new)) : Collections.emptyList();

        final DuplicateHandling duplicateHandling = modelSettings.m_handlingMode.getHandling();
        final String customSuffix = modelSettings.m_suffix;

        return new DBJoinerColumnMappingParameters(leftColumns, rightColumns, leftFilterColumns, rightFilterColumns,
            duplicateHandling, customSuffix);
    }

    private void validateMapping(final Pair<Map<String, String>, Map<String, String>> columnMappings)
        throws InvalidSettingsException {
        if (columnMappings.getFirst().size() + columnMappings.getSecond().size() < 1) {
            throw new InvalidSettingsException("No column selected");
        }
    }

    private DBJoinerQueryParameters getQueryAgentParameters(final DBDataObject leftDBDataObject,
        final DBDataObject rightDBDataObject, final Pair<Map<String, String>, Map<String, String>> columnMappings,
        final DBJoinNodeSettings modelSettings) {
        final boolean matchAllJoinOnColumns = modelSettings.m_compositionMode == CompositionMode.MATCH_ALL;
        final JoinType joinType = getJoinType(modelSettings);
        final String[] leftJoinOnColumns = Arrays.stream(modelSettings.m_matchingCriteria)
            .map(MatchingCriterion::getLeftTableColumn).toArray(String[]::new);
        final String[] rightJoinOnColumns = Arrays.stream(modelSettings.m_matchingCriteria)
            .map(MatchingCriterion::getRightTableColumn).toArray(String[]::new);

        return new DBJoinerQueryParameters(leftDBDataObject.getQuery(), rightDBDataObject.getQuery(),
            matchAllJoinOnColumns, joinType, columnMappings.getFirst(), columnMappings.getSecond(), leftJoinOnColumns,
            rightJoinOnColumns);
    }

    private static JoinType getJoinType(final DBJoinNodeSettings modelSettings) {
        if (modelSettings.m_includeLeftUnmatchedInOutput && modelSettings.m_includeRightUnmatchedInOutput) {
            return JoinType.FULL_OUTER_JOIN;
        } else if (modelSettings.m_includeLeftUnmatchedInOutput && !modelSettings.m_includeRightUnmatchedInOutput) {
            return JoinType.LEFT_OUTER_JOIN;
        } else if (modelSettings.m_includeRightUnmatchedInOutput) {
            return JoinType.RIGHT_OUTER_JOIN;
        } else {
            return JoinType.INNER_JOIN;
        }
    }

    private static void validateDatabaseConnections(final DBDataPortObjectSpec inSpecLeft,
        final DBDataPortObjectSpec inSpecRight) throws InvalidSettingsException {

        final DBSessionID leftSessionID = inSpecLeft.getSessionID();
        final DBSessionID rightSessionID = inSpecRight.getSessionID();
        if (!leftSessionID.equals(rightSessionID)) {
            throw new InvalidSettingsException("Different database connections not supported");
        }
    }

}
