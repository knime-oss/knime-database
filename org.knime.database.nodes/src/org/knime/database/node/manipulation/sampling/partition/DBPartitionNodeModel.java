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

package org.knime.database.node.manipulation.sampling.partition;

import java.sql.SQLType;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.operation.DBSetOperation;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.DBSamplingParameters;
import org.knime.database.agent.sampling.DBSamplingResult;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.manipulation.sampling.DBSampleNodeConfig;
import org.knime.database.node.manipulation.sampling.method.CountMethod;
import org.knime.database.node.manipulation.sampling.method.SamplingMethod;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Node model class for database partition node.
 *
 * @author Mor Kalla
 */
final class DBPartitionNodeModel extends DBNodeModel {

    private static final int DEFAULT_FRACTION_SIZE = 70;

    private static final String WARNING_MESSAGE_OVERLAP = "Created partitions might overlap";

    private final DBSampleNodeConfig m_config = new DBSampleNodeConfig();

    /**
     * Constructs a DBPartitionNodeModel object.
     */
    protected DBPartitionNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE, DBDataPortObject.TYPE});
        m_config.getCountMethod().setStringValue(CountMethod.RELATIVE.toString());
        m_config.getRelativeFraction().setDoubleValue(DEFAULT_FRACTION_SIZE);
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DBDataPortObjectSpec dbPortSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[0]);

        final DBDataObject data = dbPortSpec.getData();
        final DBSession session = dbPortSpec.getDBSession();

        final boolean supportMinusOperation =
            session.getAttributeValues().get(SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_MINUS_OPERATION);

        if (!supportMinusOperation) {
            throw new InvalidSettingsException("Partition is not supported by this database.");
        }

        final SamplingMethod chosenSamplingMethod =
            SamplingMethod.getMethod(m_config.getSamplingMethod().getStringValue());

        if (isStratifiedMethod(chosenSamplingMethod)) {
            final DataTableSpec tableSpec = data.getKNIMETableSpec();
            if (!tableSpec.containsName(m_config.getClassColumnName().getStringValue())) {
                throw new InvalidSettingsException("Please choose a suitable column for stratified sampling.");
            }
        }

        if (mayOverlap(chosenSamplingMethod)) {
            setWarningMessage(WARNING_MESSAGE_OVERLAP);
        }

        return new PortObjectSpec[]{dbPortSpec, dbPortSpec};
    }

    private static boolean isStratifiedMethod(final SamplingMethod chosenSamplingMethod) {
        return SamplingMethod.STRATIFIED == chosenSamplingMethod;
    }

    private boolean mayOverlap(final SamplingMethod chosenSamplingMethod) {
        return SamplingMethod.RANDOM == chosenSamplingMethod && !m_config.getUseSeed().getBooleanValue();
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        final DBDataPortObject portObject = (DBDataPortObject)inObjects[0];
        final DBDataObject data = portObject.getData();
        final DBSession session = portObject.getDBSession();
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        final DataTypeMappingConfiguration<SQLType> externalToKnime = portObject.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME);

        final SamplingMethod chosenSamplingMethod =
            SamplingMethod.getMethod(m_config.getSamplingMethod().getStringValue());

        final boolean useRandomSampling = SamplingMethod.RANDOM == chosenSamplingMethod;

        final CountMethod countMethod = CountMethod.getMethod(m_config.getCountMethod().getStringValue());
        final boolean absolute = CountMethod.ABSOLUTE.equals(countMethod);

        final DBSampling samplingAgent = session.getAgent(DBSampling.class);

        final boolean useSeed = session.getAttributeValues().get(DefaultDBSampling.ATTRIBUTE_CAPABILITY_RANDOM_SEED)
            && m_config.getUseSeed().getBooleanValue();

        final DBSamplingParameters parameters = new DBSamplingParameters(data.getQuery(), absolute,
            m_config.getAbsoluteCount().getIntValue(), m_config.getRelativeFraction().getDoubleValue(),
            isStratifiedMethod(chosenSamplingMethod), m_config.getClassColumnName().getStringValue(), useSeed,
            Long.parseLong(m_config.getSeedValue().getStringValue()), useRandomSampling);

        final DBSamplingResult samplingResult = samplingAgent.createSamplingQuery(exec, parameters, externalToKnime);

        samplingResult.getWarningMessage().ifPresent(this::setWarningMessage);

        if (mayOverlap(chosenSamplingMethod)) {
            setWarningMessage(WARNING_MESSAGE_OVERLAP);
        }

        exec.setMessage("Retrieving result specification.");

        final DBMetadataReader metadataReaderAgent = session.getAgent(DBMetadataReader.class);
        final DBDataObject samplingData =
            metadataReaderAgent.getDBDataObject(exec, samplingResult.getQuery(), externalToKnime);

        final SQLQuery otherPartition =
            session.getAgent(DBSetOperation.class).createMinusQuery(data.getQuery(), samplingResult.getQuery());

        final DBDataObject otherPartitionData =
            metadataReaderAgent.getDBDataObject(exec, otherPartition, externalToKnime);

        return new PortObject[]{new DBDataPortObject(portObject, samplingData),
            new DBDataPortObject(portObject, otherPartitionData)};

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
