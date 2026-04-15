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
 *   Jun 17, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector.file;

import static org.knime.database.driver.URLTemplates.VARIABLE_NAME_DATABASE;
import static org.knime.database.driver.URLTemplates.VARIABLE_NAME_FILE;
import static org.knime.database.driver.URLTemplates.VARIABLE_NAME_LOCATION;
import static org.knime.database.driver.URLTemplates.resolveDriverUrl;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_URL_TEMPLATE_IS_INVALID;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_PATH_IS_NOT_DEFINED;
import static org.knime.database.node.connector.ConnectorMessages.IN_MEMORY_DATABSE_NAME_IS_NOT_DEFINED;
import static org.knime.database.node.connector.file.FileDBConnectorHelper.computeDatabasePath;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.database.DBType;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.connector.SpecificDBConnectorNodeModel;
import org.knime.database.node.connector.SpecificDBConnectorNodeSettings;
import org.knime.database.node.connector.file.FileDBConnectorHelper.LocationType;
import org.knime.database.util.BlankTokenValueException;
import org.knime.database.util.NestedTokenException;
import org.knime.database.util.NoSuchTokenException;
import org.knime.database.util.StringTokenException;

/**
 * Base DB Connector node mode for file-based connectors.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @param <S>
 * @since 5.6
 */
@SuppressWarnings("restriction")
public abstract class FileDBConnectorNodeModel2<S extends SpecificDBConnectorNodeSettings>
    extends SpecificDBConnectorNodeModel<S> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(FileDBConnectorNodeModel2.class);

    /**
     * @param dbType
     * @param configuration
     * @param modelSettingsClass
     */
    protected FileDBConnectorNodeModel2(final DBType dbType, final WebUINodeConfiguration configuration,
        final Class<S> modelSettingsClass) {
        super(dbType, configuration, modelSettingsClass);
    }

    /**
     * @param modelSettings settings of the node
     * @param locationType type of the location
     * @param dbType type of the DB
     * @param inMemoryName name of the in-memory DB
     * @param dbPath path to the file
     * @param extensionToRemove file extension to remove
     * @return the generated url
     * @throws InvalidSettingsException
     */
    //Based on the createJdbcUrl method of {@link FileDBConnectorSettings}.
    protected String getDBUrl(final S modelSettings, final LocationType locationType, final DBType dbType,
        final String inMemoryName, final String dbPath, final Set<String> extensionToRemove)
        throws InvalidSettingsException {
        final Optional<DBDriverWrapper> driver =
            DBDriverRegistry.getInstance().getDriver(getDriverId(dbType, modelSettings));
        if (driver.isEmpty()) {
            return null;
        }
        final Map<String, String> tokenReplacements = new HashMap<>();
        if (locationType == LocationType.IN_MEMORY) {
            tokenReplacements.put(VARIABLE_NAME_DATABASE, inMemoryName);
        } else {
            tokenReplacements.put(VARIABLE_NAME_FILE, computeDatabasePath(dbPath, extensionToRemove));
        }
        final Map<String, String> variableValues = new HashMap<>(tokenReplacements);
        variableValues.put(VARIABLE_NAME_LOCATION, locationType == LocationType.IN_MEMORY ? "in-memory" : "file");
        try {
            return resolveDriverUrl(driver.get().getURLTemplate(), variableValues, tokenReplacements);
        } catch (final BlankTokenValueException exception) {
            final String token = exception.getToken();
            String message = exception.getMessage();
            if (token != null) {
                switch (token) {
                    case VARIABLE_NAME_FILE:
                        message = DATABASE_PATH_IS_NOT_DEFINED;
                        break;
                    case VARIABLE_NAME_DATABASE:
                        message = IN_MEMORY_DATABSE_NAME_IS_NOT_DEFINED;
                        break;
                    default:
                        LOGGER.codingWithFormat(
                            "There is no alternative error message for the blank mandatory token: \"%s\"", token);
                }
            }
            throw new InvalidSettingsException(message, exception);
        } catch (final NestedTokenException exception) {
            final String token = exception.getToken();
            throw new InvalidSettingsException(
                "The token " + (token == null ? null : '"' + token + '"') + " has illegally nested content.",
                exception);
        } catch (final NoSuchTokenException exception) {
            final String token = exception.getToken();
            throw new InvalidSettingsException((token == null ? null : '"' + token + '"')
                + " is not a valid driver URL template token. Please refer to the node documentation for the available"
                + " URL template tokens depending on the chosen settings.", exception);
        } catch (final StringTokenException exception) {
            throw new InvalidSettingsException(DATABASE_DRIVER_URL_TEMPLATE_IS_INVALID, exception);
        }
    }

}
