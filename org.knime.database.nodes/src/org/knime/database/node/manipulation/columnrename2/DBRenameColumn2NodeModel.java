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
 *   Apr 8, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.manipulation.columnrename2;

import java.sql.SQLType;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.util.CheckUtils;
import org.knime.core.node.util.ConvenienceMethods;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeModel;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.columnrename.DBColumnRename;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.manipulation.columnrename2.DBRenameColumn2NodeSettings.Renaming;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DBRenameColumn2NodeModel extends WebUINodeModel<DBRenameColumn2NodeSettings> {

    /**
     * @param configuration
     */
    DBRenameColumn2NodeModel(final WebUINodeConfiguration configuration) {
        super(configuration, DBRenameColumn2NodeSettings.class);
    }

    private static final int MAX_LENGTH_TO_PRINT = 5;

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs,
        final DBRenameColumn2NodeSettings modelSettings) throws InvalidSettingsException {
        final DBDataPortObjectSpec dbPortSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[0]);

        return new PortObjectSpec[]{configure(dbPortSpec, modelSettings)};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec,
        final DBRenameColumn2NodeSettings modelSettings) throws Exception {
        final DBDataPortObject portObject = (DBDataPortObject)inObjects[0];

        return new PortObject[]{execute(portObject, exec, modelSettings)};
    }

    @Override
    protected void validateSettings(final DBRenameColumn2NodeSettings settings) throws InvalidSettingsException {
        validateRenamings(settings.m_renamings);
    }

    private void validateRenamings(final Renaming[] renamings) throws InvalidSettingsException {
        final var nameMap = new HashMap<String, String>();
        var newNames = new HashSet<String>();
        for (var renaming : renamings) {
            var oldName = renaming.m_oldName;
            CheckUtils.checkSetting(oldName != null, "Select a column to be renamed.");
            var newName = renaming.m_newName;
            CheckUtils.checkSetting(StringUtils.isNotBlank(newName),
                "The new name for '%s' is invalid because it is blank. Enter a non-empty new name.", oldName);

            CheckUtils.checkSetting(nameMap.put(oldName, newName) == null,
                "The column '%s' is renamed more than once. There must be only one renaming per column.", oldName);
            CheckUtils.checkSetting(newNames.add(newName),
                "Multiple columns have been renamed to '%s'. Column names must be unique.", newName);
        }
    }

    DBDataPortObject execute(final DBDataPortObject portObject, final ExecutionContext exec,
        final DBRenameColumn2NodeSettings modelSettings) throws Exception {
        final DBSession session = portObject.getDBSession();
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DBDataObject data =
            createDataObject(exec, session, portObject.getData(), portObject.getExternalToKnimeTypeMapping()
                .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME), modelSettings);

        return new DBDataPortObject(portObject, data);
    }

    private DBDataPortObjectSpec configure(final DBDataPortObjectSpec portSpec,
        final DBRenameColumn2NodeSettings modelSettings) throws InvalidSettingsException {
        final DBSession session = portSpec.getDBSession();

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final ConfigureExecutionMonitor exec = new ConfigureExecutionMonitor(session);

        final DBDataPortObjectSpec newPortSpec = DBDataPortObjectSpec.create(exec, portSpec,
            () -> createDataObject(exec, session, portSpec.getData(), portSpec.getExternalToKnimeTypeMapping()
                .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME), modelSettings));

        return newPortSpec;
    }

    DBDataObject createDataObject(final ExecutionMonitor exec, final DBSession session, final DBDataObject data,
        final DataTypeMappingConfiguration<SQLType> externalToKnime, final DBRenameColumn2NodeSettings modelSettings)
        throws Exception {

        final var spec = data.getKNIMETableSpec();
        final String[] originalColumnNames = spec.getColumnNames();

        final var renamings = Arrays.stream(modelSettings.m_renamings)
            .collect(Collectors.toMap(Renaming::getOldName, Renaming::getNewName));

        final List<String> missingColumnNames = getMissingColumnNames(spec, renamings);
        if (missingColumnNames != null && !missingColumnNames.isEmpty()) {
            setWarningMessage("The following columns are configured but no longer exist: "
                + ConvenienceMethods.getShortStringFrom(missingColumnNames, MAX_LENGTH_TO_PRINT));
        }

        final Map<String, String> columnRenames = getRenamedColumns(originalColumnNames, renamings);

        if (columnRenames.isEmpty()) {
            setWarningMessage("No column is renamed. Node returns input query.");
            return data;
        }

        final SQLQuery renamedQuery = session.getAgent(DBColumnRename.class).createRenamedQuery(data.getQuery(),
            originalColumnNames, columnRenames);

        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, renamedQuery, externalToKnime);
    }

    private static Map<String, String> getRenamedColumns(final String[] originalColumnNames,
        final Map<String, String> nameMap) {
        final Map<String, String> columnRenames = new HashMap<>(originalColumnNames.length);
        for (String columnName : originalColumnNames) {

            if (nameMap.containsKey(columnName)) {
                final String renamedColumn = nameMap.get(columnName);
                if (renamedColumn != null) {
                    columnRenames.put(columnName, renamedColumn);
                }
            }
        }
        return columnRenames;
    }

    static List<String> getMissingColumnNames(final DataTableSpec spec, final Map<String, String> nameMap) {
        final var columnNames = Arrays.stream(spec.getColumnNames()).toList();
        return nameMap.entrySet().stream().map(Entry::getKey).filter(name -> !columnNames.contains(name)).toList();
    }
}
