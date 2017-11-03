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
 *   Sep 14, 2017 (Tobias): created
 */
package org.knime.database.node.read.tableselector;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DefaultNodeSettingsPane;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.api.DBMetadataProvider;
import org.knime.database.api.DBSession;
import org.knime.database.api.impl.DBTableName;
import org.knime.database.metadata.dialog.DBTableSelectorDialogComponent;
import org.knime.database.metadata.dialog.SettingsModelDBMetadata;
import org.knime.database.metadata.filter.selected.SelectedTableFilter;
import org.knime.database.metadata.filter.selection.SelectionTableFilter;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBKey;
import org.knime.database.structure.DBStructureManipulator;

/**
 *
 * @author Tobias Koetter, KNIME
 */
public class DBTableSelectorNodeDialog extends DefaultNodeSettingsPane {

    private final SettingsModelDBMetadata m_model = DBTableSelectorNodeModel.createModel();
    final DBTableSelectorDialogComponent m_comp =
            new DBTableSelectorDialogComponent(m_model, null, new SelectionTableFilter(true), new SelectedTableFilter());


    /**
     *
     */
    public DBTableSelectorNodeDialog() {
        addDialogComponent(m_comp);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void loadAdditionalSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        super.loadAdditionalSettingsFrom(settings, specs);
        if (specs[0] instanceof DBSessionPortObjectSpec) {
            DBSessionPortObjectSpec dbSpec = (DBSessionPortObjectSpec) specs[0];
            DBSession dbSession = dbSpec.getDBSession();

            final DBTableName table = new DBTableName("users", "");

            final org.knime.database.structure.DBColumn userIdColumn = new org.knime.database.structure.DBColumn("userid", "INTEGER", false);
            final org.knime.database.structure.DBColumn userNameColumn = new org.knime.database.structure.DBColumn("username", "varchar(20)", false);
            final org.knime.database.structure.DBColumn[] dbColumns =  new org.knime.database.structure.DBColumn[] { userIdColumn, userNameColumn };

            final CreateTableParameters tableParameters = CreateTableParameters.builder(table, dbColumns,
                    new DBKey[] {new DBKey("primarykey",new HashSet<>(Arrays.asList(userIdColumn)), true)}).build();

            final DBStructureManipulator structureManipulator = dbSession.getDBStructureManipulator();
            try {
                structureManipulator.createTable(new ExecutionMonitor(), tableParameters);
            } catch (CanceledExecutionException e) {
                // TODO Auto-generated catch block
            } catch (SQLException e) {
                // TODO Auto-generated catch block
            }

            DBMetadataProvider metadataProvider = dbSession.getDBMetadataProvider();
            m_comp.updateMetadataProvider(metadataProvider);
            //m_comp.loadSettingsFrom(settings, specs);
        }else {
            m_comp.updateMetadataProvider(null);
        }
    }
}
