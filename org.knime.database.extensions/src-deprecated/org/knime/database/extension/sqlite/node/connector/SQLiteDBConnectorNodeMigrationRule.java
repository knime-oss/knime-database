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

package org.knime.database.extension.sqlite.node.connector;

import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.database.node.component.attribute.Attributes.saveAttributeValues;
import static org.knime.database.node.connector.generic.DBConnectorNodeMigrationRule.extractAttributeValues;
import static org.knime.database.node.connector.generic.DBConnectorNodeMigrationRule.migrateCommonLegacyFileConnectorSettings;
import static org.knime.workflow.migration.util.NodeSettingsMigrationUtilities.getOrAddNodeSettings;

import java.io.Serializable;
import java.util.Map;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.DBType;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.node.connector.file.FileDBConnectorHelper;
import org.knime.workflow.migration.MigrationException;
import org.knime.workflow.migration.MigrationNodeMatchResult;
import org.knime.workflow.migration.NodeMigrationAction;
import org.knime.workflow.migration.NodeMigrationRule;
import org.knime.workflow.migration.NodeSettingsMigrationManager;
import org.knime.workflow.migration.model.MigrationNode;

/**
 * Node migration rule for the <em>SQLite Connector</em> node.
 *
 * @deprecated This class is deprecated.
 * @author Noemi Balassa
 */
@Deprecated
public class SQLiteDBConnectorNodeMigrationRule extends NodeMigrationRule {

    private static final String IN_MEMORY_PATH_PREFIX = "file:";

    private static final String IN_MEMORY_PATH_QUERY = "?mode=memory&cache=shared";

    private static final String URL_PREFIX = "jdbc:sqlite:";

    private static boolean inMemory(final String legacyPath) {
        return !isBlank(legacyPath) && legacyPath.startsWith(IN_MEMORY_PATH_PREFIX)
            && legacyPath.endsWith(IN_MEMORY_PATH_QUERY);
    }

    /**
     * {@inheritDoc}
     *
     * @since 4.1
     */
    @Override
    protected Class<? extends NodeFactory<?>> getReplacementNodeFactoryClass(final MigrationNode migrationNode,
        final MigrationNodeMatchResult matchResult) {
        return SQLiteDBConnectorNodeFactory.class;
    }

    /**
     * {@inheritDoc}
     *
     * @since 4.1
     */
    @Override
    protected MigrationNodeMatchResult match(final MigrationNode migrationNode) {
        return MigrationNodeMatchResult.of(migrationNode,
            "org.knime.database.connectors.sqlite.SQLiteConnectorNodeFactory"
                .equals(migrationNode.getOriginalNodeFactoryClassName()) ? NodeMigrationAction.REPLACE : null);
    }

    /**
     * {@inheritDoc}
     *
     * @since 4.1
     */
    @Override
    protected void migrate(final MigrationNode migrationNode, final MigrationNodeMatchResult matchResult)
        throws MigrationException {
        try {
            final DBType dbType = SQLite.DB_TYPE;
            final NodeSettingsMigrationManager settingsManager = createSettingsManager(migrationNode);
            migrateCommonLegacyFileConnectorSettings(settingsManager, "sqlite-connection", dbType,
                legacyPath -> inMemory(legacyPath) ? DBLocationType.IN_MEMORY : DBLocationType.FILE,
                legacyPath -> legacyPath.substring(IN_MEMORY_PATH_PREFIX.length(),
                    legacyPath.length() - IN_MEMORY_PATH_QUERY.length()),
                legacyPath -> isBlank(legacyPath) ? null : URL_PREFIX.concat(
                    inMemory(legacyPath) ? legacyPath : FileDBConnectorHelper.computeDatabasePath(legacyPath, null)));
            final NodeSettingsRO legacyModelSettings = settingsManager.getSourceModelSettings();
            final NodeSettingsWO newModelSettings = settingsManager.getDestinationModelSettings();
            final Map<String, Serializable> attributeValues = extractAttributeValues(legacyModelSettings);
            //The former MySQL StatementManipulator only quoted if the identifier contained a space
            attributeValues.put(SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_DELIMITING_ONLY_SPACES.getId(), true);
            saveAttributeValues(attributeValues, getOrAddNodeSettings(newModelSettings, "session_info", "attributes"));
        } catch (final InvalidSettingsException invalidSettingsException) {
            throw new MigrationException(invalidSettingsException.getMessage(), invalidSettingsException);
        }
        associateEveryOriginalPortWithNew(migrationNode);
    }

}
