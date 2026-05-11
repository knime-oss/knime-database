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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;

import org.knime.core.node.CanceledExecutionException;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBSchema;
import org.knime.database.model.DBSchemaObject;
import org.knime.database.model.DBView;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Mockito-based test setup for {@link DBBrowserTreeService} unit tests.
 * <p>
 * Instantiate once per test (e.g. in {@code @BeforeEach}) and call factory methods to configure the desired database
 * structure, then obtain the service under test via {@link #createService()}.
 */
@SuppressWarnings({"javadoc", "unchecked"})
final class DBBrowserTreeServiceTestSetup {

    private final DBSession m_session;

    private final DBMetadataReader m_metadataReader;

    private final DBSQLDialect m_dialect;

    DBBrowserTreeServiceTestSetup() {
        m_session = mock(DBSession.class);
        m_metadataReader = mock(DBMetadataReader.class);
        m_dialect = mock(DBSQLDialect.class);

        when(m_session.getAgent(DBMetadataReader.class)).thenReturn(m_metadataReader);
        when(m_session.getDialect()).thenReturn(m_dialect);

        when(m_metadataReader.getMetadata()).thenReturn(Optional.empty());
        when(m_metadataReader.supportsCatalogs()).thenReturn(false);

        // Default dialect: "schema"."name" - lenient because not every test exercises name formatting
        lenient().when(m_dialect.createFullName(any(DBSchemaObject.class))).thenAnswer(inv -> {
            var obj = (DBSchemaObject)inv.getArgument(0);
            return "\"" + obj.getSchemaName() + "\".\"" + obj.getName() + "\"";
        });
    }

    /**
     * Wires the metadata reader to expose the given schemas (no-catalog database).
     *
     * @param timestampMillis metadata timestamp in epoch millis
     * @param schemas schemas to return from metadata
     */
    void withNoCatalogMetadata(final long timestampMillis, final List<DBSchema> schemas) throws Exception {
        var metadata = mock(DBMetadata.class);
        when(metadata.getTimestamp()).thenReturn(new Timestamp(timestampMillis));
        when(metadata.getSchemas()).thenReturn(schemas);
        when(m_metadataReader.getMetadata()).thenReturn(Optional.of(metadata));
        when(m_metadataReader.refreshMetadata(any())).thenReturn(metadata);
    }

    /**
     * Creates the service under test using the mocks configured on this instance.
     *
     * @return configured service instance
     */
    DBBrowserTreeService createService() {
        return new DBBrowserTreeService(m_session,
            () -> mock(DataTypeMappingConfiguration.class));
    }

    // --------------------------------------------------- static mock factories ---------------------------------------------------

    /**
     * A mock {@link DBSchema} paired with a {@code resolve()} handle. Its {@code fetchChildren} blocks until
     * {@link #resolve()} is called, letting tests assert the in-progress polling state before unblocking.
     *
     * <pre>
     * var slow = PendingSchema.of("PUBLIC", 100L, tables);
     * setup.withNoCatalogMetadata(100L, List.of(slow.m_mock));
     * service.startFetchAllTables(false);
     *
    * // fetch is still blocked - assert in-progress
     * assertThat(service.pollFetchAllTables().processedSchemaCount()).isEqualTo(0);
     *
     * slow.resolve(); // unblock the fetch
     * assertThat(service.pollFetchAllTables().schemas()).isNotNull();
     * </pre>
     */
    static final class PendingSchema {

        /** The mock {@link DBSchema} whose fetch is controlled by this handle. */
        private final DBSchema m_mock;

        private final CountDownLatch m_latch;

        private final CompletableFuture<Thread> m_jobThread = new CompletableFuture<>();

        private PendingSchema(final DBSchema mock, final CountDownLatch latch) {
            m_mock = mock;
            m_latch = latch;
        }

        /** Unblocks the pending {@code fetchChildren} call. */
        void resolve() {
            m_latch.countDown();
        }

        /**
         * Returns the schema mock controlled by this pending handle.
         *
         * @return schema mock
         */
        DBSchema getMock() {
            return m_mock;
        }

        /**
         * Blocks until the background job thread has called {@code fetchChildren} on this schema, then joins that
         * thread. Use this after {@link #resolve()} to wait deterministically for the job to finish.
         */
        void joinJobThread() throws Exception {
            m_jobThread.get().join();
        }

        /**
         * Creates a pending schema with the given structure. Its fetch blocks until {@link #resolve()} is called.
         *
         * @param name schema name
         * @param fetchTimeMillis fetch time in epoch millis
         * @param tables schema children returned after unblocking
         * @return pending schema handle
         */
        static PendingSchema of(final String name, final long fetchTimeMillis,
            final List<DBColumnContainer> tables) throws Exception {
            var latch = new CountDownLatch(1);
            var schema = mock(DBSchema.class);
            when(schema.getName()).thenReturn(name);
            when(schema.getFetchTime()).thenReturn(Instant.ofEpochMilli(fetchTimeMillis));
            when(schema.childrenFetchedAlready()).thenReturn(false);
            var pending = new PendingSchema(schema, latch);
            when(schema.fetchChildren(any())).thenAnswer(inv -> {
                pending.m_jobThread.complete(Thread.currentThread());
                try {
                    latch.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new CanceledExecutionException();
                }
                return tables;
            });
            when(schema.getColumnContainers()).thenReturn(tables);
            return pending;
        }
    }

    /**
     * Creates a mock {@code DBColumnContainer} representing a TABLE.
     *
     * @param schemaName schema name
     * @param tableName table name
     * @return mocked table container
     */
    static DBColumnContainer mockTable(final String schemaName, final String tableName) {
        return mockContainer(schemaName, tableName, "TABLE");
    }

    /**
     * Creates a mock {@code DBColumnContainer} representing a VIEW.
     *
     * @param schemaName schema name
     * @param viewName view name
     * @return mocked view container
     */
    static DBView mockView(final String schemaName, final String viewName) {
        var view = mock(DBView.class);
        when(view.getName()).thenReturn(viewName);
        when(view.getSchemaName()).thenReturn(schemaName);
        when(view.getCatalogName()).thenReturn("");
        when(view.getFetchTime()).thenReturn(Instant.EPOCH);
        return view;
    }

    static DBColumnContainer mockContainer(final String schemaName, final String name, final String typeName) {
        var container = mock(DBColumnContainer.class);
        when(container.getName()).thenReturn(name);
        when(container.getSchemaName()).thenReturn(schemaName);
        when(container.getCatalogName()).thenReturn("");
        when(container.getTypeName()).thenReturn(Optional.of(typeName));
        when(container.getFetchTime()).thenReturn(Instant.EPOCH);
        return container;
    }
}
