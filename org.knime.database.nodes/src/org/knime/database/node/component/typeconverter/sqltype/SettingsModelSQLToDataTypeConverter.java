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
 *   Dec 11, 2017 (Viktor_Buria): created
 */
package org.knime.database.node.component.typeconverter.sqltype;

import static org.knime.database.node.util.PortSpecHelper.isClassNotEqual;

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
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.datatype.converter.registry.impl.DefaultDBTypeConverterRegistry;
import org.knime.database.model.DBColumn;
import org.knime.database.node.component.typeconverter.SettingsModelTypeConverter;
import org.knime.database.node.component.typeconverter.TypeConverterTableModel;
import org.knime.database.node.component.typeconverter.TypeConverterTableRow;
import org.knime.database.node.component.typeconverter.domain.SQLTypeUI;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 *
 * @author Viktor Buria, KNIME
 */
public class SettingsModelSQLToDataTypeConverter extends SettingsModelTypeConverter<SQLType> implements Cloneable {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(SettingsModelSQLToDataTypeConverter.class);

    private static final int LIMIT_OF_COLUMNS_IN_UI_WARNING = 5;

    private static final int NUMBER_OF_COLUMNS_IN_UI_WARNING = 3;

    /**
     * @return the clone object of DBReaderConfig
     * @throws InvalidSettingsException
     */
    public SettingsModelSQLToDataTypeConverter cloneObject() throws InvalidSettingsException {
        try {
            return (SettingsModelSQLToDataTypeConverter)super.clone();
        } catch (CloneNotSupportedException e) {
            LOGGER.debug("Problem while cloning SettingsModelSQLToDataTypeConverter object.", e);
            throw new InvalidSettingsException("Something went wrong. Please check the logs.");
        }
    }

