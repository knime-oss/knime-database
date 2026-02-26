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
 *   Feb 25, 2026 (paulbaernreuther): created
 */
package org.knime.database.node.webui.dbbrowsertree;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.knime.core.node.NodeLogger;
import org.knime.core.util.Pair;
import org.knime.database.node.webui.dbbrowsertree.DBBrowserTreeAPI.FetchAllTablesStatus;
import org.knime.database.node.webui.dbbrowsertree.DBBrowserTreeAPI.Result;
import org.knime.database.node.webui.dbbrowsertree.DBBrowserTreeAPI.SchemaWithTables;
import org.knime.database.node.webui.dbbrowsertree.DBBrowserTreeAPI.Table;

/**
 * Manages the state and background execution of a fetch-all-tables operation.
 * <p>
 * Instantiate once per fetch run via {@link #FetchAllTablesJob(List, TablesFetcher)}; the background thread starts
 * immediately. Poll progress via {@link #pollFetchAllTables()}.
 */
final class FetchAllTablesJob {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(FetchAllTablesJob.class);

    /** Callback that fetches all tables for one schema, with {@code includeViews} already captured. */
    @FunctionalInterface
    interface TablesFetcher {
        Result<List<Table>> fetch(String catalog, String schemaName);
    }

    private final AtomicInteger m_processedSchemaCount = new AtomicInteger(0);

    private volatile Result<List<SchemaWithTables>> m_fetchResult;

    private final Thread m_thread;

    /**
     * Creates the job and immediately starts processing schemas in a background thread.
     *
     * @param schemas list of (catalog, schemaName) pairs to process; catalog may be {@code null}
     * @param tablesFetcher callback that returns all tables for a given catalog/schema
     */
    FetchAllTablesJob(final List<Pair<String, String>> schemas, final TablesFetcher tablesFetcher) {
        m_thread = new Thread(() -> {
            try {
                var allSchemas = new ArrayList<SchemaWithTables>();
                for (var schema : schemas) {
                    if (Thread.currentThread().isInterrupted()) {
                        return;
                    }
                    var result = tablesFetcher.fetch(schema.getFirst(), schema.getSecond());
                    if (result.errorMessage() != null) {
                        LOGGER.warn("Skipping schema '" + schema.getSecond() + "': " + result.errorMessage());
                    } else {
                        allSchemas.add(new SchemaWithTables(schema.getSecond(), schema.getFirst(),
                            result.data(), result.fetchedAt()));
                    }
                    m_processedSchemaCount.incrementAndGet();
                }
                m_fetchResult = Result.ofData(allSchemas, System.currentTimeMillis());
            } catch (Exception e) {
                LOGGER.error("Fetch-all-tables background job failed", e);
                m_fetchResult = Result.ofError("Failed to fetch all tables.", e.getMessage());
            }
        });
        m_thread.setDaemon(true);
        m_thread.start();
    }

    void cancel() {
        m_thread.interrupt();
    }

    FetchAllTablesStatus pollFetchAllTables() {
        return new FetchAllTablesStatus(m_processedSchemaCount.get(), m_fetchResult);
    }
}
