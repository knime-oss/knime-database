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
 *   2018. márc. 13. (Mor Kalla): created
 */
package org.knime.database.node.manipulation.sampling;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelDoubleBounded;
import org.knime.core.node.defaultnodesettings.SettingsModelIntegerBounded;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.database.node.DBNodeConfig;
import org.knime.database.node.manipulation.sampling.method.CountMethod;
import org.knime.database.node.manipulation.sampling.method.SamplingMethod;

/**
 * Configuration class for database sampling node.
 *
 * @author Mor Kalla
 */
public class DBSamplingNodeConfig implements DBNodeConfig {

    private static final int MIN_VALUE = 0;

    private static final int DEFAULT_VALUE_ABSOLUTE_COUNT = 100;

    private static final int DEFAULT_VALUE_RELATIVE_COUNT = 10;

    private static final int MAX_VALUE_RELATIVE_COUNT = 100;

    private final SettingsModelString m_countMethod =
        new SettingsModelString("method", CountMethod.ABSOLUTE.toString());

    private final SettingsModelIntegerBounded m_absoluteCount =
        new SettingsModelIntegerBounded("count", DEFAULT_VALUE_ABSOLUTE_COUNT, MIN_VALUE, Integer.MAX_VALUE);

    private final SettingsModelDoubleBounded m_relativeFraction =
        new SettingsModelDoubleBounded("fraction", DEFAULT_VALUE_RELATIVE_COUNT, MIN_VALUE, MAX_VALUE_RELATIVE_COUNT);

    private final SettingsModelString m_samplingMethod =
        new SettingsModelString("samplingMethod", SamplingMethod.FIRST.toString());

    private final SettingsModelBoolean m_stratified = new SettingsModelBoolean("stratifiedSampling", false);

    private final SettingsModelString m_classColumnName = new SettingsModelString("class_column", null);

    /**
     * Constructor for DBSamplingNodeConfig.
     */
    public DBSamplingNodeConfig() {
        m_relativeFraction.setEnabled(false);
        m_classColumnName.setEnabled(false);
    }

    /**
     * @return the countMethod
     */
    public SettingsModelString getCountMethod() {
        return m_countMethod;
    }

    /**
     * @return the absoluteCount
     */
    public SettingsModelIntegerBounded getAbsoluteCount() {
        return m_absoluteCount;
    }

    /**
     * @return the relativeFraction
     */
    public SettingsModelDoubleBounded getRelativeFraction() {
        return m_relativeFraction;
    }

    /**
     * @return the samplingMethod
     */
    public SettingsModelString getSamplingMethod() {
        return m_samplingMethod;
    }

    /**
     * @return the stratified
     */
    public SettingsModelBoolean getStratified() {
        return m_stratified;
    }

    /**
     * @return the classColumnName
     */
    public SettingsModelString getClassColumnName() {
        return m_classColumnName;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_countMethod.saveSettingsTo(settings);
        m_absoluteCount.saveSettingsTo(settings);
        m_relativeFraction.saveSettingsTo(settings);
        m_samplingMethod.saveSettingsTo(settings);
        m_stratified.saveSettingsTo(settings);
        m_classColumnName.saveSettingsTo(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_countMethod.validateSettings(settings);
        m_absoluteCount.validateSettings(settings);
        m_relativeFraction.validateSettings(settings);
        m_samplingMethod.validateSettings(settings);
        m_stratified.validateSettings(settings);
        m_classColumnName.validateSettings(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_countMethod.loadSettingsFrom(settings);
        m_absoluteCount.loadSettingsFrom(settings);
        m_relativeFraction.loadSettingsFrom(settings);
        m_samplingMethod.loadSettingsFrom(settings);
        m_stratified.loadSettingsFrom(settings);
        m_classColumnName.loadSettingsFrom(settings);
    }

}
