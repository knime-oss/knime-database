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
 *   Feb 24, 2026 (paulbaernreuther): created
 */
package org.knime.database.node.webui.dbbrowsertree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.knime.database.node.webui.dbbrowsertree.DBBrowserTreeServiceTestSetup.mockContainer;
import static org.knime.database.node.webui.dbbrowsertree.DBBrowserTreeServiceTestSetup.mockTable;
import static org.knime.database.node.webui.dbbrowsertree.DBBrowserTreeServiceTestSetup.mockView;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.knime.database.node.webui.dbbrowsertree.DBBrowserTreeServiceTestSetup.PendingSchema;

class DBBrowserTreeServiceTest {

    private static final String PUBLIC = "PUBLIC";

    private static final String SCHEMA1 = "SCHEMA1";

    private static final String SCHEMA2 = "SCHEMA2";

    private DBBrowserTreeServiceTestSetup m_setup;

    private DBBrowserTreeService m_service;

    @BeforeEach
    void setUp() {
        m_setup = new DBBrowserTreeServiceTestSetup();
        m_service = m_setup.createService();
    }

    // -----------------------------------------------------------------------
    // pollFetchAllTables - before any start
    // -----------------------------------------------------------------------

    @Test
    void pollFetchAllTables_whenNotStarted_thenReturnsNotDoneWithZeroProcessedSchemas() {
        var status = m_service.pollFetchAllTables();

        assertFalse(status.isDone());
        assertEquals(0, status.processedSchemaCount());
    }

    // -----------------------------------------------------------------------
    // startFetchAllTables + pollFetchAllTables - progress and completion
    // -----------------------------------------------------------------------

    @Test
    void pollFetchAllTables_whenAllSchemasArePending_thenReturnsZeroProcessedSchemas() throws Exception {
        var pendingSchema = PendingSchema.of(PUBLIC, 100L, List.of(mockTable(PUBLIC, "T1")));
        m_setup.withNoCatalogMetadata(100L, List.of(pendingSchema.getMock()));

        m_service.startFetchAllTables(false);

        var status = m_service.pollFetchAllTables();
        assertFalse(status.isDone());
        assertEquals(0, status.processedSchemaCount());

        pendingSchema.resolve(); // let the background thread finish
    }

