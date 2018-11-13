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
package org.knime.database.node.manipulation.sampling.sampling;

import java.sql.SQLType;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.DBDataObject;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.DBSamplingParameters;
import org.knime.database.agent.sampling.DBSamplingResult;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.DBDataNodeModel;
import org.knime.database.node.manipulation.sampling.DBSampleNodeConfig;
import org.knime.database.node.manipulation.sampling.method.CountMethod;
import org.knime.database.node.manipulation.sampling.method.SamplingMethod;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * Node model class for database sampling node.
 *
 * @author Mor Kalla
 */
final class DBSampleNodeModel extends DBDataNodeModel {

    private final DBSampleNodeConfig m_config = new DBSampleNodeConfig();

    @Override
    protected DBDataPortObjectSpec configure(final DBDataPortObjectSpec portSpec) throws InvalidSettingsException {

        if (isStratifiedMethod()) {
            final DataTableSpec tableSpec = portSpec.getData().getKNIMETableSpec();
            if (!tableSpec.containsName(m_config.getClassColumnName().getStringValue())) {
                throw new InvalidSettingsException("Please choose a suitable column for stratified sampling.");
            }
        }
        return portSpec;
    }

    @Override
    protected DBDataObject createDataObject(final ExecutionMonitor exec, final DBSession session,
        final DBDataObject data, final DataTypeMappingConfigurationData externalToKnime) throws Exception {

        final boolean useRandomSampling =
            SamplingMethod.RANDOM == SamplingMethod.getMethod(m_config.getSamplingMethod().getStringValue());

        final CountMethod countMethod = CountMethod.getMethod(m_config.getCountMethod().getStringValue());

        final boolean absolute = CountMethod.ABSOLUTE.equals(countMethod);

        final DBSampling samplingAgent = session.getAgent(DBSampling.class);

        final boolean useSeed = session.getAttributeValues().get(DefaultDBSampling.ATTRIBUTE_CAPABILITY_RANDOM_SEED)
            && m_config.getUseSeed().getBooleanValue();

        final DBSamplingParameters parameters = new DBSamplingParameters(data.getQuery(), absolute,
            m_config.getAbsoluteCount().getIntValue(), m_config.getRelativeFraction().getDoubleValue(),
            isStratifiedMethod(), m_config.getClassColumnName().getStringValue(), useSeed,
            Long.parseLong(m_config.getSeedValue().getStringValue()), useRandomSampling);

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        final DataTypeMappingConfiguration<SQLType> externalToKnimeMappingConfiguration =
            externalToKnime.resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        final DBSamplingResult result =
            samplingAgent.createSamplingQuery(exec, parameters, externalToKnimeMappingConfiguration);

        result.getWarningMessage().ifPresent(this::setWarningMessage);

        exec.setMessage("Retrieving result specification.");

        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, result.getQuery(),
            externalToKnimeMappingConfiguration);
    }

    private boolean isStratifiedMethod() {
        return SamplingMethod.STRATIFIED == SamplingMethod.getMethod(m_config.getSamplingMethod().getStringValue());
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
