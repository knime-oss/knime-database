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
 *   May 16, 2025 (david): created
 */
package org.knime.database.node.hiddentestnode;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.core.webui.node.dialog.defaultdialog.dataservice.dbtablechooser.DBTableChooserDataService.DBTableAdapterProvider;
import org.knime.core.webui.node.dialog.defaultdialog.setting.dbtableselection.DBTableSelection;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.model.DBCatalog;
import org.knime.database.model.DBSchema;
import org.knime.database.model.DBTable;
import org.knime.database.node.hiddentestnode.DBHiddenTestNodeSettings.TestDBAdapter;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBSessionPortObjectSpec;

/**
 *
 * @author David Hickey, TNG Technology Consulting GmbH
 */
@DBTableAdapterProvider(TestDBAdapter.class)
final class DBHiddenTestNodeSettings implements DefaultNodeSettings {

    @Widget(title = "Database Table Selection", description = "Select a database table to use in this node.")
    DBTableSelection m_dbTableSelection = new DBTableSelection("", "", "");

    @SuppressWarnings("restriction")
    static class TestDBAdapter extends DBTableAdapterProvider.DBTableAdapter {

        private DBMetadataReader m_reader;

        private DBMetadataReader getReader() {
            if (m_reader == null) {
                m_reader = DBNodeDialogHelper.getDBSession(getSpec()) //
                    .map(session -> session.getAgent(DBMetadataReader.class)) //
                    .orElseThrow(() -> new IllegalStateException("No DBSession found"));
            }
            return m_reader;
        }

        ExecutionMonitor monitor() {
            return new ExecutionMonitor();
        }

        TestDBAdapter(final Supplier<PortObjectSpec[]> context) {
            super(context);
        }

        private DBSessionPortObjectSpec getSpec() {
            try {
                return DBNodeModelHelper.asDBSessionPortObjectSpec(m_inputPortSpecSupplier.get()[0]);
            } catch (InvalidSettingsException ex) {
                throw new IllegalStateException(ex);
            }
        }

        private static <T> Stream<T> iterableToStream(final Iterable<T> it) {
            return StreamSupport.stream(it.spliterator(), false);
        }

        private List<DBCatalog> listCataloguesInternal() throws SQLException {
            try {
                return getReader().getDBCatalogs(monitor()).stream() //
                    .toList();
            } catch (CanceledExecutionException ex) {
                throw new IllegalStateException("Execution was cancelled, which right now should be impossible", ex);
            }
        }

        @Override
        public Optional<List<String>> listCatalogs() throws SQLException {
            return getReader().supportsCatalogs() //
                ? Optional.of(listCataloguesInternal().stream().map(DBCatalog::getName).toList()) //
                : Optional.empty();
        }

        private List<DBSchema> listSchemasInternal(final String catalogue) throws SQLException {
            try {
                return getReader().supportsCatalogs() //
                    ? getReader().getDBCatalogs(monitor()).stream() //
                        .filter(c -> c.getName().equalsIgnoreCase(catalogue)) //
                        .flatMap(c -> iterableToStream(c.getSchemas())) //
                        .toList()
                    : getReader().getDBSchemas(monitor());
            } catch (CanceledExecutionException ex) {
                throw new IllegalStateException("Execution was cancelled, which right now should be impossible", ex);
            }
        }

        @Override
        public List<String> listSchemas(final String catalogue) throws SQLException {
            return listSchemasInternal(catalogue).stream() //
                .map(DBSchema::getName) //
                .toList();
        }

        private List<DBTable> listTablesInternal(final String database, final String schema) throws SQLException {
            return listSchemasInternal(database).stream() //
                .filter(s -> s.getName().equalsIgnoreCase(schema)) //
                .flatMap(s -> iterableToStream(s.getTables())) //
                .toList();
        }

        @Override
        public List<String> listTables(final String database, final String schema) throws SQLException {
            return listTablesInternal(database, schema).stream() //
                .map(DBTable::getName) //
                .toList();
        }

        @Override
        public boolean isDbConnected() {
            try {
                return getSpec().isSessionExists();
            } catch (IllegalStateException e) {
                return false;
            }
        }
    }
}
