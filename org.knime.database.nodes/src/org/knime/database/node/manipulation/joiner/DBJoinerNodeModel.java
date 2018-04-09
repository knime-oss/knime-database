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
 * -------------------------------------------------------------------
 *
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
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.util.Pair;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.node.manipulation.joiner.DBJoinerAgent;
import org.knime.database.agent.node.manipulation.joiner.DBJoinerColumnMappingParameters;
import org.knime.database.agent.node.manipulation.joiner.DBJoinerQueryParameters;
import org.knime.database.agent.node.manipulation.joiner.impl.DefaultDBJoinerAgent;
import org.knime.database.agent.node.manipulation.joiner.mode.DuplicateHandling;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.manipulation.joiner.mode.JoinMode;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * Node model class for database joiner node.
 *
 * @author Mor Kalla
 */
final class DBJoinerNodeModel extends DBNodeModel {

    private DBJoinerConfig m_config = new DBJoinerConfig();

    /**
     * Constructor for DBJoinerNodeModel.
     */
    DBJoinerNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE, DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DBDataPortObjectSpec leftPortObjectSpec = (DBDataPortObjectSpec)inSpecs[0];
        final DBDataPortObjectSpec rightPortObjectSpec = (DBDataPortObjectSpec)inSpecs[1];

        validateJoinColumns(leftPortObjectSpec.getData().getKNIMETableSpec(),
            rightPortObjectSpec.getData().getKNIMETableSpec());
        if (m_config.getLeftJoinOnColumns().getStringArrayValue().length < 1) {
            throw new InvalidSettingsException("At least one pair of columns to join on has to be selected");
        }
        try {
            return new PortObjectSpec[]{
                createDbOutSpec(new ExecutionMonitor(), leftPortObjectSpec, rightPortObjectSpec).getSpec()};
        } catch (CanceledExecutionException | SQLException e) {
            throw new InvalidSettingsException(e);
        }
    }

    private void validateJoinColumns(final DataTableSpec leftSpec, final DataTableSpec rightSpec)
        throws InvalidSettingsException {

        final List<String> leftColumns = Arrays.asList(leftSpec.getColumnNames());
        for (String joinColumn : m_config.getLeftJoinOnColumns().getStringArrayValue()) {
            if (!leftColumns.contains(joinColumn)) {
                throw new InvalidSettingsException("Top table is missing join column " + joinColumn);
            }
        }

        final List<String> rightColumns = Arrays.asList(rightSpec.getColumnNames());
        for (String joinColumn : m_config.getRightJoinOnColumns().getStringArrayValue()) {
            if (!rightColumns.contains(joinColumn)) {
                throw new InvalidSettingsException("Bottom table is missing join column " + joinColumn);
            }
        }
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {
        exec.setMessage("Retrieving metadata from database");
        DBDataPortObjectSpec dbObjectLeft = ((DBDataPortObject)inData[0]).getSpec();
        DBDataPortObjectSpec dbObjectRight = ((DBDataPortObject)inData[1]).getSpec();
        return new PortObject[]{createDbOutSpec(exec, dbObjectLeft, dbObjectRight)};
    }

    private DBDataPortObject createDbOutSpec(final ExecutionMonitor exec, final DBDataPortObjectSpec inSpecLeft,
        final DBDataPortObjectSpec inSpecRight)
        throws InvalidSettingsException, CanceledExecutionException, SQLException {

        validateDatabaseConnections(inSpecLeft, inSpecRight);

        final DBDataObject leftDBDataObject = inSpecLeft.getData();
        final DBDataObject rightDBDataObject = inSpecRight.getData();

        final DataTableSpec leftSpec = leftDBDataObject.getKNIMETableSpec();
        final DataTableSpec rightSpec = rightDBDataObject.getKNIMETableSpec();

        final DBJoinerColumnMappingParameters columnMappingParameters = getColumnMapingParameters(leftSpec, rightSpec);

        final DBJoinerAgent joinerAgent = new DefaultDBJoinerAgent(inSpecLeft.getDBSession().getAgent());

        final Pair<Map<String, String>, Map<String, String>> columnMappings =
            joinerAgent.createOutputColumnMappings(leftSpec, rightSpec, columnMappingParameters);

        validateMapping(columnMappings);

        final DBJoinerQueryParameters queryParameters =
            getQueryAgentParameters(leftDBDataObject, rightDBDataObject, columnMappings);
        final SQLQuery newQuery = joinerAgent.createJoinQuery(queryParameters);

        final DBDataObject data =
            inSpecLeft.getDBSession().getAgent().getDBMetaDataReader().getDBDataObject(exec, newQuery);
        return new DBDataPortObject(inSpecLeft.getDBSession().getID(), data);
    }

    private void validateDatabaseConnections(final DBDataPortObjectSpec inSpecLeft,
        final DBDataPortObjectSpec inSpecRight) throws InvalidSettingsException {

        final DBConnectionProperties leftSession = inSpecLeft.getDBSession().getConnectionParameter();
        final DBConnectionProperties rightSession = inSpecRight.getDBSession().getConnectionParameter();

        if (!leftSession.getJdbcUrl().equals(rightSession.getJdbcUrl())) {
            throw new InvalidSettingsException("Database URL is different");
        }
        if (leftSession.getUserName() != null && !leftSession.getUserName().equals(rightSession.getUserName())) {
            throw new InvalidSettingsException("User is different");
        }
    }

    private DBJoinerColumnMappingParameters getColumnMapingParameters(final DataTableSpec leftSpec,
        final DataTableSpec rightSpec) {

        final String[] leftColumns = m_config.getLeftColumns().applyTo(leftSpec).getIncludes();
        final String[] rightColumns = m_config.getRightColumns().applyTo(rightSpec).getIncludes();

        final boolean filterLeftColumns = m_config.getFilterLeftJoinOnColumns().getBooleanValue();
        final List<String> leftFilterColumns = filterLeftColumns
            ? Arrays.asList(m_config.getLeftJoinOnColumns().getStringArrayValue()) : Collections.emptyList();

        final boolean filterRightColumns = m_config.getFilterRightJoinOnColumns().getBooleanValue();
        final List<String> rightFilterColumns = filterRightColumns
            ? Arrays.asList(m_config.getRightJoinOnColumns().getStringArrayValue()) : Collections.emptyList();

        final DuplicateHandling duplicateHandling = m_config.getDuplicateHandling();
        final String customSuffix = m_config.getCustomSuffix().getStringValue();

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
        final DBDataObject rightDBDataObject, final Pair<Map<String, String>, Map<String, String>> columnMappings) {
        final boolean matchAllJoinOnColumns = m_config.getAndComposition().getBooleanValue();
        final String joinKeyWorld = JoinMode.getJoinModeByText(m_config.getJoinMode().getStringValue()).getKeyword();
        final String[] leftJoinOnColumns = m_config.getLeftJoinOnColumns().getStringArrayValue();
        final String[] rightJoinOnColumns = m_config.getRightJoinOnColumns().getStringArrayValue();

        return new DBJoinerQueryParameters(leftDBDataObject.getQuery(), rightDBDataObject.getQuery(),
            matchAllJoinOnColumns, joinKeyWorld, columnMappings.getFirst(), columnMappings.getSecond(),
            leftJoinOnColumns, rightJoinOnColumns);
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_config.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadValidatedSettingsFrom(settings);
    }

}
