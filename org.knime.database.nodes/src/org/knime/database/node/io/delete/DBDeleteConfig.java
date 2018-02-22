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
 *   2018. febr. 13. (Mor_Kalla): created
 */
package org.knime.database.node.io.delete;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelIntegerBounded;
import org.knime.core.node.util.filter.column.DataColumnSpecFilterConfiguration;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.database.node.component.typeconverter.datatype.SettingsModelDataToSQLTypeConverter;

/**
 *
 * @author Mor_Kalla
 */
public class DBDeleteConfig {

    private final SettingsModelDBMetadata m_tableSelectorModel = new SettingsModelDBMetadata("dbTable");

    private final DataColumnSpecFilterConfiguration m_whereColumns =
        new DataColumnSpecFilterConfiguration("whereColumns");

    private final SettingsModelIntegerBounded m_batchSizeModel =
        new SettingsModelIntegerBounded("batchSize", 100, 1, Integer.MAX_VALUE);

    private final SettingsModelBoolean m_failOnErrorModel = new SettingsModelBoolean("failOnError", true);

    private final SettingsModelBoolean m_showStatusModel = new SettingsModelBoolean("showStatus", true);

    private final SettingsModelDataToSQLTypeConverter m_typeConverterModel =
        new SettingsModelDataToSQLTypeConverter("converterElements");

    /**
     * @return the tableSelectorModel
     */
    public SettingsModelDBMetadata getTableSelector() {
        return m_tableSelectorModel;
    }

    /**
     * @return the whereColumns
     */
    public DataColumnSpecFilterConfiguration getWhereColumns() {
        return m_whereColumns;
    }

    /**
     * @return the batchSizeModel
     */
    public SettingsModelIntegerBounded getBatchSize() {
        return m_batchSizeModel;
    }

    /**
     * @return the failOnErrorModel
     */
    public SettingsModelBoolean getFailOnError() {
        return m_failOnErrorModel;
    }

    /**
     * @return the showStatusModel
     */
    public SettingsModelBoolean getShowStatus() {
        return m_showStatusModel;
    }

    /**
     * @return the typeConverterModel
     */
    public SettingsModelDataToSQLTypeConverter getTypeConverter() {
        return m_typeConverterModel;
    }

    /**
     * @param settings {@link NodeSettingsWO} to save into.
     */
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_tableSelectorModel.saveSettingsTo(settings);
        if (m_whereColumns != null) {
            m_whereColumns.saveConfiguration(settings);
        }
        m_failOnErrorModel.saveSettingsTo(settings);
        m_batchSizeModel.saveSettingsTo(settings);
        m_showStatusModel.saveSettingsTo(settings);
        m_typeConverterModel.saveSettingsTo(settings);
    }

    /**
     * Validate settings before a loading.
     *
     * @param settings the {@link NodeSettingsRO} to validate.
     * @throws InvalidSettingsException
     */
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_tableSelectorModel.validateSettings(settings);

        final SettingsModelDBMetadata tableSelectorClone = m_tableSelectorModel.createCloneWithValidatedValue(settings);
        final String table = tableSelectorClone.getTable();
        if (StringUtils.isBlank(table)) {
            throw new InvalidSettingsException("Configure node and enter a valid table name.");
        }

        final int batchSize = m_batchSizeModel.getIntValue();
        if (batchSize <= 0) {
            throw new InvalidSettingsException("Batch size must be greater than 0, is " + batchSize);
        }
    }

    /**
     * @param settings the {@link NodeSettingsRO} to load from.
     * @throws InvalidSettingsException
     */
    public void loadSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_tableSelectorModel.loadSettingsFrom(settings);
        m_whereColumns.loadConfigurationInModel(settings);
        m_batchSizeModel.loadSettingsFrom(settings);
        m_failOnErrorModel.loadSettingsFrom(settings);
        m_showStatusModel.loadSettingsFrom(settings);
        m_typeConverterModel.loadSettingsFrom(settings);
    }

}
