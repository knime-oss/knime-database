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

package org.knime.database.node.io.parameterizedmanipulator;

import java.sql.SQLType;
import java.util.List;

import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.streamable.BufferedDataTableRowOutput;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.core.node.streamable.InputPortRole;
import org.knime.core.node.streamable.PartitionInfo;
import org.knime.core.node.streamable.PortInput;
import org.knime.core.node.streamable.PortObjectInput;
import org.knime.core.node.streamable.PortObjectOutput;
import org.knime.core.node.streamable.PortOutput;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.node.streamable.RowOutput;
import org.knime.core.node.streamable.StreamableOperator;
import org.knime.core.util.Pair;
import org.knime.core.webui.node.dialog.defaultdialog.NodeParametersUtil;
import org.knime.database.SQLCommand;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.ParameterizedWriteParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.io.ParameterizedSQLStatementParser;
import org.knime.database.node.io.StreamingDMLStatusListener;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.node.webui.typemapping.DBOutputTypeMappingParameters;
import org.knime.database.node.webui.typemapping.DBTypeMappingUtils;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * The node model for the parameterized db manipulation node.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class ParameterizedDBManipulatorNodeModel extends DBNodeModel implements FlowVariableProvider {

    private static final String COL_PREFIX = "Manipulation";

    private static final NodeLogger LOGGER = NodeLogger.getLogger(ParameterizedDBManipulatorNodeModel.class);

    private ParameterizedDBManipulatorScriptingNodeParameters m_parameters;

    private final ParameterizedSQLStatementParser m_statementParser = new ParameterizedSQLStatementParser(this);

    /**
     * Constructs the {@link ParameterizedDBManipulatorNodeModel}.
     */
    ParameterizedDBManipulatorNodeModel() {
        super(new PortType[]{BufferedDataTable.TYPE, DBSessionPortObject.TYPE},
            new PortType[]{BufferedDataTable.TYPE, DBSessionPortObject.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        if (m_parameters == null) {
            m_parameters =
                NodeParametersUtil.createSettings(ParameterizedDBManipulatorScriptingNodeParameters.class, inSpecs);
        }

        final DataTableSpec tableSpec = DBNodeModelHelper.asDataTableSpec(inSpecs[0]);

        final DBSessionPortObjectSpec sessionSpec = DBNodeModelHelper.asDBSessionPortObjectSpec(inSpecs[1]);

        final DBSession session = sessionSpec.getDBSession();

        final DataTableSpec dataOutputSpec = m_parameters.m_showStatus ? new DataTableSpec(tableSpec,
            StreamingDMLStatusListener.createStatusAndErrorTableSpec(COL_PREFIX, tableSpec)) : tableSpec;

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = sessionSpec.getKnimeToExternalTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL)
            .with(DBTypeMappingUtils.createOutputMapping( //
                mappingService, //
                m_parameters.m_outputTypeMapping.m_byNameSettings, //
                m_parameters.m_outputTypeMapping.m_byTypeSettings //
            ));

        if (!knimeToExternal.isValid()) {
            throw new InvalidSettingsException("The data type mapping configuration is not valid.");
        }

        return new PortObjectSpec[]{dataOutputSpec, sessionSpec};
    }

    @Override
    public InputPortRole[] getInputPortRoles() {
        return new InputPortRole[]{InputPortRole.NONDISTRIBUTED_STREAMABLE, InputPortRole.NONDISTRIBUTED_NONSTREAMABLE};
    }

    @Override
    public StreamableOperator createStreamableOperator(final PartitionInfo partitionInfo,
        final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        return new StreamableOperator() {
            @Override
            public void runFinal(final PortInput[] inputPorts, final PortOutput[] outputPorts,
                final ExecutionContext exec) throws Exception {
                assert inputPorts.length == 2 : "Two input ports must be provided.";
                LOGGER.debug("Preparing for a database manipulation");
                final RowInput rowInput = (RowInput)inputPorts[0]; // input data port
                final PortObjectInput sessionPortInput = (PortObjectInput)inputPorts[1]; // database session input port
                final RowOutput dataOutput = (RowOutput)outputPorts[0]; // output data port
                final PortObjectOutput dbOutput = (PortObjectOutput)outputPorts[1]; // output database data port
                final DBSessionPortObject sessionPortObject = (DBSessionPortObject)sessionPortInput.getPortObject();
                executeStreamable(rowInput, -1, sessionPortObject, dataOutput, false, dbOutput, exec);
            }
        };
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {
        final BufferedDataTable inTable = (BufferedDataTable)inData[0];
        final DataTableRowInput dataInput = new DataTableRowInput(inTable);
        final DataTableSpec tableSpec = dataInput.getDataTableSpec();
        final DBSessionPortObject sessionPort = (DBSessionPortObject)inData[1];
        final BufferedDataTableRowOutput dataOutput = m_parameters.m_showStatus
            ? new BufferedDataTableRowOutput(exec
                .createDataContainer(StreamingDMLStatusListener.createStatusAndErrorTableSpec(COL_PREFIX, tableSpec)))
            : null;
        final PortObjectOutput dbDataOutput = new PortObjectOutput();
        executeStreamable(dataInput, inTable.size(), sessionPort, dataOutput, true, dbDataOutput, exec);
        return new PortObject[]{
            dataOutput == null ? inTable : exec.createJoinedTable(inTable, dataOutput.getDataTable(), exec),
            dbDataOutput.getPortObject()};
    }

    private void executeStreamable(final RowInput rowInput, final long size,
        final DBSessionPortObject sessionPortObject, final RowOutput dataOutput, final boolean statusOutputOnly,
        final PortObjectOutput dbOutput, final ExecutionMonitor exec) throws Exception {
        final DBSession session = sessionPortObject.getDBSession();

        final DataTableSpec inSpec = rowInput.getDataTableSpec();
        final InputData inputData = new InputData(rowInput, size);
        final int batchSize = m_parameters.m_batchSize;
        final boolean failOnError = m_parameters.m_failOnError;
        final UIParameters uiParameters = new UIParameters(batchSize, failOnError);
        final Pair<SQLCommand, List<String>> pair =
            m_statementParser.parseSQLCommand(m_parameters.m_sqlStatemt, inSpec);

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = sessionPortObject.getKnimeToExternalTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL)
            .with(DBTypeMappingUtils.createOutputMapping( //
                mappingService, //
                m_parameters.m_outputTypeMapping.m_byNameSettings, //
                m_parameters.m_outputTypeMapping.m_byTypeSettings //
            ));

        final DMLStatusListener statusListener = dataOutput == null ? null //
            : m_parameters.m_showStatus //
                ? statusOutputOnly //
                    ? StreamingDMLStatusListener.forStreamingStatusOnly(dataOutput)
                    : StreamingDMLStatusListener.forStreamingInputWithStatus(dataOutput)
                : StreamingDMLStatusListener.forStreamingUnchangedInput(dataOutput);

        final ParameterizedWriteParameters params = statusListener == null
            ? new ParameterizedWriteParameters(pair.getFirst(), pair.getSecond(), uiParameters, inputData,
                knimeToExternal)
            : new ParameterizedWriteParameters(pair.getFirst(), pair.getSecond(), uiParameters, inputData,
                knimeToExternal, statusListener);

        final DBWriter writer = session.getAgent(DBWriter.class);
        final DMLResult result = writer.manipulate(exec, params);

        addExistingWarningsToNode(result);

        dbOutput.setPortObject(sessionPortObject);
        if (dataOutput != null) {
            // close output port
            dataOutput.close();
        }
    }

    private void addExistingWarningsToNode(final DMLResult result) {
        if (result.hasWarnings()) {
            final String warningMessage = String.join("\n", result.getWarnings());
            setWarningMessage(warningMessage);
        }
    }
    @Override
    protected void resetInternal() {
        //nothing to reset
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        var parameters = m_parameters == null //
            ? NodeParametersUtil.createSettings(ParameterizedDBManipulatorScriptingNodeParameters.class) //
            : m_parameters;
        NodeParametersUtil.saveSettings(ParameterizedDBManipulatorScriptingNodeParameters.class, parameters, settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        var parameters =
            NodeParametersUtil.loadSettings(settings, ParameterizedDBManipulatorScriptingNodeParameters.class);
        DBOutputTypeMappingParameters.validateByNameSettings(parameters.m_outputTypeMapping.m_byNameSettings);
        DBOutputTypeMappingParameters.validateByTypeSettings(parameters.m_outputTypeMapping.m_byTypeSettings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_parameters =
            NodeParametersUtil.loadSettings(settings, ParameterizedDBManipulatorScriptingNodeParameters.class);
    }

}
