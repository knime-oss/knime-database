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
 *   Jul 10, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.utility.tablecreator3;

import static org.knime.database.node.utility.tablecreator.util.DBTableCreatorExistingTableOption.IGNORE;

import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.impl.WebUINodeModel;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.DBTable;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.node.utility.tablecreator.util.DBTableCreatorExistingTableOption;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeSettings.ActionOnTableExists;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeSettings.ColumnsSettings;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeSettings.KeysSettings;
import org.knime.database.port.DBPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DBTableCreate3NodeModel extends WebUINodeModel<DBTableCreate3NodeSettings> {

    /** No column specified error message. */
    public static final String MSG_NO_COLUMN = "At least one column must be defined.";

    /** No table error message. */
    public static final String MSG_EMPTY_TABLE = "Table name is empty.";

    DBTableCreate3NodeModel(final PortsConfiguration configuration) {
        super(configuration.getInputPorts(), configuration.getOutputPorts(), DBTableCreate3NodeSettings.class);
    }

    class ColumnElement {

        ColumnElement(final String name, final DataType type, final SQLType sqlType, final boolean notNull) {
            this.m_columnName = name;
            this.m_type = type;
            this.m_sqlType = sqlType;
            this.m_notNull = notNull;
        }

        String m_columnName;

        boolean m_notNull;

        DataType m_type;

        SQLType m_sqlType;
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs, final DBTableCreate3NodeSettings modelSettings)
        throws InvalidSettingsException {
        final DataTableSpec tableSpec;
        final int dbPortIdx;
        final boolean useDynamic;
        if (inSpecs.length == 1) {
            tableSpec = null;
            dbPortIdx = 0;
            useDynamic = false;
        } else {
            tableSpec = (DataTableSpec)inSpecs[0];
            dbPortIdx = 1;
            useDynamic = true;
        }
        final DBPortObject dbPortObject = DBNodeModelHelper.asDBPortObject(inSpecs[dbPortIdx]);

        final boolean isColumnsEmpty = modelSettings.m_columns.length == 0;

        final DBTable dbTable = new DefaultDBTable(modelSettings.m_tableSelection.m_tableName,
            modelSettings.m_tableSelection.m_schemaName, modelSettings.m_tableSelection.m_catalogName);
        if (StringUtils.isBlank(dbTable.getName())) {
            throw new InvalidSettingsException(MSG_EMPTY_TABLE);
        }

        if (tableSpec == null && useDynamic) {
            throw new InvalidSettingsException("No input table available.");
        }

        if (!useDynamic && isColumnsEmpty) {
            throw new InvalidSettingsException(MSG_NO_COLUMN);
        }

        //Output
        final PortObjectSpec result = new DBSessionPortObjectSpec(dbPortObject);
        if (tableSpec != null) {
            return new PortObjectSpec[]{tableSpec, result};
        }
        return new PortObjectSpec[]{result};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec,
        final DBTableCreate3NodeSettings modelSettings) throws Exception {
        final DataTableSpec tableSpec;
        final int dbPortIdx;
        final boolean useDynamic;
        if (inObjects.length == 1) {
            tableSpec = null;
            dbPortIdx = 0;
            useDynamic = false;
        } else {
            tableSpec = (DataTableSpec)inObjects[0].getSpec();
            dbPortIdx = 1;
            useDynamic = true;
        }

        exec.setMessage("Creating table");
        final DBPortObject dbPortObject = (DBPortObject)inObjects[dbPortIdx];

        final DBSession session = dbPortObject.getDBSession();
        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbPortObject.getDBSession().getDBType());

        final ColumnsSettings[] columnSettings = DBTableCreate3NodeSettings.getColumns(tableSpec, dbPortObject,
            mappingService, useDynamic, modelSettings.m_columns, modelSettings.m_dynamicTypeSettings);
        final DBColumn[] columns = Arrays.stream(columnSettings)
            .map(s -> new DBColumn(s.m_columnName, s.m_columnType, s.m_notNull)).toArray(DBColumn[]::new);
        final KeysSettings[] keySettings = DBTableCreate3NodeSettings.getKeys(useDynamic, modelSettings.m_keys,
            modelSettings.m_dynamicKeysSettings, columnSettings);
        final List<DBUniqueConstraint> keys = new ArrayList<>();

        for (KeysSettings keySetting : keySettings) {
            Set<DBColumn> keyColumns = new HashSet<>();

            for (String columnName : keySetting.m_keyColumn) {
                boolean columnFound = false;

                for (DBColumn column : columns) {
                    if (column.getName().equals(columnName)) {
                        keyColumns.add(column);
                        columnFound = true;
                        break;
                    }
                }

                if (!columnFound) {
                    throw new InvalidSettingsException("Column not found: " + columnName);
                }
            }

            keys.add(new DBUniqueConstraint(keySetting.m_keyName, keyColumns, keySetting.m_primaryKey));
        }
        final DBUniqueConstraint[] uniqueConstraints = keys.toArray(new DBUniqueConstraint[0]);

        final DBTable dbTable = new DefaultDBTable(modelSettings.m_tableSelection.m_tableName,
            modelSettings.m_tableSelection.m_schemaName, modelSettings.m_tableSelection.m_catalogName);

        final DBTableCreatorExistingTableOption ifTableExists =
            getTableExistingOptions(modelSettings.m_actionOnTableExists);

        if (DBTableCreatorExistingTableOption.REPLACE.equals(ifTableExists)) {
            //drop cascade and do not fail if it does not exist
            final DropTableParameters parameters = new DropTableParameters(dbTable, true, false);
            structureManipulator.dropTable(exec, parameters);
        }
        final CreateTableParameters tableParameters = CreateTableParameters.builder(dbTable, columns, uniqueConstraints)
            .withIfNotExists(IGNORE.equals(ifTableExists)).withAdditionalSQLStatement(modelSettings.m_additionalSQL)
            .withTemporary(modelSettings.m_tempTable).build();

        structureManipulator.createTable(exec, tableParameters);
        //Output
        final PortObject result = new DBSessionPortObject(dbPortObject);

        if (inObjects.length == 2) {
            return new PortObject[]{inObjects[0], result};
        }
        return new PortObject[]{result};
    }

    private static DBTableCreatorExistingTableOption getTableExistingOptions(final ActionOnTableExists actionIfExists) {
        return switch (actionIfExists) {
            case FAIL -> DBTableCreatorExistingTableOption.FAIL;
            case IGNORE -> DBTableCreatorExistingTableOption.IGNORE;
            case REPLACE -> DBTableCreatorExistingTableOption.REPLACE;
        };
    }
}
