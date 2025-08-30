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

import java.util.List;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.webui.node.dialog.defaultdialog.setting.dbtableselection.DBTableSelection;
import org.knime.node.parameters.migration.ConfigMigration;
import org.knime.node.parameters.migration.NodeParametersMigration;

/**
 * Default migration for Table Selection.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DBTableMigration implements NodeParametersMigration<DBTableSelection> {

    private static final String DEFAULT_PARENT_KEY = "dbTable";

    private static final String DEFAULT_TABLE_KEY = "table";

    private static final String DEFAULT_SCHEMA_KEY = "schema";

    private static final String DEFAULT_DATABASE_KEY = "database";

    private final String m_usedParentKey;

    private final String m_usedTableKey;

    private final String m_usedSchemaKey;

    private final String m_usedDatabaseKey;

    /**
     * Default constructor for the DB table migration, using default parameters for all keys and subkeys.
     */
    public DBTableMigration() {
        this(DEFAULT_PARENT_KEY);
    }

    /**
     * Constructor for the DB table migration, using default parameters for all subkeys, but allows to set a parent key.
     *
     * @param parentKey the parent key to use for the DB table selection.
     */
    public DBTableMigration(final String parentKey) {
        this(parentKey, DEFAULT_TABLE_KEY, DEFAULT_SCHEMA_KEY, DEFAULT_DATABASE_KEY);
    }

    /**
     * Constructor for the DB table migration, allowing to set all keys and subkeys.
     *
     * @param parentKey the key for the section that contains the DB table selection.
     * @param tableKey the key for the table selection within the parent section.
     * @param schemaKey the key for the schema selection within the parent section.
     * @param databaseKey the key for the database selection within the parent section.
     */
    public DBTableMigration(final String parentKey, final String tableKey, final String schemaKey,
        final String databaseKey) {
        m_usedParentKey = parentKey;
        m_usedTableKey = tableKey;
        m_usedSchemaKey = schemaKey;
        m_usedDatabaseKey = databaseKey;
    }

    private DBTableSelection load(final NodeSettingsRO settings) throws InvalidSettingsException {
        final var config = settings.getConfig(m_usedParentKey);
        return new DBTableSelection( //
            config.getString(m_usedDatabaseKey, ""), //
            config.getString(m_usedSchemaKey), //
            config.getString(m_usedTableKey) //
        );
    }

    @Override
    public List<ConfigMigration<DBTableSelection>> getConfigMigrations() {
        return List.of(//
            ConfigMigration.builder(this::load) //
                .withDeprecatedConfigPath(m_usedParentKey) //
                .build());
    }
}
