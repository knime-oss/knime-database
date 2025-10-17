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

package org.knime.database.node.component.dbrowser.filter.search;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Objects;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.model.DBCatalog;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBSchema;

/**
 * The class for the filtered DBMetadata.
 *
 * @author Andisa Dewi, KNIME.com, Berlin, Germany
 */
public class FilteredDBMetadata implements DBMetadata {

    private final DBMetadata m_metadata;

    private final SearchFilter m_searchFilter;

    private final Iterable<DBSchema> m_schemas;

    private final Iterable<DBCatalog> m_catalogs;

    private final Timestamp m_timestamp = new Timestamp(System.currentTimeMillis());

    /**
     * Constructor for the filtered DBMetadata.
     *
     * @param metadata the metadata to be filtered
     * @param searchFilter the filter to be applied on the metadata
     */
    public FilteredDBMetadata(final DBMetadata metadata, final SearchFilter searchFilter) {
        m_metadata = Objects.requireNonNull(metadata, "metadata");
        m_searchFilter = Objects.requireNonNull(searchFilter, "searchFilter");
        if (metadata.supportsCatalogs()) {
            m_catalogs = fetchCatalogs();
            m_schemas = null;
        } else {
            m_catalogs = null;
            m_schemas = fetchSchemas();
        }
    }

    @Override
    public String getDatabaseName() {
        return m_metadata.getDatabaseName();
    }

    @Override
    public boolean supportsCatalogs() {
        return m_metadata.supportsCatalogs();
    }

    @Override
    public Iterable<DBCatalog> getCatalogs() {
        return m_catalogs;
    }

    @Override
    public Iterable<DBSchema> getSchemas() {
        return m_schemas;
    }

    @Override
    public Timestamp getTimestamp() {
        return m_timestamp;
    }

    /**
     * @return
     */
    private Iterable<DBCatalog> fetchCatalogs() {
        final Iterable<DBCatalog> catalogs = m_metadata.getCatalogs();
        return new DBObjectFilterIterator<>(catalogs, m_searchFilter, new ElementWrapper<DBCatalog, DBCatalog>() {

            @Override
            public DBCatalog wrapElement(final DBCatalog catalogObject) {
                return new DBCatalog() {
                    @Override
                    public String toString() {
                        return getName();
                    }
                    @Override
                    public String getName() {
                        return catalogObject.getName();
                    }
                    @Override
                    public Iterable<DBSchema> getSchemas() {
                        final Iterable<DBSchema> schemas = catalogObject.getSchemas();
                        return new DBObjectFilterIterator<>(schemas, m_searchFilter, schemaObject -> new DBSchema() {
                            @Override
                            public String toString() {
                                return getName();
                            }
                            @Override
                            public String getName() {
                                return schemaObject.getName();
                            }
                            @Override
                            public Iterable<DBColumnContainer> getColumnContainers() {
                                return new DBObjectFilterIterator<>(schemaObject.getColumnContainers(), m_searchFilter,
                                    colContainerObject -> colContainerObject);
                            }
                            @Override
                            public boolean childrenFetchedAlready() {
                                return schemaObject.childrenFetchedAlready();
                            }
                            @Override
                            public Iterable<DBColumnContainer> fetchChildren(final ExecutionMonitor executionMonitor)
                                throws CanceledExecutionException, SQLException {
                                return schemaObject.fetchChildren(executionMonitor);
                            }
                            @Override
                            public Instant getFetchTime() {
                                return schemaObject.getFetchTime();
                            }
                        });
                    }
                    @Override
                    public boolean childrenFetchedAlready() {
                        return catalogObject.childrenFetchedAlready();
                    }
                    @Override
                    public Iterable<DBSchema> fetchChildren(final ExecutionMonitor executionMonitor)
                        throws CanceledExecutionException, SQLException {
                        return catalogObject.fetchChildren(executionMonitor);
                    }
                    @Override
                    public Instant getFetchTime() {
                        return catalogObject.getFetchTime();
                    }
                };
            }
        });
    }

    private Iterable<DBSchema> fetchSchemas() {
        final Iterable<DBSchema> schemas = m_metadata.getSchemas();
        return new DBObjectFilterIterator<>(schemas, m_searchFilter, new ElementWrapper<DBSchema, DBSchema>() {

            @Override
            public DBSchema wrapElement(final DBSchema schemaObject) {
                return new DBSchema() {

                    @Override
                    public String toString() {
                        return getName();
                    }

                    @Override
                    public String getName() {
                        return schemaObject.getName();
                    }

                    @Override
                    public Iterable<DBColumnContainer> getColumnContainers() {
                        return new DBObjectFilterIterator<>(schemaObject.getColumnContainers(), m_searchFilter,
                            colContainerObject -> colContainerObject);
                    }

                    @Override
                    public boolean childrenFetchedAlready() {
                        return schemaObject.childrenFetchedAlready();
                    }

                    @Override
                    public Iterable<DBColumnContainer> fetchChildren(final ExecutionMonitor executionMonitor)
                        throws CanceledExecutionException, SQLException {
                        return schemaObject.fetchChildren(executionMonitor);
                    }

                    @Override
                    public Instant getFetchTime() {
                        return schemaObject.getFetchTime();
                    }

                };
            }
        });
    }

}
