/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.extension.h2.node.connector;

import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.database.node.connector.generic.DBConnectorNodeMigrationRule.migrateCommonLegacyFileConnectorSettings;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.database.DBType;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.extension.h2.H2;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.node.connector.file.FileDBConnectorHelper;
import org.knime.node.workflow.migration.MigrationException;
import org.knime.node.workflow.migration.MigrationNodeMatchResult;
import org.knime.node.workflow.migration.NodeMigrationAction;
import org.knime.node.workflow.migration.NodeMigrationRule;
import org.knime.node.workflow.migration.NodeSettingsMigrationManager;
import org.knime.node.workflow.migration.model.MigrationNode;

/**
 * Node migration rule for the <em>H2 Connector</em> node.
 *
 * @author Noemi Balassa
 */
public class H2DBConnectorNodeMigrationRule extends NodeMigrationRule {

    private static final String[] FILE_EXTENSIONS_TO_REMOVE = {".h2.db", ".mv.db"};

    private static final String IN_MEMORY_PATH_PREFIX = "mem:";

    private static final String URL_PREFIX = "jdbc:h2:";

    @Override
    protected Class<? extends NodeFactory<?>> getReplacementNodeFactoryClass(final MigrationNode migrationNode,
        final MigrationNodeMatchResult matchResult) {
        return H2DBConnectorNodeFactory.class;
    }

    @Override
    protected MigrationNodeMatchResult match(final MigrationNode migrationNode) {
        return MigrationNodeMatchResult.of(migrationNode, "org.knime.database.connectors.h2.H2ConnectorNodeFactory"
            .equals(migrationNode.getOriginalNodeFactoryClassName()) ? NodeMigrationAction.REPLACE : null);
    }

    @Override
    protected void migrate(final MigrationNode migrationNode, final MigrationNodeMatchResult matchResult)
        throws MigrationException {
        try {
            final DBType dbType = H2.DB_TYPE;
            final NodeSettingsMigrationManager settingsManager = createSettingsManager(migrationNode);
            migrateCommonLegacyFileConnectorSettings(settingsManager, "h2-connection", dbType,
                DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(dbType).getId(),
                DBDriverRegistry.getInstance().getLatestDriver(dbType).getDriverDefinition().getId(),
                legacyPath -> legacyPath.startsWith(IN_MEMORY_PATH_PREFIX)
                    ? DBLocationType.IN_MEMORY : DBLocationType.FILE,
                legacyPath -> legacyPath.substring(IN_MEMORY_PATH_PREFIX.length()),
                legacyPath -> isBlank(legacyPath) ? null
                    : URL_PREFIX.concat(legacyPath.startsWith(IN_MEMORY_PATH_PREFIX) ? legacyPath
                        : FileDBConnectorHelper.computeDatabasePath(legacyPath, FILE_EXTENSIONS_TO_REMOVE)));
        } catch (final InvalidSettingsException invalidSettingsException) {
            throw new MigrationException(invalidSettingsException.getMessage(), invalidSettingsException);
        }
        associateEveryOriginalPortWithNew(migrationNode);
    }

}
