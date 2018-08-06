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
 *   Jul 27, 2018 (Mor Kalla): created
 */
package org.knime.database.node.manipulation.columnrename;

import java.sql.SQLException;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.knime.base.node.preproc.rename.RenameColumnSetting;
import org.knime.base.node.preproc.rename.RenameConfiguration;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.util.ConvenienceMethods;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.columnrename.DBColumnRename;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.node.DBDataNodeModel;
import org.knime.database.session.DBSession;

/**
 * Node model class for the database column rename node.
 *
 * @author Mor Kalla
 */
public class DBColumnRenameNodeModel extends DBDataNodeModel {

    private static final int MAX_LENGTH_TO_PRINT = 5;

    /**
     * Configuration key for all columns.
     */
    public static final String CFG_ALL_COLUMNS = "all_columns";

    private RenameConfiguration m_config = new RenameConfiguration();

    @Override
    protected DBDataObject configure(final DBSession session, final DBDataObject dbDataObject)
        throws InvalidSettingsException {
        try {
            return createDBDataObject(session, dbDataObject, new ExecutionMonitor());
        } catch (CanceledExecutionException | SQLException e) {
            throw new InvalidSettingsException(e);
        }
    }

    @Override
    protected DBDataObject execute(final ExecutionContext exec, final DBSession session, final DBDataObject data)
        throws Exception {
        return createDBDataObject(session, data, exec);
    }

    private DBDataObject createDBDataObject(final DBSession session, final DBDataObject data,
        final ExecutionMonitor exec) throws InvalidSettingsException, CanceledExecutionException, SQLException {
        final String[] originalColumnNames = data.getKNIMETableSpec().getColumnNames();

        m_config.getNewSpec(data.getKNIMETableSpec());
        final List<String> missingColumnNames = m_config.getMissingColumnNames();
        if (missingColumnNames != null && !missingColumnNames.isEmpty()) {
            setWarningMessage("The following columns are configured but no longer exist: "
                + ConvenienceMethods.getShortStringFrom(missingColumnNames, MAX_LENGTH_TO_PRINT));
        }

        final Collection<RenameColumnSetting> columnSettings = m_config.getRenameColumnSettings();
        final Map<String, String> columnRenames = getRenamedColumns(originalColumnNames, columnSettings);

        if (columnRenames.isEmpty()) {
            setWarningMessage("No column is renamed. Node returns input query.");
            return data;
        }

        final SQLQuery renamedQuery = session.getAgent(DBColumnRename.class).createRenamedQuery(data.getQuery(),
            originalColumnNames, columnRenames);

        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, renamedQuery);
    }

    private static Map<String, String> getRenamedColumns(final String[] originalColumnNames,
        final Collection<RenameColumnSetting> columnSettings) {
        final Map<String, String> columnRenames = new HashMap<>(originalColumnNames.length);
        for (String columnName : originalColumnNames) {

            final Optional<RenameColumnSetting> renamedColumnSetting =
                columnSettings.stream().filter(r -> r.getName().equals(columnName)).findFirst();

            if (renamedColumnSetting.isPresent()) {
                final String renamedColumn = renamedColumnSetting.get().getNewColumnName();
                if (renamedColumn != null) {
                    columnRenames.put(columnName, renamedColumn);
                }
            }
        }
        return columnRenames;
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        final NodeSettingsWO subSettings = settings.addNodeSettings(CFG_ALL_COLUMNS);
        m_config.save(subSettings);
    }

    @Override
    @SuppressWarnings("unused")
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        new RenameConfiguration(settings.getNodeSettings(CFG_ALL_COLUMNS));
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config = new RenameConfiguration(settings.getNodeSettings(CFG_ALL_COLUMNS));
    }

}