    /**
     * @param config
     */
    public SettingsModelSQLToDataTypeConverter(final String config) {
        super(config,
            new TypeConverterTableModel<>(new String[]{"Database Column Name", "Database Type", "KNIME Type"}));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveTableRowTo(final TypeConverterTableRow<SQLType> tableRow, final NodeSettingsWO settings) {
        settings.addString(KEY_NAME, tableRow.getName());
        settings.addString(KEY_TYPE, tableRow.getType().getRawValue().getName());
        settings.addString(KEY_TYPE_CONVERT_ID, tableRow.getTypeConverterId());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected TypeConverterTableRow<SQLType> loadTableRowFrom(final NodeSettingsRO settings)
        throws InvalidSettingsException {
        return new TypeConverterTableRow<>(settings.getString(KEY_NAME),
            new SQLTypeUI(JDBCType.valueOf(settings.getString(KEY_TYPE))), settings.getString(KEY_TYPE_CONVERT_ID));
    }

    @Override
    protected TypeConverterTableRow<SQLType> createTableRow(final String name, final SQLType type,
        final String typeConverterId) {
        return new TypeConverterTableRow<>(name, new SQLTypeUI(type), typeConverterId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @SuppressWarnings("unchecked")
    public SettingsModelSQLToDataTypeConverter createClone() {
        return new SettingsModelSQLToDataTypeConverter(getConfigName());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void loadSettingsForDialog(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        if (settings == null) {
            throw new IllegalArgumentException("settings must not be null");
        }
        if (isClassNotEqual(specs[0], DBDataPortObjectSpec.class)) {
            throw new NotConfigurableException("Wrong input port specifications");
        }

        final DBDataPortObjectSpec dataPortSpec = ((DBDataPortObjectSpec)specs[0]);
        final DBTypeConverterRegistry typeConverterRegistry = DefaultDBTypeConverterRegistry.getInstance();
        final DBDataObject dbDataObject = dataPortSpec.getData();
        try {
            loadSettingsForModel(settings);
            validateLoadedData(dbDataObject, typeConverterRegistry);
        } catch (InvalidSettingsException e) {
            //TODO: How to handle?
        }

        if (getRows().isEmpty()) {
            loadData(dbDataObject, typeConverterRegistry);
        }

        getTableModel().updateRows(getRows());
    }

    /**
     * @param dbDataObject
     * @param typeConverterRegistry - type converter registry from {@link DBSession}
     */
    public void loadData(final DBDataObject dbDataObject, final DBTypeConverterRegistry typeConverterRegistry) {

        final List<TypeConverterTableRow<SQLType>> elements = new ArrayList<>();
        final DBColumn[] dbColumns = dbDataObject.getDBTableSpec().getColumns();

        for (DBColumn column : dbColumns) {
            final String name = column.getName();
            final SQLType sqlType = column.getColumnType();
            final String defaultConverterId = typeConverterRegistry.getDB2KnimeDefaultConverter(sqlType).getID();
            elements.add(createTableRow(name, sqlType, defaultConverterId));
        }

        setRows(elements);
    }

    /**
     * @param dbDataObject - data object from input spec
     * @param dbTypeConverterRegistry - type converter registry from {@link DBSession}
     * @return the warning message if any changes happen with columns
     * @throws InvalidSettingsException
     */
    public Optional<String> validateLoadedData(final DBDataObject dbDataObject,
        final DBTypeConverterRegistry dbTypeConverterRegistry) throws InvalidSettingsException {

        final List<String> columnsChanged = new ArrayList<>();

        if (!getRows().isEmpty()) {

            final List<TypeConverterTableRow<SQLType>> elements = new ArrayList<>();
            final DBColumn[] dbColumns = dbDataObject.getDBTableSpec().getColumns();

            for (DBColumn column : dbColumns) {
                final SQLType sqlType = column.getColumnType();
                TypeConverterTableRow<SQLType> tableRow = createTableRow(column.getName(), sqlType, null);

                if (getRows().contains(tableRow)) {
                    tableRow = getRows().get(getRows().indexOf(tableRow));

                    final Optional<DB2KNIMETypeConverterFactory> converter =
                        dbTypeConverterRegistry.getDB2KNIMEConverter(tableRow.getTypeConverterId());
                    if (!converter.isPresent()) {
                        resetConverterIdForTableRow(tableRow);
                    }
                }

                if (isDefaultConverterNeeded(tableRow)) {
                    columnsChanged.add(tableRow.getName());
                    final String defaultConverterId =
                        dbTypeConverterRegistry.getDB2KnimeDefaultConverter(sqlType).getID();
                    tableRow.setTypeConverterId(defaultConverterId);
                }
                elements.add(tableRow);
            }

            final List<String> removedColumns = createWarningMessageForDeletedRows(elements);
            columnsChanged.addAll(removedColumns);

            setRows(elements);
        }

        final String warningMessage = checkWarningMessages(columnsChanged);

        return Optional.ofNullable(warningMessage);
    }

    private void resetConverterIdForTableRow(final TypeConverterTableRow<SQLType> tableRow) {
        tableRow.setTypeConverterId(null);
    }

    private boolean isDefaultConverterNeeded(final TypeConverterTableRow<SQLType> tableRow) {
        return tableRow.getTypeConverterId() == null;
    }

    private List<String> createWarningMessageForDeletedRows(final List<TypeConverterTableRow<SQLType>> elements) {
        final List<String> removedColumns = new ArrayList<>();
        for (TypeConverterTableRow<SQLType> tableRow : getRows()) {
            if (!elements.contains(tableRow)) {
                removedColumns.add(tableRow.getName());
            }
        }
        return removedColumns;
    }

    private String checkWarningMessages(final List<String> columnsChanged) {
        String warningMessage = null;

        if (!columnsChanged.isEmpty()) {
            warningMessage = getWarningMessage(columnsChanged);
            LOGGER.debug(warningMessage);
            if (columnsChanged.size() > LIMIT_OF_COLUMNS_IN_UI_WARNING) {
                warningMessage = getWarningMessageForUI(columnsChanged, NUMBER_OF_COLUMNS_IN_UI_WARNING);
            }
        }
        return warningMessage;
    }

    private String getWarningMessage(final List<String> columnsChanged) {
        final String columnsChangedString = columnsChanged.stream().collect(Collectors.joining(", "));
        return "The following columns changed: " + columnsChangedString;
    }

    private String getWarningMessageForUI(final List<String> columnsChanged, final int limitToShow) {
        final String columnsChangedString =
            columnsChanged.stream().limit(limitToShow).collect(Collectors.joining(", "));
        return "The following columns changed: " + columnsChangedString + ", .... See logs for more.";
    }

}
