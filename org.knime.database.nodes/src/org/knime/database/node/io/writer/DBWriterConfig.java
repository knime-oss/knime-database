/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   2017. nov. 20. (Mor_Kalla): created
 */
package org.knime.database.node.io.writer;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelIntegerBounded;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.metadata.dialog.SettingsModelDBMetadata;
import org.knime.database.node.io.writer.util.DataTypeConverterSettingsModel;

/**
 *
 * @author Mor_Kalla
 */
public class DBWriterConfig implements Cloneable {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBWriterConfig.class);

    private final SettingsModelDBMetadata m_tableSelectorModel = new SettingsModelDBMetadata("dbTable");

    private final SettingsModelIntegerBounded m_batchSizeModel =
        new SettingsModelIntegerBounded("batchSize", 3, 1, Integer.MAX_VALUE);

    private final SettingsModelBoolean m_failOnErrorModel = new SettingsModelBoolean("failOnError", true);

    private final DataTypeConverterSettingsModel m_typeConverterSettingsModel =
        new DataTypeConverterSettingsModel("DBReaderRowElements");

    /**
     * @return the TableSelector component model
     */
    public SettingsModelDBMetadata getTableSelector() {
        return m_tableSelectorModel;
    }

    /**
     * @return the BatchSize component model
     */
    public SettingsModelIntegerBounded getBatchSize() {
        return m_batchSizeModel;
    }

    /**
     * @return the FailOnError component model
     */
    public SettingsModelBoolean getFailOnError() {
        return m_failOnErrorModel;
    }

    /**
     * @return the TypeSelector component model
     */
    public DataTypeConverterSettingsModel getTypeSelector() {
        return m_typeConverterSettingsModel;
    }

    /**
     * @return the clone object of DBReaderConfig
     * @throws InvalidSettingsException
     */
    public DBWriterConfig cloneObject() throws InvalidSettingsException {
        try {
            return (DBWriterConfig)super.clone();
        } catch (CloneNotSupportedException e) {
            LOGGER.debug("Problem while cloning DBReaderConfig object.", e);
            throw new InvalidSettingsException("Something went wrong. Please check the logs.");
        }
    }

    /**
     * @param settings
     */
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_tableSelectorModel.saveSettingsTo(settings);
        m_batchSizeModel.saveSettingsTo(settings);
        m_failOnErrorModel.saveSettingsTo(settings);
        m_typeConverterSettingsModel.saveSettingsTo(settings);
    }

    /**
     * @param settings
     * @throws InvalidSettingsException
     */
    public void loadSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_tableSelectorModel.loadSettingsFrom(settings);
        m_batchSizeModel.loadSettingsFrom(settings);
        m_failOnErrorModel.loadSettingsFrom(settings);
        m_typeConverterSettingsModel.loadSettingsFrom(settings);
    }

    /**
     * @param settings
     * @param specs
     * @throws NotConfigurableException
     */
    public void loadSettingsForDialog(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        try {
            m_tableSelectorModel.loadSettingsFrom(settings);
            m_batchSizeModel.loadSettingsFrom(settings);
            m_failOnErrorModel.loadSettingsFrom(settings);
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException("Invalide settings", e);
        }
        m_typeConverterSettingsModel.loadSettingsForDialog(settings, specs);
    }

}
