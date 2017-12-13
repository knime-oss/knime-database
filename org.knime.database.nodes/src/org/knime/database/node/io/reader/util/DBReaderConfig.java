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
package org.knime.database.node.io.reader.util;

import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.DBSession;
import org.knime.database.metadata.model.DBColumn;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Mor_Kalla
 */
@Deprecated
public class DBReaderConfig implements Cloneable {

    private final static String ELEMENTS_KEY = "DBReaderRowElements";

    private List<DBReaderTableRow> m_rows = new ArrayList<>();

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBReaderConfig.class);

    private static final int LIMIT_OF_COLUMNS_IN_UI_WARNING = 5;

    private static final int NUMBER_OF_COLUMNS_IN_UI_WARNING = 3;

    /**
     * @return the rows
     */
    public List<DBReaderTableRow> getRows() {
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
    public DBReaderConfig cloneObject() throws InvalidSettingsException {
        try {
            return (DBReaderConfig)super.clone();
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
        for (DBReaderTableRow elem : m_rows) {
            final NodeSettingsWO cfg = root.addNodeSettings("DBReaderRow" + "_" + idx++);
            elem.saveSettingsTo(cfg);
        }
    }

    /**
     * @param settings
     * @throws InvalidSettingsException
     */
    public void loadValidatedSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        if (settings == null) {
            throw new IllegalArgumentException("settings must not be null");
        }

        m_rows.clear();
        final NodeSettingsRO root = settings.getNodeSettings(ELEMENTS_KEY);
        for (String settingsKey : root.keySet()) {
            final NodeSettingsRO cfg = root.getNodeSettings(settingsKey);
            String name = cfg.getString(DBReaderTableModel.COLUMN_NAME);
            String sqlTypeString = cfg.getString(DBReaderTableModel.COLUMN_SQL_TYPE);
            SQLType sqlType = JDBCType.valueOf(sqlTypeString);
            String knimeConverterId = cfg.getString(DBReaderTableModel.COLUMN_KNIME_TYPE);
            final DBReaderTableRow elem = new DBReaderTableRow(name, sqlType, knimeConverterId);
            m_rows.add(elem);
        }
    }

    /**
     * @param settings
     * @param spec -  input spec
     */
    public void loadValidatedSettingsForDialog(final NodeSettingsRO settings, final DBDataPortObjectSpec spec) {
        if (settings == null) {
            throw new IllegalArgumentException("settings must not be null");
        }

        DBDataObject dbDataObject = spec.getData();
        DBTypeConverterRegistry dbTypeConverterRegistry = spec.getDBSession().getTypeConverterRegistry();

        try {
            loadValidatedSettings(settings);
            validateLoadedData(dbDataObject, dbTypeConverterRegistry);
        } catch (InvalidSettingsException e) {

        }

        if (m_rows.isEmpty()) {
            loadData(dbDataObject, dbTypeConverterRegistry);
        }

    }

    /**
     * @param dbDataObject
     * @param dbTypeConverterRegistry - type converter registry from {@link DBSession}
     */
    public void loadData(final DBDataObject dbDataObject, final DBTypeConverterRegistry dbTypeConverterRegistry) {

        List<DBReaderTableRow> elements = new ArrayList<>();
        DBColumn[] dbColumns = dbDataObject.getDBTableSpec().getColumns();

        for (int i = 0; i < dbColumns.length; i++) {
            String name = dbColumns[i].getName();
            SQLType sqlType = dbColumns[i].getColumnType();
            String defaultConverterId = dbTypeConverterRegistry.getDB2KnimeDefaultConverter(sqlType).getID();
            DBReaderTableRow element = new DBReaderTableRow(name, sqlType, defaultConverterId);
            elements.add(element);
        }

        m_rows = elements;
    }

    /**
     * @param dbDataObject - data object from input spec
     * @param dbTypeConverterRegistry - type converter registry from {@link DBSession}
     * @return the warning message if any changes happen with columns
     * @throws InvalidSettingsException
     */
    public Optional<String> validateLoadedData(final DBDataObject dbDataObject,
        final DBTypeConverterRegistry dbTypeConverterRegistry) throws InvalidSettingsException {

        List<String> columnsChanged = new ArrayList<>();

        if (!m_rows.isEmpty()) {

            List<DBReaderTableRow> elements = new ArrayList<>();
            DBColumn[] columns = dbDataObject.getDBTableSpec().getColumns();

            for (int i = 0; i < columns.length; i++) {
                DBColumn column = columns[i];
                SQLType sqlType = column.getColumnType();
                DBReaderTableRow tableRow = new DBReaderTableRow(column.getName(), sqlType, null);

                if (m_rows.contains(tableRow)) {
                    tableRow = m_rows.get(m_rows.indexOf(tableRow));

                    Optional<DB2KNIMETypeConverterFactory> converter =
                        dbTypeConverterRegistry.getDB2KNIMEConverter(tableRow.getKnimeTypeConverterId());
                    if (!converter.isPresent()) {
                        deleteStoredConverterIdFromTableRow(tableRow);
                    }
                }

                if (isDefaultConverterNeeded(tableRow)) {
                    columnsChanged.add(tableRow.getName());
                    String defaultConverterId = dbTypeConverterRegistry.getDB2KnimeDefaultConverter(sqlType).getID();
                    tableRow.setKnimeTypeConverterId(defaultConverterId);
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

    private void deleteStoredConverterIdFromTableRow(final DBReaderTableRow tableRow) {
        tableRow.setKnimeTypeConverterId(null);
    }

    private boolean isDefaultConverterNeeded(final DBReaderTableRow tableRow) {
        return tableRow.getKnimeTypeConverterId() == null;
    }

    private List<String> createWarningMessageForDeletedRows(final List<DBReaderTableRow> elements) {
        List<String> removedColumns = new ArrayList<>();
        for (DBReaderTableRow tableRow : m_rows) {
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
