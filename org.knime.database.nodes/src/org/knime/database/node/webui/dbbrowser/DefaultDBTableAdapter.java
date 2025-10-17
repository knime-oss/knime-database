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
 *   Jul 29, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.webui.dbbrowser;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.defaultdialog.dataservice.dbtablechooser.DBTableChooserDataService.DBTableAdapterProvider.DBTableAdapter;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.model.DBCatalog;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBSchema;
import org.knime.database.model.DBTable;
import org.knime.database.model.DBView;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.AbstractDBPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.node.parameters.NodeParametersInput;

/**
 * Default implementation for a Table Adapter. Override the {@link DefaultDBTableAdapter#getPortNumber()} method if the
 * DB Session Port is not in the first slot.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DefaultDBTableAdapter extends DBTableAdapter {

    /**
     * The duration after which the metadata is automatically refreshed in minutes.
     */
    private static final Duration AUTO_REFRESH_TIME_MIN = Duration.ofMinutes(5);

    private DBMetadataReader m_reader;

    private final Supplier<PortObjectSpec[]> m_specsSupplier;

    private DBMetadataReader getReader() {
        if (m_reader == null) {
            m_reader = DBNodeDialogHelper.getDBSession(getSpec()) //
                .map(session -> session.getAgent(DBMetadataReader.class)) //
                .orElseThrow(() -> new IllegalStateException("No DBSession found"));
        }
        return m_reader;
    }

    private DBMetadata getMetadata() throws SQLException {
        var optional = getReader().getMetadata();
        if (optional.isEmpty()
                || optional.get().getTimestamp().toInstant().isBefore(Instant.now().minus(AUTO_REFRESH_TIME_MIN))) {
            try {
                //refresh metadata if not present or older than AUTO_REFRESH_TIME_MIN
                getReader().refreshMetadata(monitor());
                optional = getReader().getMetadata();
            } catch (CanceledExecutionException ex) {
                throw new IllegalStateException("Execution was canceled", ex);
            }
        }
        return optional.orElseThrow(() -> new IllegalStateException("No metadata found"));
    }

    ExecutionMonitor monitor() {
        return new ExecutionMonitor();
    }

    /**
     * Constructor called by the framework.
     *
     * @param specsSupplier supplying the input specs
     */
    public DefaultDBTableAdapter(final Supplier<PortObjectSpec[]> specsSupplier) {
        m_specsSupplier = specsSupplier;
    }

    /**
     * Validates the input port spec (and its presence).
     *
     * @param input the input to validate. Although passed in separately, this will also validate the supplied specs
     *            passed in in the constructor.
     *
     * @throws InvalidSettingsException if validation fails, i.e. in one of the cases:
     *             <ul>
     *             <li>the port is not connected</li>
     *             <li>the port is connected but the spec is null</li>
     *             <li>the port spec is of an unsupported type</li>
     *             <li>the port spec is of a supported type but invalid</li>
     *             </ul>
     */
    private void validateSpec(final NodeParametersInput input) throws InvalidSettingsException {
        final var portSpecOpt = input.getInPortSpec(getPortNumber());
        if (portSpecOpt.isEmpty()) {
            throw new InvalidSettingsException("No database is currently connected. "
                + "To proceed, connect a database to the input port, or re-execute any upstream connector nodes.");
        }
        final var portSpec = portSpecOpt.get();
        if (portSpec instanceof DBSessionPortObjectSpec) {
            DBNodeModelHelper.asDBSessionPortObjectSpec(portSpec);
        } else if (portSpec instanceof DBDataPortObjectSpec) {
            DBNodeModelHelper.asDBDataPortObjectSpec(portSpec);
        } else {
            throw new InvalidSettingsException(String.format("Input port type not supported. Port spec: %s", portSpec));
        }
    }

    /**
     * Called after validation.
     *
     * @return the port object spec at the given port index.
     */
    private AbstractDBPortObject getSpec() {
        return (AbstractDBPortObject)m_specsSupplier.get()[getPortNumber()];
    }

    private static <T> Stream<T> iterableToStream(final Iterable<T> it) {
        return StreamSupport.stream(it.spliterator(), false);
    }

    /**
     * @return the port number of the DBSessionPort
     */
    protected int getPortNumber() {
        return 0;
    }

    @Override
    public Optional<List<String>> listCatalogs() throws SQLException {
        return getMetadata().supportsCatalogs() //
            ? Optional.of(listCataloguesInternal().stream().map(DBCatalog::getName).toList()) //
            : Optional.empty();
    }

    private List<DBCatalog> listCataloguesInternal() throws SQLException {
        return StreamSupport.stream(getMetadata().getCatalogs().spliterator(), false) //
            .toList();
    }

    @Override
    public List<String> listSchemas(final String catalogue) throws SQLException {
        return listSchemasInternal(catalogue).stream() //
            .map(DBSchema::getName) //
            .toList();
    }

    private List<DBSchema> listSchemasInternal(final String catalogue) throws SQLException {
        try {
            if (getMetadata().supportsCatalogs()) {
                final var optionalCatalog = StreamSupport.stream(getMetadata().getCatalogs().spliterator(), false) //
                    .filter(c -> c.getName().equalsIgnoreCase(catalogue)).findFirst();
                if (optionalCatalog.isEmpty()) {
                    return List.of();
                }
                final var dbCatalog = optionalCatalog.get();
                if (!dbCatalog.childrenFetchedAlready()) {
                    dbCatalog.fetchChildren(monitor());
                }
                return StreamSupport.stream(dbCatalog.getSchemas().spliterator(), false) //
                    .toList();
            }
            return StreamSupport.stream(getMetadata().getSchemas().spliterator(), false).toList();
        } catch (CanceledExecutionException ex) {
            throw new IllegalStateException("Execution was canceled", ex);
        }
    }

    @Override
    public List<AdapterTable> listTables(final String database, final String schema) throws SQLException {
        return listTablesInternal(database, schema).stream() //
            .map(t -> new AdapterTable(t.getName(), t.getSchema().orElse(null), t.getCatalog().orElse(null))) //
            .toList();
    }

    private List<DBTable> listTablesInternal(final String database, final String schema) throws SQLException {
        final Optional<DBSchema> optionalSchema = listSchemasInternal(database).stream() //
            .filter(s -> s.getName().equalsIgnoreCase(schema)).findFirst();
        if (optionalSchema.isEmpty()) {
            return List.of();
        }
        final var dbSchema = optionalSchema.get();
        if (!dbSchema.childrenFetchedAlready()) {
            try {
                dbSchema.fetchChildren(monitor());
            } catch (CanceledExecutionException ex) {
                throw new IllegalStateException("Execution was canceled", ex);
            }
        }
        return StreamSupport.stream(dbSchema.getTables().spliterator(), false) //
            .toList();
    }

    @Override
    public List<AdapterTable> listViews(final String database, final String schema) throws SQLException {
        return listViewsInternal(database, schema).stream() //
            .map(t -> new AdapterTable(t.getName(), t.getSchema().orElse(null), t.getCatalog().orElse(null))) //
            .toList();
    }

    private List<DBView> listViewsInternal(final String database, final String schema) throws SQLException {
        final Optional<DBSchema> optionalSchema = listSchemasInternal(database).stream() //
            .filter(s -> s.getName().equalsIgnoreCase(schema)).findFirst();
        if (optionalSchema.isEmpty()) {
            return List.of();
        }
        final var dbSchema = optionalSchema.get();
        if (!dbSchema.childrenFetchedAlready()) {
            try {
                dbSchema.fetchChildren(monitor());
            } catch (CanceledExecutionException ex) {
                throw new IllegalStateException("Execution was canceled", ex);
            }
        }
        return StreamSupport.stream(dbSchema.getViews().spliterator(), false) //
            .toList();
    }

    @Override
    public Optional<String> getDbConnectionError(final NodeParametersInput input) {
        try {
            validateSpec(input);
            if (!getSpec().isSessionExists()) {
                return Optional.of("No database session. Consider reexecuting successor nodes.");
            }
            return Optional.empty();
        } catch (InvalidSettingsException e) {
            if (e.getMessage() == null) {
                return Optional.of("An unknown error occurred.");
            }
            return Optional.of(e.getMessage());
        }
    }
}
