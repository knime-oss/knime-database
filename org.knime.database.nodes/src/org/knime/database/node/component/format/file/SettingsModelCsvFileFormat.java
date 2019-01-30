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
package org.knime.database.node.component.format.file;

import org.knime.base.node.io.csvwriter.FileWriterSettings;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;

/**
 * The settings model of the CSV file format specification component.
 *
 * @author Noemi Balassa
 */
public class SettingsModelCsvFileFormat extends SettingsModel {

    private final String m_configName;

    private FileWriterSettings m_fileWriterSettings = new FileWriterSettings();

    /**
     * Constructs a {@link SettingsModelCsvFileFormat} object.
     *
     * @param configName the key of the configuration element containing the data of the settings model.
     */
    public SettingsModelCsvFileFormat(final String configName) {
        m_configName = configName;
    }

    /**
     * Gets the file writer settings wrapped into this settings model.
     * <p>
     * The returned object is to be used for updating the values to be saved, but the {@link FileWriterSettings}
     * instance itself must not be stored elsewhere, because it may be replaced as a result of the value loading
     * process. Call this method each time you require the file writer settings.
     * </p>
     *
     * @return a {@link FileWriterSettings} object.
     */
    public FileWriterSettings getFileWriterSettings() {
        return m_fileWriterSettings;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " ('" + m_configName + "')";
    }

    @SuppressWarnings("unchecked")
    @Override
    protected SettingsModelCsvFileFormat createClone() {
        return new SettingsModelCsvFileFormat(m_configName);
    }

    @Override
    protected String getConfigName() {
        return m_configName;
    }

    @Override
    protected String getModelTypeID() {
        return "SMID_csvfileformat";
    }

    @Override
    protected void loadSettingsForDialog(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        // Does not prevent the dialog from opening if the configuration is missing.
        if (settings.containsKey(m_configName)) {
            try {
                loadSettingsForModel(settings);
            } catch (final InvalidSettingsException exception) {
                throw new NotConfigurableException(exception.getMessage(), exception);
            }
        }
    }

    @Override
    protected void loadSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        final NodeSettingsRO fileFormatSettings = settings.getNodeSettings(m_configName);
        m_fileWriterSettings = new FileWriterSettings(fileFormatSettings);
    }

    @Override
    protected void saveSettingsForDialog(final NodeSettingsWO settings) throws InvalidSettingsException {
        saveSettingsForModel(settings);
    }

    @Override
    protected void saveSettingsForModel(final NodeSettingsWO settings) {
        final NodeSettingsWO fileFormatSettings = settings.addNodeSettings(m_configName);
        m_fileWriterSettings.saveSettingsTo(fileFormatSettings);
    }

    @SuppressWarnings("unused")
    @Override
    protected void validateSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        new FileWriterSettings(settings.getNodeSettings(m_configName));
    }

}
