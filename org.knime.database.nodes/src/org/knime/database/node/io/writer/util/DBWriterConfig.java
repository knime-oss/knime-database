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
package org.knime.database.node.io.writer.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.config.Config;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelIntegerBounded;
import org.knime.database.api.DBSession;
import org.knime.database.metadata.dialog.SettingsModelDBMetadata;
import org.knime.database.types.KNIME2DBTypeConverterFactory;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Mor_Kalla
 */
public class DBWriterConfig implements Cloneable {

    private final static String ELEMENTS_KEY = "DBReaderRowElements";

    private List<DBWriterTableRow> m_rows = new ArrayList<>();

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBWriterConfig.class);

    private static final int LIMIT_OF_COLUMNS_IN_UI_WARNING = 5;

    private static final int NUMBER_OF_COLUMNS_IN_UI_WARNING = 3;

    private final SettingsModelDBMetadata m_tableSelectorModel = new SettingsModelDBMetadata("dbTable");

    private final SettingsModelIntegerBounded m_batchSizeModel =
        new SettingsModelIntegerBounded("batchSize", 3, 1, Integer.MAX_VALUE);

    private final SettingsModelBoolean m_failOnErrorModel = new SettingsModelBoolean("failOnError", true);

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
     * @return the rows
     */
    public List<DBWriterTableRow> getRows() {
        return m_rows;
    }

    /**
     * @return if the rows are empty
     */
    public boolean isEmpty() {
        return m_rows.isEmpty();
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
        final NodeSettingsWO root = settings.addNodeSettings(ELEMENTS_KEY);
        int idx = 0;
        for (DBWriterTableRow elem : m_rows) {
            final NodeSettingsWO cfg = root.addNodeSettings("DBReaderRow" + "_" + idx++);
            elem.saveSettingsTo(cfg);
        }

        m_tableSelectorModel.saveSettingsTo(settings);
        m_batchSizeModel.saveSettingsTo(settings);
        m_failOnErrorModel.saveSettingsTo(settings);
    }

    /**
     * @param settings
     * @throws InvalidSettingsException
     */
    public void loadValidatedSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        if (settings == null) {
            throw new IllegalArgumentException("settings must not be null");
        }

        m_tableSelectorModel.loadSettingsFrom(settings);
        m_batchSizeModel.loadSettingsFrom(settings);
        m_failOnErrorModel.loadSettingsFrom(settings);

        m_rows.clear();
        final NodeSettingsRO root = settings.getNodeSettings(ELEMENTS_KEY);
        for (String settingsKey : root.keySet()) {
            final NodeSettingsRO cfg = root.getNodeSettings(settingsKey);
            String name = cfg.getString(DBWriterTableModel.COLUMN_NAME);

            Config knimeTypeCfg = cfg.getConfig(DBWriterTableModel.COLUMN_KNIME_TYPE);
            DataType sqlType = DataType.load(knimeTypeCfg);

            String sqlConverterId = cfg.getString(DBWriterTableModel.COLUMN_SQL_TYPE);

            final DBWriterTableRow elem = new DBWriterTableRow(name, sqlType, sqlConverterId);
            m_rows.add(elem);
        }
    }

    /**
     * @param settings
     * @param tableSpec
     * @param spec - input spec
     */
    @SuppressWarnings("javadoc")
    public void loadValidatedSettingsForDialog(final NodeSettingsRO settings, final DataTableSpec tableSpec, final DBSession session)
        throws NotConfigurableException {
        if (settings == null) {
            throw new IllegalArgumentException("settings must not be null");
        }

        DBTypeConverterRegistry typeConverterRegistry = session.getTypeConverterRegistry();
        try {
            loadValidatedSettings(settings);
            validateLoadedData(tableSpec, typeConverterRegistry);
        } catch (InvalidSettingsException e) {

        }

        if (m_rows.isEmpty()) {
            loadData(tableSpec, typeConverterRegistry);
        }

    }

    /**
     * @param tableSpec
     * @param typeConverterRegistry - type converter registry from {@link DBSession}
     */
    public void loadData(final DataTableSpec tableSpec, final DBTypeConverterRegistry typeConverterRegistry) {

        final List<DBWriterTableRow> elements = new ArrayList<>();

        for (DataColumnSpec columnSpec :  tableSpec) {
            final String name = columnSpec.getName();
            final DataType dataType = columnSpec.getType();
            final String defaultConverterId = typeConverterRegistry.getKnime2DBDefaultConverter(dataType).getID();
            elements.add(new DBWriterTableRow(name, dataType, defaultConverterId));
        }

        m_rows = elements;
    }

    /**
     * @param tableSpec - data object from input spec
     * @param typeConverterRegistry - type converter registry from {@link DBSession}
     * @return the warning message if any changes happen with columns
     * @throws InvalidSettingsException
     */
    public Optional<String> validateLoadedData(final DataTableSpec tableSpec,
        final DBTypeConverterRegistry typeConverterRegistry) throws InvalidSettingsException {

        List<String> columnsChanged = new ArrayList<>();

        if (!m_rows.isEmpty()) {

            final List<DBWriterTableRow> elements = new ArrayList<>();

            for (DataColumnSpec columnSpec :  tableSpec) {
                final DataType dataType = columnSpec.getType();

                DBWriterTableRow tableRow = new DBWriterTableRow(columnSpec.getName(), dataType, null);

                if (m_rows.contains(tableRow)) {
                    tableRow = m_rows.get(m_rows.indexOf(tableRow));

                    Optional<KNIME2DBTypeConverterFactory> converter =
                            typeConverterRegistry.getKNIME2DBConverter(tableRow.getSQLTypeConverterId());
                        if (!converter.isPresent()) {
                        resetConverterIdForTableRow(tableRow);
                    }
                }

                if (isDefaultConverterNeeded(tableRow)) {
                    columnsChanged.add(tableRow.getName());
                    String defaultConverterId = typeConverterRegistry.getKnime2DBDefaultConverter(dataType).getID();
                    tableRow.setSQLTypeConverterId(defaultConverterId);
                }
                elements.add(tableRow);
            }

            List<String> removedColumns = createWarningMessageForDeletedRows(elements);
            columnsChanged.addAll(removedColumns);

            m_rows = elements;
        }

        String warningMessage = null;

        if (!columnsChanged.isEmpty()) {
            warningMessage = getWarningMessage(columnsChanged);
            LOGGER.debug(warningMessage);
            if (columnsChanged.size() > LIMIT_OF_COLUMNS_IN_UI_WARNING) {
                warningMessage = getWarningMessageForUI(columnsChanged, NUMBER_OF_COLUMNS_IN_UI_WARNING);
            }
        }

        return Optional.ofNullable(warningMessage);
    }

    private void resetConverterIdForTableRow(final DBWriterTableRow tableRow) {
        tableRow.setSQLTypeConverterId(null);
    }

    private boolean isDefaultConverterNeeded(final DBWriterTableRow tableRow) {
        return tableRow.getSQLTypeConverterId() == null;
    }

    private List<String> createWarningMessageForDeletedRows(final List<DBWriterTableRow> elements) {
        List<String> removedColumns = new ArrayList<>();
        for (DBWriterTableRow tableRow : m_rows) {
            if (!elements.contains(tableRow)) {
                removedColumns.add(tableRow.getName());
            }
        }
        return removedColumns;
    }

    private String getWarningMessage(final List<String> columnsChanged) {
        String columnsChangedString = columnsChanged.stream().collect(Collectors.joining(", "));
        return "The following columns changed: " + columnsChangedString;
    }

    private String getWarningMessageForUI(final List<String> columnsChanged, final int limitToShow) {
        String columnsChangedString = columnsChanged.stream().limit(limitToShow).collect(Collectors.joining(", "));
        return "The following columns changed: " + columnsChangedString + ", .... See logs for more.";
    }

}
