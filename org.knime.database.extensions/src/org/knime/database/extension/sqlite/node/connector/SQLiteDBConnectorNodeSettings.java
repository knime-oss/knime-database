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
 *   May 19, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.extension.sqlite.node.connector;

import org.knime.core.webui.node.dialog.defaultdialog.internal.file.FileReaderWidget;
import org.knime.core.webui.node.dialog.defaultdialog.internal.file.FileSystemOption;
import org.knime.core.webui.node.dialog.defaultdialog.internal.file.WithFileSystem;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.extension.sqlite.node.connector.SQLiteDBConnectorNodeSettings.ConnectorModification;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils.DBDialectChoicesProvider;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils.DBDriverChoicesProvider;
import org.knime.database.node.connector.SpecificDBConnectorNodeSettings;
import org.knime.database.node.connector.file.FileDBConnectorHelper;
import org.knime.database.node.connector.file.FileDBConnectorHelper.LocationType;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.updates.Effect;
import org.knime.node.parameters.updates.Effect.EffectType;
import org.knime.node.parameters.updates.EffectPredicate;
import org.knime.node.parameters.updates.EffectPredicateProvider;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.choices.ValueSwitchWidget;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.6
 */
@SuppressWarnings("restriction")
@Modification(ConnectorModification.class)
public class SQLiteDBConnectorNodeSettings extends SpecificDBConnectorNodeSettings {

    SQLiteDBConnectorNodeSettings() {
        super(SQLite.DB_TYPE);
    }

    static final class ConnectorModification extends ChoicesProviderModification {

        @Override
        protected Class<? extends DBDialectChoicesProvider> getDialectProvider() {
            return SQLiteDBDialectChoicesProvider.class;
        }

        @Override
        protected Class<? extends DBDriverChoicesProvider> getDriverProvider() {
            return SQLiteDBDriverChoicesProvider.class;
        }

        @Override
        protected String getJDBCDescription() {
            return """
                    This tab allows you to define JDBC driver connection parameter. The value of a parameter can be a \
                    constant, credential user, credential password or KNIME URL.
                    For more information about the supported driver properties see the <a href="https://www.sqlite.org\
                    /docs.html">SQLite documentation</a>.
                    """;
        }
    }

    static final class SQLiteDBDialectChoicesProvider extends DBDialectChoicesProvider {
        SQLiteDBDialectChoicesProvider() {
            super(SQLite.DB_TYPE, true);
        }
    }

    static final class SQLiteDBDriverChoicesProvider extends DBDriverChoicesProvider {
        protected SQLiteDBDriverChoicesProvider() {
            super(SQLite.DB_TYPE);
        }
    }

    interface LocationTypeRef extends ParameterReference<LocationType> {
    }

    static final class IsPathLocation implements EffectPredicateProvider {
        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.getEnum(LocationTypeRef.class).isOneOf(LocationType.PATH);
        }
    }

    static final class IsInMemoryLocation implements EffectPredicateProvider {
        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.getEnum(LocationTypeRef.class).isOneOf(LocationType.IN_MEMORY);
        }
    }

    @Widget(title = FileDBConnectorHelper.LOCATION_TYPE_TITLE,
        description = FileDBConnectorHelper.LOCATION_TYPE_DESCRIPTION)
    @ValueSwitchWidget
    @ValueReference(LocationTypeRef.class)
    @Layout(LocationSection.class)
    LocationType m_locationType = LocationType.IN_MEMORY;

    @Widget(title = "Path",
        description = "The path to the SQLite database file. The corresponding driver URL template variable is file.")
    @Effect(predicate = IsPathLocation.class, type = EffectType.SHOW)
    @Layout(LocationSection.class)
    @FileReaderWidget(fileExtensions = {"sqlite", "sqlite3", "db", "sdb", "sl"})
    @WithFileSystem(FileSystemOption.LOCAL)
    String m_dbPath = "";

    @Widget(title = "Database name",
        description = "The in-memory SQLite database name. The corresponding driver URL template variable is database.")
    @Effect(predicate = IsInMemoryLocation.class, type = EffectType.SHOW)
    @Layout(LocationSection.class)
    String m_inMemoryName = "temporary";
}
