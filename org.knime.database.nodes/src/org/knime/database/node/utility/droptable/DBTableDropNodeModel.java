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
 */

package org.knime.database.node.utility.droptable;

import java.sql.SQLException;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.impl.WebUINodeConfiguration;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.model.DBTable;
import org.knime.database.model.impl.DefaultDBColumnContainer;
import org.knime.database.node.hiddentestnode.DBSessionWebUiNodeModel;
import org.knime.database.node.utility.droptable.DBTableDropNodeSettings.IfTableDoesNotExist;
import org.knime.database.node.utility.droptable.DBTableDropNodeSettings.IfTableHasRelations;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * Drops the given table in the given db.
 *
 * @author Tobias Koetter, KNIME AG, Zurich, Switzerland
 * @author David Hickey, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DBTableDropNodeModel extends DBSessionWebUiNodeModel<DBTableDropNodeSettings> {

    DBTableDropNodeModel(final WebUINodeConfiguration configuration) {
        super(configuration, DBTableDropNodeSettings.class);
    }

    @Override
    public PortObject[] execute(final DBSessionPortObject[] inData, final DBTableDropNodeSettings settings,
        final ExecutionContext exec) throws Exception {
        var config = fromSettings(settings);

        exec.setMessage("Dropping table");

        final DBSessionPortObject dbSpec = inData[0];
        final DBSession session = dbSpec.getDBSession();
        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

        final DBTable tableName = config.getTableName().toDBTable();
        final boolean cascade = config.getCascade().getBooleanValue();
        final boolean failIfNotExists = config.getFailIfNotExists().getBooleanValue();
        final DropTableParameters parameters = new DropTableParameters(tableName, cascade, failIfNotExists);

        try {
            structureManipulator.dropTable(exec, parameters);
        } catch (SQLException ex) {
            Throwable cause = ExceptionUtils.getRootCause(ex);
            if (cause == null) {
                cause = ex;
            }
            throw new InvalidSettingsException("Error while validating drop statement: " + cause.getMessage(), ex);
        }

        return inData;
    }

    @Override
    public PortObjectSpec[] configure(final DBSessionPortObjectSpec[] inSpecs, final DBTableDropNodeSettings settings)
        throws InvalidSettingsException {
        return inSpecs;
    }

    @Override
    protected void validateSettings(final DBTableDropNodeSettings settings) throws InvalidSettingsException {
        if (settings.m_tableSelection.m_tableName.isEmpty()) {
            throw new InvalidSettingsException("Table name must not be empty.");
        }
    }

    private static DBTableDropConfig fromSettings(final DBTableDropNodeSettings settings) {
        final DBTableDropConfig config = new DBTableDropConfig();
        config.getTableName().setValues(new DefaultDBColumnContainer(settings.m_tableSelection.m_tableName,
            settings.m_tableSelection.m_schemaName, settings.m_tableSelection.m_catalogName));
        config.getFailIfNotExists().setBooleanValue(settings.m_ifTableDoesNotExist == IfTableDoesNotExist.FAIL);
        config.getCascade().setBooleanValue(settings.m_ifTableHasRelations == IfTableHasRelations.DELETE_ALL_RELATED);
        return config;
    }
}
