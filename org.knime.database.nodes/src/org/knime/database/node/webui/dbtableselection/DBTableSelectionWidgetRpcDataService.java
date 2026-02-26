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
 *   Jan 20, 2026 (paulbaernreuther): created
 */
package org.knime.database.node.webui.dbtableselection;

import java.util.List;

import org.knime.core.webui.data.DataServiceContext;
import org.knime.database.node.webui.dbbrowsertree.DBBrowserTreeAPI;
import org.knime.database.node.webui.dbbrowsertree.DBBrowserTreeService;

/**
 * RPC Data Service used by all {@link DBTableSelection} widgets to fetch database metadata like catalogs, schemas,
 * tables, and columns for browsing.
 *
 * @author Paul Baernreuther
 */
@SuppressWarnings("restriction")
public final class DBTableSelectionWidgetRpcDataService implements DBBrowserTreeAPI {

    private DBBrowserTreeAPI m_dbBrowserTreeService;

    private synchronized DBBrowserTreeAPI getBrowserTreeAPI() {
        if (m_dbBrowserTreeService == null) {
            m_dbBrowserTreeService = createBrowserTreeAPI();
        }
        return m_dbBrowserTreeService;
    }

    private DBBrowserTreeAPI createBrowserTreeAPI() {
        final var specs = DataServiceContext.get().getInputSpecs();
        final var dbPortObjectSpec = DBTableSelectionWidgetUtil.findDBInSpec(specs);
        if (dbPortObjectSpec.isPresent() && dbPortObjectSpec.get().isSessionExists()) {
            return new DBBrowserTreeService(dbPortObjectSpec.get());
        } else {
            return DBBrowserTreeAPI.withStaticError("No valid database connection available.", null);
        }
    }

    @Override
    public Result<List<String>> getCatalogs(final boolean forceReload) {
        return getBrowserTreeAPI().getCatalogs(forceReload);
    }

    @Override
    public Result<List<String>> getSchemas(final String catalog, final boolean forceReload) {
        return getBrowserTreeAPI().getSchemas(catalog, forceReload);
    }

    @Override
    public Result<List<Table>> getTables(final String catalog, final String schema, final boolean includeViews,
        final boolean forceReload) {
        return getBrowserTreeAPI().getTables(catalog, schema, includeViews, forceReload);
    }

    @Override
    public Result<List<Column>> getColumns(final String catalog, final String schema, final String table,
        final boolean forceReload) {
        return getBrowserTreeAPI().getColumns(catalog, schema, table, forceReload);
    }

    @Override
    public Result<Long> startFetchAllTables(final boolean includeViews) {
        return getBrowserTreeAPI().startFetchAllTables(includeViews);
    }

    @Override
    public FetchAllTablesStatus pollFetchAllTables() {
        return getBrowserTreeAPI().pollFetchAllTables();
    }

    @Override
    public void stopFetchAllTables() {
        if (m_dbBrowserTreeService != null) {
            m_dbBrowserTreeService.stopFetchAllTables();
        }
    }

}
