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

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeModel;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.node.utility.tablecreator3.BaseColumnsParameters.ColumnsParameters;
import org.knime.database.node.utility.tablecreator3.BaseKeysParameters.KeysParameters;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeParameters.ActionOnTableExists;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings({"restriction", "deprecation"})
public class DBTableCreate3NodeModel extends WebUINodeModel<DBTableCreate3NodeParameters> {

    private static final String KEY_NAME_IS_USED_MORE_THAN_ONCE = "Key name '%s' is used more than once.";

    /** No column specified error message. */
    public static final String MSG_NO_COLUMN = "At least one column must be defined.";

    /** No table error message. */
    public static final String MSG_EMPTY_TABLE = "Table name is empty.";

    private final boolean m_returnData;

    private DBTableCreate3Configuration m_config = null;

    DBTableCreate3NodeModel(final PortsConfiguration configuration) {
        super(configuration.getInputPorts(), configuration.getOutputPorts(), DBTableCreate3NodeParameters.class);

        // Determine if we should return DB data based on output port configuration
        final PortType[] outputPortTypes = configuration.getOutputPorts();
        final PortType dbOutputType;
        if (outputPortTypes.length == 1) {
            dbOutputType = outputPortTypes[0];
        } else {
            dbOutputType = outputPortTypes[1];
        }
        m_returnData = DBDataPortObject.TYPE.equals(dbOutputType);
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs,
        final DBTableCreate3NodeParameters modelSettings) throws InvalidSettingsException {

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
        final var dbPortObject = DBNodeModelHelper.asDBPortObject(inSpecs[dbPortIdx]);

        final var mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbPortObject.getDBSession().getDBType());

        m_config = new DBTableCreate3Configuration(tableSpec, dbPortObject, mappingService, useDynamic,
            modelSettings.m_columns, modelSettings.m_dynamicTypeParameters, modelSettings.m_keys,
            modelSettings.m_dynamicKeysParameters);
        validateColumnsAndKeys(m_config.getColumns(), m_config.getKeys());

        //Output
        final PortObjectSpec result = m_returnData ? null : new DBSessionPortObjectSpec(dbPortObject);
        if (tableSpec != null) {
            return new PortObjectSpec[]{tableSpec, result};
        }
        return new PortObjectSpec[]{result};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec,
        final DBTableCreate3NodeParameters modelSettings) throws Exception {
        final int dbPortIdx = inObjects.length - 1;
        exec.setMessage("Creating table");
        final var dbPortObject = (DBPortObject)inObjects[dbPortIdx];

        final var session = dbPortObject.getDBSession();
        final var structureManipulator = session.getAgent(DBStructureManipulator.class);

        final var columns =
            Arrays.stream(m_config.getColumns()).map(DBTableCreate3NodeModel::toDBColumn).toArray(DBColumn[]::new);
        final var uniqueConstraints =
            Arrays.stream(m_config.getKeys()).map(getToDBKeyFunction(columns)).toArray(DBUniqueConstraint[]::new);

        final var dbTable = new DefaultDBTable(modelSettings.m_tableSelection.getTableName(),
            modelSettings.m_tableSelection.getSchemaName(), modelSettings.m_tableSelection.getCatalogName());

        if (ActionOnTableExists.REPLACE == modelSettings.m_actionOnTableExists) {
            //drop cascade and do not fail if it does not exist
            final DropTableParameters parameters = new DropTableParameters(dbTable, true, false);
            structureManipulator.dropTable(exec, parameters);
        }
        final var tableParameters = CreateTableParameters.builder(dbTable, columns, uniqueConstraints)
            .withIfNotExists(ActionOnTableExists.IGNORE == modelSettings.m_actionOnTableExists)
            .withAdditionalSQLStatement(modelSettings.m_additionalSQL).withTemporary(modelSettings.m_tempTable).build();

        structureManipulator.createTable(exec, tableParameters);
        //Output
        final PortObject result = m_returnData ? new DBDataPortObject(dbPortObject,
            session.getAgent(DBMetadataReader.class).getDBDataObject(exec, dbTable,
                dbPortObject.getExternalToKnimeTypeMapping().resolve(
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType()),
                    DataTypeMappingDirection.EXTERNAL_TO_KNIME)))
            : new DBSessionPortObject(dbPortObject);

        if (inObjects.length == 2) {
            return new PortObject[]{inObjects[0], result};
        }
        return new PortObject[]{result};
    }

    private static Function<KeysParameters, DBUniqueConstraint> getToDBKeyFunction(final DBColumn[] columns)
        throws InvalidSettingsException {
        return params -> {
            final var keyColumnNames = Arrays.stream(params.m_keyColumn).collect(Collectors.toSet());
            final var keyColumns =
                Arrays.stream(columns).filter(c -> keyColumnNames.contains(c.getName())).collect(Collectors.toSet());
            return new DBUniqueConstraint(params.m_keyName, keyColumns, params.m_primaryKey);
        };

    }

    private static DBColumn toDBColumn(final ColumnsParameters params) {
        return new DBColumn(params.m_columnName, params.m_columnType, params.m_notNull);
    }

    @Override
    protected void validateSettings(final DBTableCreate3NodeParameters settings) throws InvalidSettingsException {
        settings.m_tableSelection.validateSchemaAndTable();
    }

    private static void validateColumnsAndKeys(final ColumnsParameters[] columns, final KeysParameters[] keys)
        throws InvalidSettingsException {
        final var columnNames = Arrays.stream(columns).map(c -> c.m_columnName).toList();
        if (columnNames.isEmpty()) {
            throw new InvalidSettingsException(MSG_NO_COLUMN);
        }
        final var firstDuplicatedColumnName = findFirstDuplicate(columnNames);
        if (firstDuplicatedColumnName.isPresent()) {
            throw new InvalidSettingsException(
                String.format("Column name '%s' is used more than once.", firstDuplicatedColumnName.get()));
        }
        final var firstDuplicatedKeyName = findFirstDuplicate(Arrays.stream(keys).map(k -> k.m_keyName).toList());
        if (firstDuplicatedKeyName.isPresent()) {
            throw new InvalidSettingsException(
                String.format(KEY_NAME_IS_USED_MORE_THAN_ONCE, firstDuplicatedKeyName.get()));
        }
        for (var key : keys) {
            if (key.m_keyColumn.length == 0) {
                throw new InvalidSettingsException(
                    String.format("At least one key column must be defined for key '%s'.", key.m_keyName));
            }
            for (var col : key.m_keyColumn) {
                if (!columnNames.contains(col)) {
                    throw new InvalidSettingsException(String.format(
                        "Key column '%s' for key '%s' is not contained in the defined columns.", col, key.m_keyName));
                }
            }
        }
    }

    private static Optional<String> findFirstDuplicate(final List<String> strings) {
        final Set<String> seen = new HashSet<>();
        for (var val : strings) {
            if (!seen.add(val)) {
                return Optional.of(val);
            }
        }
        return Optional.empty();
    }

}
