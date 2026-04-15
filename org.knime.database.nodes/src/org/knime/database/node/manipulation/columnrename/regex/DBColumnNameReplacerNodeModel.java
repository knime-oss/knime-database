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
 *   Mar 20, 2025 (david): created
 */
package org.knime.database.node.manipulation.columnrename.regex;

import java.sql.SQLType;

import org.knime.base.node.preproc.columnrenameregex.ColumnNameReplacerNodeParametersWithLegacyReplacementStrategy2;
import org.knime.base.node.preproc.columnrenameregex.ColumnNameReplacerUtils;
import org.knime.base.node.util.regex.RegexReplaceUtils.IllegalSearchPatternException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.database.DBDataObject;
import org.knime.database.agent.columnrename.DBColumnRename;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.node.DBDataWebUINodeModel;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * WebUI node model for the "DB Column Name Replacer" node (formerly DB Column Rename (Regex)).
 *
 * @author David Hickey, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
final class DBColumnNameReplacerNodeModel
    extends DBDataWebUINodeModel<ColumnNameReplacerNodeParametersWithLegacyReplacementStrategy2> {

    DBColumnNameReplacerNodeModel(final WebUINodeConfiguration config) {
        super(config, ColumnNameReplacerNodeParametersWithLegacyReplacementStrategy2.class);
    }

    @Override
    public DBDataObject createDataObject(final ExecutionMonitor exec, final DBSession session, final DBDataObject data,
        final DataTypeMappingConfiguration<SQLType> externalToKnime,
        final ColumnNameReplacerNodeParametersWithLegacyReplacementStrategy2 settings) throws Exception {

        final var originalNames = data.getKNIMETableSpec().getColumnNames();
        final var renameMapping =
            ColumnNameReplacerUtils.createColumnRenameMappings(originalNames, settings, this::setWarningMessage);
        if (renameMapping.isEmpty()
            || renameMapping.entrySet().stream().allMatch(e -> e.getKey().equals(e.getValue()))) {
            setWarningMessage("No column is renamed. Node returns input query");
            return data;
        }

        // do the renaming bit
        final var renamedQuery =
            session.getAgent(DBColumnRename.class).createRenamedQuery(data.getQuery(), originalNames, renameMapping);

        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, renamedQuery, externalToKnime);
    }

    @Override
    protected void validateSettings(final ColumnNameReplacerNodeParametersWithLegacyReplacementStrategy2 settings)
        throws InvalidSettingsException {
        try {
            ColumnNameReplacerUtils.createColumnRenamePattern(settings);
        } catch (IllegalSearchPatternException e) {
            throw new InvalidSettingsException(e.getMessage(), e);
        }
    }
}
