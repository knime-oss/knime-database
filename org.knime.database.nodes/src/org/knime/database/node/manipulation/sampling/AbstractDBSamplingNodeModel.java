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
 *   Apr 24, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.manipulation.sampling;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLType;
import java.text.NumberFormat;
import java.util.Locale;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeModel;
import org.knime.database.DBDataObject;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.DBSamplingParameters;
import org.knime.database.agent.sampling.DBSamplingResult;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.node.manipulation.sampling.AbstractDBSamplingNodeSettings.CountMode;
import org.knime.database.node.manipulation.sampling.AbstractDBSamplingNodeSettings.SamplingMode;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Abstract WebUI node model for sampling rows of a DB table.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @param <T> the settings class
 */
@SuppressWarnings("restriction")
public abstract class AbstractDBSamplingNodeModel<T extends AbstractDBSamplingNodeSettings> extends WebUINodeModel<T> {

    /**
     * @param configuration
     * @param modelSettingsClass
     */
    protected AbstractDBSamplingNodeModel(final WebUINodeConfiguration configuration,
        final Class<T> modelSettingsClass) {
        super(configuration, modelSettingsClass);
    }

    @Override
    protected void validateSettings(final T settings) throws InvalidSettingsException {
        final var countMode = settings.m_partitioningMode;
        switch (countMode) {
            case RELATIVE:
                validatePercentage(settings.m_percentage);
                break;
            case ABSOLUTE:
                validateCount(settings.m_count);
                break;
            default:
                throw new InvalidSettingsException("Unknown method: " + countMode);
        }

        if (SamplingMode.STRATIFIED == settings.m_mode && (settings.m_classColumn == null)) {
            throw new InvalidSettingsException("No class column for stratified sampling selected");
        }
    }

    /**
     * Min percentage.
     */
    public static final double MIN_PERCENTAGE = 0.0;

    /**
     * Max percentage.
     */
    public static final double MAX_PERCENTAGE = 100.0;

    private static void validatePercentage(final double percentage) throws InvalidSettingsException {
        if (percentage < MIN_PERCENTAGE || percentage > MAX_PERCENTAGE) {
            NumberFormat f = NumberFormat.getPercentInstance(Locale.US);
            String p = f.format(percentage);
            throw new InvalidSettingsException("Invalid percentage: " + p);
        }
    }

    //TODO Validation differs from Dialog validation, should be reevaluated with FEATKNAP-312
    private static void validateCount(final int count) throws InvalidSettingsException {
        if (count < 0) {
            throw new InvalidSettingsException("Invalid count: " + count);
        }
    }

    /**
     * @param exec
     * @param session
     * @param data
     * @param externalToKnime
     * @param modelSettings
     * @return a sampling result
     * @throws CanceledExecutionException
     * @throws InvalidSettingsException
     * @throws SQLException
     * @throws IOException
     */
    protected DBSamplingResult createSampling(final ExecutionMonitor exec, final DBSession session,
        final DBDataObject data, final DataTypeMappingConfiguration<SQLType> externalToKnime, final T modelSettings)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException {

        final SamplingMode mode = modelSettings.m_mode;

        final boolean useRandomSampling = mode == SamplingMode.RANDOM;

        final boolean absolute = modelSettings.m_partitioningMode == CountMode.ABSOLUTE;

        final DBSampling samplingAgent = session.getAgent(DBSampling.class);

        final Long seed = modelSettings.m_seed.isPresent() ? modelSettings.m_seed.get() : null;

        final boolean useSeed =
            session.getAttributeValues().get(DefaultDBSampling.ATTRIBUTE_CAPABILITY_RANDOM_SEED) && seed != null;

        final DBSamplingParameters parameters = new DBSamplingParameters(data.getQuery(), absolute,
            modelSettings.m_count, modelSettings.m_percentage, modelSettings.m_mode == SamplingMode.STRATIFIED,
            modelSettings.m_classColumn, useSeed, useSeed ? seed : 0L, useRandomSampling);
        return samplingAgent.createSamplingQuery(exec, parameters, externalToKnime);
    }

}
