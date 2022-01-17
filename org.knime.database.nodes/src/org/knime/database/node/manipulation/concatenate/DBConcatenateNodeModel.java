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

package org.knime.database.node.manipulation.concatenate;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.concatenate.DBConcatenate;
import org.knime.database.agent.concatenate.DBConcatenateObject;
import org.knime.database.agent.concatenate.DBConcatenateQueryParameters;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.model.DBColumn;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBMetadata;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionID;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Node model class for database concatenate node.
 *
 * @author Zkriya Rakhimberdiyev
 */
public class DBConcatenateNodeModel extends DBNodeModel {

    private static PortType[] getInPortTypes(final int nrIns) {
        if (nrIns < 1) {
            throw new IllegalArgumentException("invalid input count: " + nrIns);
        }
        final PortType[] result = new PortType[nrIns];
        Arrays.fill(result, DBDataPortObject.TYPE_OPTIONAL);
        result[0] = DBDataPortObject.TYPE;
        return result;
    }

    private static void validateDatabaseConnections(final DBDataPortObjectSpec[] portSpecs)
        throws InvalidSettingsException {

        final Set<DBSessionID> sessions = new HashSet<>();

        for (final DBDataPortObjectSpec postSpec : portSpecs) {
            sessions.add(postSpec.getSessionID());
        }

        if (sessions.size() != 1) {
            throw new InvalidSettingsException("Different database connections not supported");
        }
    }

    private final DBConcatenateConfig m_config = new DBConcatenateConfig();

    private DBDataPortObjectSpec m_dataSpec;

    /**
     * Creates new node model with two inputs and one output.
     */
    DBConcatenateNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE, DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE});
    }

    /**
     * Create new node with given number of inputs. All inputs except the first
     * one are declared as optional.
     *
     * @param nrIns number of inputs, must be >=1.
     */
    DBConcatenateNodeModel(final int nrIns) {
        super(getInPortTypes(nrIns), new PortType[]{DBDataPortObject.TYPE});
    }

    /**
     * Constructor for DBConcatenateNodeModel.
     *
     * @param portsConfiguration the ports configuration
     */
    DBConcatenateNodeModel(final PortsConfiguration portsConfiguration) {
        super(portsConfiguration.getInputPorts(), portsConfiguration.getOutputPorts());
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DBDataPortObjectSpec[] dataSpecs = new DBDataPortObjectSpec[inSpecs.length];

        for (int i = 0; i < inSpecs.length; i++) {
            dataSpecs[i] = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[i]);
        }

        final DBSession session = dataSpecs[0].getDBSession();
        final ConfigureExecutionMonitor exec = new ConfigureExecutionMonitor(session);
        setSupportOfUnionAndUnionAll(session.getMetadata());

        m_dataSpec = DBDataPortObjectSpec.create(exec, dataSpecs[0], () -> createDataObject(exec, session, dataSpecs));

        return new PortObjectSpec[]{m_dataSpec};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {
        exec.setMessage("Retrieving metadata from database");

        final DBDataPortObjectSpec[] dataSpecs =
            Arrays.stream(inData).map(spec -> ((DBDataPortObject)spec).getSpec()).toArray(DBDataPortObjectSpec[]::new);

        final DBSession session = dataSpecs[0].getDBSession();
        final DBDataObject data =
            m_dataSpec == null ? createDataObject(exec, session, dataSpecs) : m_dataSpec.getData();

        return new PortObject[]{new DBDataPortObject(dataSpecs[0], data)};
    }

    private DBDataObject createDataObject(final ExecutionMonitor exec, final DBSession session,
        final DBDataPortObjectSpec[] dataSpecs)
        throws InvalidSettingsException, CanceledExecutionException, SQLException {

        validateDatabaseConnections(dataSpecs);

        final DBConcatenate concatenateAgent = session.getAgent(DBConcatenate.class);
        final DBConcatenateQueryParameters queryParameters = createQueryParameters(dataSpecs);

        if (queryParameters.isIntersectOfColumns()
                && !concatenateAgent.hasIntersectOfColumns(queryParameters)) {
            throw new InvalidSettingsException("Tables do not have columns with same name for intersection");
        }

        final SQLQuery newQuery = concatenateAgent.createConcatenateQuery(queryParameters);

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, newQuery, dataSpecs[0]
            .getExternalToKnimeTypeMapping().resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME));
    }

    private DBConcatenateQueryParameters createQueryParameters(final DBDataPortObjectSpec[] dataSpecs) {

        final List<DBConcatenateObject> concatenateObjects = new ArrayList<>();

        for (DBDataPortObjectSpec dataSpec : dataSpecs) {
            final DBDataObject dataObject = dataSpec.getData();

            final String[] columnNames = Arrays.stream(dataObject.getDBTableSpec().getColumns())
                    .map(DBColumn::getName).toArray(String[]::new);
            final String[] columnTypes = Arrays.stream(dataObject.getDBTableSpec().getColumns())
                    .map(DBColumn::getColumnTypeName).toArray(String[]::new);

            concatenateObjects.add(new DBConcatenateObject(dataObject.getQuery(), columnNames, columnTypes));
        }

        return new DBConcatenateQueryParameters(m_config.getIntersectOfColumns().getBooleanValue(),
            m_config.getUnionOfRows().getBooleanValue(), concatenateObjects);
    }

    /**
     * Sets the config whether database supports union and union all.
     *
     * @param metaData of database
     * @throws InvalidSettingsException if both union and union all not supported
     */
    void setSupportOfUnionAndUnionAll(final DBMetadata metaData) throws InvalidSettingsException {
        final boolean supportsUnion = metaData.isSupportsUnion();
        final boolean supportsUnionAll = metaData.isSupportsUnionAll();

        if (!supportsUnion && !supportsUnionAll) {
            throw new InvalidSettingsException("Union and Union All not supported by the database");
        }

        if (!supportsUnion) {
            // reset union of rows configuration to false
            m_config.setUnionOfRows(false);
            setWarningMessage("Union not supported by the database");
        } else if (!supportsUnionAll) {
            m_config.setUnionOfRows(true);
            setWarningMessage("Union all not supported by the database");
        }
        //disable settings model if one of the methods isn't supported
        m_config.getUnionOfRows().setEnabled(supportsUnion && supportsUnionAll);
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

    @Override
    protected void resetInternal() {
        m_dataSpec = null;
    }

    /**
     * Gets the config.
     *
     * @return config
     */
    DBConcatenateConfig getConfig() {
        return m_config;
    }
}
