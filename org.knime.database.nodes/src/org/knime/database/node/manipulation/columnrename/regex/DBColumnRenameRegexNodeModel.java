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
 *
 */
package org.knime.database.node.manipulation.columnrename.regex;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.columnrename.DBColumnRename;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.node.DBDataNodeModel;
import org.knime.database.session.DBSession;

/**
 * Node model class for the database column rename regex node.
 *
 * @author Mor Kalla
 */
final class DBColumnRenameRegexNodeModel extends DBDataNodeModel {

    private DBColumnRenameRegexConfig m_config = new DBColumnRenameRegexConfig();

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
        final Pattern searchPattern = m_config.getSearchPattern();
        final String replaceString = m_config.getReplaceString();

        final String[] originalColumnNames = data.getKNIMETableSpec().getColumnNames();

        final Map<String, String> columnRenames = getRenamedColumns(originalColumnNames, searchPattern, replaceString);

        if (columnRenames.size() == 0) {
            setWarningMessage("No column is renamed. Node returns input query.");
            return data;
        }

        final SQLQuery renamedQuery = session.getAgent(DBColumnRename.class).createRenamedQuery(data.getQuery(),
            originalColumnNames, columnRenames);

        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, renamedQuery);
    }

    private Map<String, String> getRenamedColumns(final String[] originalColumnNames, final Pattern searchPattern,
        final String replaceString) throws InvalidSettingsException {
        final Map<String, String> columnRenames = new HashMap<>();

        boolean hasConflict = false;

        int i = 0;
        final Set<String> columnNames = new HashSet<>(Arrays.asList(originalColumnNames));
        for (String column : originalColumnNames) {

            final String replacement = replaceString.replaceAll("(?<!\\\\)\\$i", String.valueOf(i++));
            final Matcher m = searchPattern.matcher(column);
            final StringBuffer newColumnBuffer = new StringBuffer(replacement.length());
            while (m.find()) {
                try {
                    m.appendReplacement(newColumnBuffer, replacement);
                } catch (IndexOutOfBoundsException ex) {
                    throw new InvalidSettingsException("Error in replacement string: " + ex.getMessage(), ex);
                }
            }
            m.appendTail(newColumnBuffer);

            final String newColumn = newColumnBuffer.toString();

            if (newColumn.length() == 0) {
                throw new InvalidSettingsException(
                    "Replacement in column '" + column + "' results in an empty column name.");
            }

            if (!newColumn.equals(column)) {
                String newNameUnique = newColumn;
                int unifier = 1;
                while (!columnNames.add(newNameUnique)) {
                    hasConflict = true;
                    newNameUnique = newColumn + " (#" + (unifier++) + ")";
                }
                columnRenames.put(column, newNameUnique);
            }

        }
        if (hasConflict) {
            setWarningMessage("Pattern replace resulted in duplicate column "
                + "names; resolved conflicts using \"(#index)\" suffix");
        }

        return columnRenames;
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_config.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        final DBColumnRenameRegexConfig config = new DBColumnRenameRegexConfig();
        config.loadValidatedSettingsFrom(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        final DBColumnRenameRegexConfig config = new DBColumnRenameRegexConfig();
        config.loadValidatedSettingsFrom(settings);
        m_config = config;
    }

}
