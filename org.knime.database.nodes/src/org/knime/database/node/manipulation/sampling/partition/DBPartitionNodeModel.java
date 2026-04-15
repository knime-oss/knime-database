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
 *   May 8, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.manipulation.sampling.partition;

import java.sql.SQLType;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.operation.DBSetOperation;
import org.knime.database.agent.sampling.DBSamplingResult;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.node.manipulation.sampling.AbstractDBSamplingNodeModel;
import org.knime.database.node.manipulation.sampling.AbstractDBSamplingNodeSettings.SamplingMode;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
final class DBPartitionNodeModel extends AbstractDBSamplingNodeModel<DBPartitionNodeSettings> {

    DBPartitionNodeModel(final WebUINodeConfiguration configuration) {
        super(configuration, DBPartitionNodeSettings.class);
    }

    private static final String WARNING_MESSAGE_OVERLAP = "Created partitions might overlap";

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs, final DBPartitionNodeSettings modelSettings)
        throws InvalidSettingsException {
        final var portSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[0]);

        final DBDataObject data = portSpec.getData();
        final DBSession session = portSpec.getDBSession();

        final boolean supportMinusOperation =
            session.getAttributeValues().get(SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_MINUS_OPERATION);

        if (!supportMinusOperation) {
            throw new InvalidSettingsException("Partition is not supported by this database.");
        }

        final var chosenSamplingMethod = modelSettings.m_mode;

        if (chosenSamplingMethod == SamplingMode.STRATIFIED) {
            final DataTableSpec tableSpec = data.getKNIMETableSpec();
            if (!tableSpec.containsName(modelSettings.m_classColumn)) {
                throw new InvalidSettingsException("Please choose a suitable column for stratified sampling.");
            }
        }

        if (chosenSamplingMethod == SamplingMode.RANDOM && modelSettings.m_seed.isEmpty()) {
            setWarningMessage(WARNING_MESSAGE_OVERLAP);
        }

        return new PortObjectSpec[]{portSpec, portSpec};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec,
        final DBPartitionNodeSettings modelSettings) throws Exception {
        final DBDataPortObject portObject = (DBDataPortObject)inObjects[0];
        final DBDataObject data = portObject.getData();
        final DBSession session = portObject.getDBSession();
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        final DataTypeMappingConfiguration<SQLType> externalToKnime = portObject.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME);

        final DBSamplingResult result = createSampling(exec, session, data, externalToKnime, modelSettings);
        result.getWarningMessage().ifPresent(this::setWarningMessage);

        if (modelSettings.m_mode == SamplingMode.RANDOM && modelSettings.m_seed.isEmpty()) {
            setWarningMessage(WARNING_MESSAGE_OVERLAP);
        }

        exec.setMessage("Retrieving result specification.");

        final var samplingData =
            session.getAgent(DBMetadataReader.class).getDBDataObject(exec, result.getQuery(), externalToKnime);

        final DBMetadataReader metadataReaderAgent = session.getAgent(DBMetadataReader.class);
        final SQLQuery otherPartition =
            session.getAgent(DBSetOperation.class).createMinusQuery(data.getQuery(), result.getQuery());

        final DBDataObject otherPartitionData =
            metadataReaderAgent.getDBDataObject(exec, otherPartition, externalToKnime);

        return new PortObject[]{new DBDataPortObject(portObject, samplingData),
            new DBDataPortObject(portObject, otherPartitionData)};
    }

}