    @Test
    void pollFetchAllTables_whenOneOfTwoSchemasIsResolved_thenReturnsPartialProcessedSchemaCount() throws Exception {
        var pendingSchema1 = PendingSchema.of(SCHEMA1, 100L, List.of(mockTable(SCHEMA1, "T1")));
        var pendingSchema2 = PendingSchema.of(SCHEMA2, 200L, List.of(mockTable(SCHEMA2, "T2")));
        m_setup.withNoCatalogMetadata(100L, List.of(pendingSchema1.getMock(), pendingSchema2.getMock()));

        m_service.startFetchAllTables(false);
        assertEquals(0, m_service.pollFetchAllTables().processedSchemaCount());

        pendingSchema1.resolve();

        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            while (true) {
                var status = m_service.pollFetchAllTables();
                if (status.isDone() || status.processedSchemaCount() >= 1) {
                    return;
                }
                Thread.yield();
            }
        });

        var status = m_service.pollFetchAllTables();
        assertFalse(status.isDone());
        assertEquals(1, status.processedSchemaCount());

        pendingSchema2.resolve(); // let the background thread finish
    }

    @Test
    void pollFetchAllTables_whenAllSchemasAreResolved_thenReturnsDoneWithTwoSchemas() throws Exception {
        var pendingSchema1 = PendingSchema.of(SCHEMA1, 100L, List.of(mockTable(SCHEMA1, "T1")));
        var pendingSchema2 = PendingSchema.of(SCHEMA2, 200L, List.of(mockTable(SCHEMA2, "T2")));
        m_setup.withNoCatalogMetadata(100L, List.of(pendingSchema1.getMock(), pendingSchema2.getMock()));

        m_service.startFetchAllTables(false);
        pendingSchema1.resolve();
        pendingSchema2.resolve();

        pendingSchema2.joinJobThread();
        var schemas = m_service.pollFetchAllTables().schemas().data();
        assertNotNull(schemas);
        assertEquals(2, schemas.size());
    }

    // -----------------------------------------------------------------------
    // SchemaWithTables - schema/catalog/fetchedAt fields
    // -----------------------------------------------------------------------

    @Test
    void pollFetchAllTables_whenSchemaIsFetched_thenSchemaFieldsContainNameCatalogAndFetchedAt() throws Exception {
        var pendingSchema = PendingSchema.of(PUBLIC, 100L, List.of(mockTable(PUBLIC, "T1")));
        m_setup.withNoCatalogMetadata(100L, List.of(pendingSchema.getMock()));

        m_service.startFetchAllTables(false);
        pendingSchema.resolve();
        pendingSchema.joinJobThread();

        var schema = m_service.pollFetchAllTables().schemas().data().get(0);
        assertEquals(PUBLIC, schema.schema());
        assertNull(schema.catalog()); // no-catalog database
        assertNotNull(schema.fetchedAt());
    }

    @Test
    void pollFetchAllTables_whenSchemaHasFetchTime_thenReturnedFetchedAtMatchesSchemaFetchTime() throws Exception {
        var pendingSchema = PendingSchema.of(PUBLIC, 12345L, List.of(mockTable(PUBLIC, "T1")));
        m_setup.withNoCatalogMetadata(100L, List.of(pendingSchema.getMock()));

        m_service.startFetchAllTables(false);
        pendingSchema.resolve();
        pendingSchema.joinJobThread();

        var schema = m_service.pollFetchAllTables().schemas().data().get(0);
        assertEquals(12345L, schema.fetchedAt());
    }

    @Test
    void pollFetchAllTables_whenMultipleSchemasAreFetched_thenTablesAreGroupedPerSchema() throws Exception {
        var pendingSchema1 = PendingSchema.of(SCHEMA1, 100L, List.of(mockTable(SCHEMA1, "T1"), mockTable(SCHEMA1, "T2")));
        var pendingSchema2 = PendingSchema.of(SCHEMA2, 200L, List.of(mockTable(SCHEMA2, "T3")));
        m_setup.withNoCatalogMetadata(100L, List.of(pendingSchema1.getMock(), pendingSchema2.getMock()));

        m_service.startFetchAllTables(false);
        pendingSchema1.resolve();
        pendingSchema2.resolve();
        pendingSchema2.joinJobThread();

        var schemas = m_service.pollFetchAllTables().schemas().data();
        var schema1 = schemas.stream().filter(s -> SCHEMA1.equals(s.schema())).findFirst().orElseThrow();
        var schema2 = schemas.stream().filter(s -> SCHEMA2.equals(s.schema())).findFirst().orElseThrow();
        assertEquals(List.of("T1", "T2"), schema1.tables().stream().map(DBBrowserTreeAPI.Table::name).toList());
        assertEquals(List.of("T3"), schema2.tables().stream().map(DBBrowserTreeAPI.Table::name).toList());
    }

    // -----------------------------------------------------------------------
    // startFetchAllTables - view filtering
    // -----------------------------------------------------------------------

    @Test
    void startFetchAllTables_whenIncludeViewsIsFalse_thenExcludesViews() throws Exception {
        var schema = PendingSchema.of(PUBLIC, 100L, List.of(mockTable(PUBLIC, "T1"), mockView(PUBLIC, "V1")));
        m_setup.withNoCatalogMetadata(100L, List.of(schema.getMock()));

        m_service.startFetchAllTables(false);
        schema.resolve();
        schema.joinJobThread();

        var tableNames = m_service.pollFetchAllTables().schemas().data().get(0).tables().stream()
            .map(DBBrowserTreeAPI.Table::name).toList();
        assertEquals(List.of("T1"), tableNames);
    }

    @Test
    void startFetchAllTables_whenIncludeViewsIsTrue_thenIncludesViews() throws Exception {
        var schema = PendingSchema.of(PUBLIC, 100L, List.of(mockTable(PUBLIC, "T1"), mockView(PUBLIC, "V1")));
        m_setup.withNoCatalogMetadata(100L, List.of(schema.getMock()));

        m_service.startFetchAllTables(true);
        schema.resolve();
        schema.joinJobThread();

        assertEquals(2, m_service.pollFetchAllTables().schemas().data().get(0).tables().size());
    }

    @Test
    void startFetchAllTables_whenContainerIsNotDBView_thenTreatedAsTable() throws Exception {
        // Some databases return type names other than TABLE/VIEW (e.g. "MATERIALIZED VIEW").
        // Such containers are not DBView instances and must be treated as tables.
        var schema = PendingSchema.of(PUBLIC, 100L,
            List.of(mockTable(PUBLIC, "T1"), mockContainer(PUBLIC, "M1", "MATERIALIZED VIEW")));
        m_setup.withNoCatalogMetadata(100L, List.of(schema.getMock()));

        m_service.startFetchAllTables(false);
        schema.resolve();
        schema.joinJobThread();

        var tableNames = m_service.pollFetchAllTables().schemas().data().get(0).tables().stream()
            .map(DBBrowserTreeAPI.Table::name).toList();
        assertEquals(List.of("T1", "M1"), tableNames);
    }

    // -----------------------------------------------------------------------
    // stopFetchAllTables - cancellation
    // -----------------------------------------------------------------------

    @Test
    void stopFetchAllTables_whenFetchingIsBlocked_thenStopsWithoutSettingResult() throws Exception {
        var pendingSchema1 = PendingSchema.of(SCHEMA1, 100L, List.of(mockTable(SCHEMA1, "T1")));
        var pendingSchema2 = PendingSchema.of(SCHEMA2, 200L, List.of(mockTable(SCHEMA2, "T2")));
        m_setup.withNoCatalogMetadata(100L, List.of(pendingSchema1.getMock(), pendingSchema2.getMock()));

        m_service.startFetchAllTables(false);
        m_service.stopFetchAllTables();

        pendingSchema1.resolve();
        pendingSchema2.resolve();

        // After stop, polling should report not-done with zero progress
        var status = m_service.pollFetchAllTables();
        assertFalse(status.isDone());
        assertEquals(0, status.processedSchemaCount());
    }

}
