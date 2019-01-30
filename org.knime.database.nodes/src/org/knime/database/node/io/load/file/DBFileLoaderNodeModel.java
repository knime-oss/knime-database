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
package org.knime.database.node.io.load.file;

import static org.knime.core.node.streamable.InputPortRole.NONDISTRIBUTED_NONSTREAMABLE;
import static org.knime.core.node.streamable.InputPortRole.NONDISTRIBUTED_STREAMABLE;

import org.knime.base.filehandling.remote.connectioninformation.port.ConnectionInformationPortObject;
import org.knime.base.filehandling.remote.connectioninformation.port.ConnectionInformationPortObjectSpec;
import org.knime.base.node.io.csvwriter.FileWriterSettings;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.core.node.streamable.InputPortRole;
import org.knime.core.node.streamable.PartitionInfo;
import org.knime.core.node.streamable.PortInput;
import org.knime.core.node.streamable.PortObjectInput;
import org.knime.core.node.streamable.PortObjectOutput;
import org.knime.core.node.streamable.PortOutput;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.node.streamable.StreamableOperator;
import org.knime.database.agent.loader.DBLoadTableParameters;
import org.knime.database.agent.loader.DBLoader;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.database.node.component.format.file.SettingsModelCsvFileFormat;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * The node model for the <em>database file loader</em> node.
 *
 * @author Noemi Balassa
 */
public class DBFileLoaderNodeModel extends DBNodeModel {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBFileLoaderNodeModel.class);

    private static final InputPortRole[] INPUT_PORT_ROLES =
        {NONDISTRIBUTED_STREAMABLE, NONDISTRIBUTED_NONSTREAMABLE, NONDISTRIBUTED_NONSTREAMABLE};

    private static final PortType[] INPUT_PORT_TYPES =
        {BufferedDataTable.TYPE, DBSessionPortObject.TYPE, ConnectionInformationPortObject.TYPE_OPTIONAL};

    private static final PortType[] OUTPUT_PORT_TYPES = {DBDataPortObject.TYPE};

    private final SettingsModelCsvFileFormat m_fileFormatModel = new SettingsModelCsvFileFormat("fileFormat");

    private final SettingsModelDBMetadata m_tableNameModel = new SettingsModelDBMetadata("tableName");

    private final SettingsModelBoolean m_truncateModel = new SettingsModelBoolean("truncate", false);

    /**
     * Constructs a {@link DBFileLoaderNodeModel}.
     */
    public DBFileLoaderNodeModel() {
        super(INPUT_PORT_TYPES, OUTPUT_PORT_TYPES);
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        final ConnectionInformationPortObjectSpec connectionInformationPortObjectSpec =
            (ConnectionInformationPortObjectSpec)inSpecs[2];
        if (connectionInformationPortObjectSpec != null) {
            throw new InvalidSettingsException("File uploading is not supported.");
        }
        return new PortObjectSpec[]{null};
    }

    @Override
    public StreamableOperator createStreamableOperator(final PartitionInfo partitionInfo,
        final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        return new StreamableOperator() {
            @Override
            public void runFinal(final PortInput[] inputs, final PortOutput[] outputs, final ExecutionContext exec)
                throws Exception {
                ((PortObjectOutput)outputs[0]).setPortObject(load(// Forced line break.
                    (RowInput)inputs[0], // Forced line break.
                    (DBSessionPortObject)((PortObjectInput)inputs[1]).getPortObject(), // Forced line break.
                    (ConnectionInformationPortObject)((PortObjectInput)inputs[2]).getPortObject(), // Forced line break.
                    exec));
            }
        };
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        return new PortObject[]{load(// Forced line break.
            new DataTableRowInput((BufferedDataTable)inObjects[0]), // Forced line break.
            (DBSessionPortObject)inObjects[1], // Forced line break.
            (ConnectionInformationPortObject)inObjects[2], // Forced line break.
            exec)};
    }

    @Override
    public InputPortRole[] getInputPortRoles() {
        return INPUT_PORT_ROLES;
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_fileFormatModel.loadSettingsFrom(settings);
        m_tableNameModel.loadSettingsFrom(settings);
        m_truncateModel.loadSettingsFrom(settings);
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_fileFormatModel.saveSettingsTo(settings);
        m_tableNameModel.saveSettingsTo(settings);
        m_truncateModel.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_fileFormatModel.validateSettings(settings);
        m_tableNameModel.validateSettings(settings);
        m_truncateModel.validateSettings(settings);
    }

    private DBDataPortObject load(final RowInput rowInput, final DBSessionPortObject sessionPortObject,
        final ConnectionInformationPortObject connectionInformationPortObject, final ExecutionContext exec)
        throws Exception {
        final DBSession session = sessionPortObject.getDBSession();
        final DBLoadTableParameters<FileWriterSettings> parameters;
        if (connectionInformationPortObject == null) {
            parameters = new DBLoadTableParameters<>(m_truncateModel.getBooleanValue(),
                m_fileFormatModel.getFileWriterSettings());
        } else {
            throw new UnsupportedOperationException("File copying is not supported yet.");
        }
        session.getAgent(DBLoader.class).load(exec, m_tableNameModel.toDBTable(), rowInput, parameters);
        final SettingsModelDBMetadata tableNameModel = m_tableNameModel;
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        return new DBDataPortObject(sessionPortObject,
            session.getAgent(DBMetadataReader.class).getDBDataObject(exec, tableNameModel.getSchema(),
                tableNameModel.getTable(), sessionPortObject.getExternalToKnimeTypeMapping().resolve(mappingService,
                    DataTypeMappingDirection.EXTERNAL_TO_KNIME)));
    }

}
