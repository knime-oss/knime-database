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

package org.knime.database.extension.msaccess.node.connector;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.Set;
import java.util.function.Supplier;

import org.eclipse.core.runtime.FileLocator;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.node.connector.file.FileDBConnectorNodeModel;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

/**
 * A node model for the <em>MS Access connector node</em>.
 *
 * @author Gal Rubinstein
 */
public class MSAccessConnectorNodeModel extends FileDBConnectorNodeModel<MSAccessConnectorSettings> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(MSAccessConnectorNodeModel.class);

    private static final String PATH_PREFIX = "lib/msaccess/codec/";

    static final Set<String> CODEC_FILES = Set.of(PATH_PREFIX + "FastInfoset-1.2.16.jar",
        PATH_PREFIX + "istack-commons-runtime-3.0.8.jar",
        PATH_PREFIX + "jakarta.activation-api-1.2.1.jar",
        PATH_PREFIX + "jakarta.xml.bind-api-2.3.2.jar",
        PATH_PREFIX + "jaxb-runtime-2.3.2.jar",
        PATH_PREFIX + "org.knime.database.extensions.msaccess.codec-1.0.1.jar",
        PATH_PREFIX + "stax-ex-1.8.1.jar",
        PATH_PREFIX + "txw2-2.3.2.jar");

    /**
     * Constructs a {@link MSAccessConnectorNodeModel} object.
     *
     * @param dbPath the file path to the db file to read from otherwise {@code null}
     */
    public MSAccessConnectorNodeModel(final String dbPath) {
        super(new MSAccessConnectorSettings(dbPath));
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        final var resultSpecs = super.configure(inSpecs);
        loadDriverDependencyFiles();
        return resultSpecs;
    }

    private void loadDriverDependencyFiles() {
        final var driverId = getSettings().getDriver();
        loadDriverDependencyFiles(driverId, () -> FrameworkUtil.getBundle(getClass()));
    }

    static void loadDriverDependencyFiles(final String driverId, final Supplier<Bundle> bundleSupplier) {
        final var optDriverWrapper = DBDriverRegistry.getInstance().getDriver(driverId);

        if (optDriverWrapper.isEmpty()) {
            LOGGER.warn("Microsoft Access JDBC Driver with id " + driverId + " not found.");
            return;
        }
        try {
            final var driverWrapper = optDriverWrapper.get();
            final var method = URLClassLoader.class.getDeclaredMethod("addURL", URL.class);
            method.setAccessible(true); // NOSONAR

            final var bundle = bundleSupplier.get();
            final var classLoader = driverWrapper.getClassLoader();

            for (final var file : CODEC_FILES) {
                final var sdkURL = FileLocator.find(bundle, new org.eclipse.core.runtime.Path(file), null);
                method.invoke(classLoader, sdkURL);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Error when adding Microsoft Access "
                + "JDBC driver codec dependencies to driver classLoader " + e.getMessage());
        }
    }

    @Override
    protected DBConnectionController createConnectionController(final NodeSettingsRO internalSettings)
        throws InvalidSettingsException {
        return new MSAccessDBConnectionController(internalSettings, getCredentialsProvider());
    }

    /**
     * Creates a {@linkplain DBConnectionController} from the given {@link MSAccessConnectorSettings}.
     * @since 5.1
     */
    @Override
    protected DBConnectionController createConnectionController(final MSAccessConnectorSettings settings)
            throws InvalidSettingsException {
        final var authentication = settings.getAuthenticationModel();
        final var credentialsProvider = getCredentialsProvider();

        return new MSAccessDBConnectionController(settings.getDBUrl(),
            authentication.getAuthenticationType(), authentication.getPassword(credentialsProvider),
            authentication.getCredential(), credentialsProvider);
    }
}
