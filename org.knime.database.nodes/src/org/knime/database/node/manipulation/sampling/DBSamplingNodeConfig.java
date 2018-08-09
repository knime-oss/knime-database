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
 *   Mar 13, 2018 (Mor Kalla): created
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

    private static final String DEFAULT_SEEDING_VALUE = "123456";

    private final SettingsModelString m_countMethod =
        new SettingsModelString("method", CountMethod.ABSOLUTE.toString());

    private final SettingsModelIntegerBounded m_absoluteCount =
        new SettingsModelIntegerBounded("count", DEFAULT_VALUE_ABSOLUTE_COUNT, MIN_VALUE, Integer.MAX_VALUE);

    private final SettingsModelDoubleBounded m_relativeFraction =
        new SettingsModelDoubleBounded("fraction", DEFAULT_VALUE_RELATIVE_COUNT, MIN_VALUE, MAX_VALUE_RELATIVE_COUNT);

    private final SettingsModelString m_samplingMethod =
        new SettingsModelString("samplingMethod", SamplingMethod.FIRST.toString());

    private final SettingsModelString m_classColumnName = new SettingsModelString("classColumn", null);

    private final SettingsModelBoolean m_useSeed = new SettingsModelBoolean("useSeed", false);

    private final SettingsModelString m_seedingValue =
        new SettingsModelString("seedingValue", DEFAULT_SEEDING_VALUE);

    /**
     * Constructor for {@link DBSamplingNodeConfig}.
     */
    public DBSamplingNodeConfig() {
        m_relativeFraction.setEnabled(false);
        m_classColumnName.setEnabled(false);
        m_useSeed.setEnabled(false);
        m_seedingValue.setEnabled(false);
    }

    /**
     * Gets the settings model for count method.
     *
     * @return the {@link SettingsModelString} for count method
     */
    public SettingsModelString getCountMethod() {
        return m_countMethod;
    }

    /**
     * Gets the settings model for absolute count.
     *
     * @return the {@link SettingsModelIntegerBounded} for absolute count
     */
    public SettingsModelIntegerBounded getAbsoluteCount() {
        return m_absoluteCount;
    }

    /**
     * Gets the settings model for relative fraction.
     *
     * @return the {@link SettingsModelDoubleBounded} for relative fraction
     */
    public SettingsModelDoubleBounded getRelativeFraction() {
        return m_relativeFraction;
    }

    /**
     * Gets the settings model for sampling method.
     *
     * @return the {@link SettingsModelString} for sampling method
     */
    public SettingsModelString getSamplingMethod() {
        return m_samplingMethod;
    }

    /**
     * Gets the settings model for class column name.
     *
     * @return the {@link SettingsModelString} for class column name
     */
    public SettingsModelString getClassColumnName() {
        return m_classColumnName;
    }

    /**
     * Gets the settings model for usage of seeding option.
     *
     * @return the {@link SettingsModelBoolean} for seeding option
     */
    public SettingsModelBoolean getUseSeed() {
        return m_useSeed;
    }

    /**
     * Gets the settings model for seeding number.
     *
     * @return the {@link SettingsModelString} for seeding number
     */
    public SettingsModelString getSeedValue() {
        return m_seedingValue;
    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_countMethod.saveSettingsTo(settings);
        m_absoluteCount.saveSettingsTo(settings);
        m_relativeFraction.saveSettingsTo(settings);
        m_samplingMethod.saveSettingsTo(settings);
        m_classColumnName.saveSettingsTo(settings);
        m_useSeed.saveSettingsTo(settings);
        m_seedingValue.saveSettingsTo(settings);
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_countMethod.validateSettings(settings);
        m_absoluteCount.validateSettings(settings);
        m_relativeFraction.validateSettings(settings);
        m_samplingMethod.validateSettings(settings);
        m_classColumnName.validateSettings(settings);
        m_useSeed.validateSettings(settings);
        m_seedingValue.validateSettings(settings);
    }

    @Override
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_countMethod.loadSettingsFrom(settings);
        m_absoluteCount.loadSettingsFrom(settings);
        m_relativeFraction.loadSettingsFrom(settings);
        m_samplingMethod.loadSettingsFrom(settings);
        m_classColumnName.loadSettingsFrom(settings);
        m_useSeed.loadSettingsFrom(settings);
        m_seedingValue.loadSettingsFrom(settings);
    }

}
