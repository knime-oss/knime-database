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

package org.knime.database.connectors.h2.utility;

import java.sql.Driver;

import org.apache.commons.lang3.ArrayUtils;
import org.knime.core.node.port.database.DatabaseConnectionSettings;
import org.knime.core.node.port.database.connection.DefaultDBDriverFactory;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;

/**
 * Factory for the built-in H2 driver.
 *
 * @author Tobias Koetter, KNIME.com
 */
class H2DriverFactory extends DefaultDBDriverFactory {
    static final String DRIVER = "org.h2.Driver";

    /**Constructor.*/
    H2DriverFactory() {
        super(DRIVER, ArrayUtils.EMPTY_STRING_ARRAY); // driver paths etc not used (overridden below)
    }

    /**
     * Overridden to reuse the driver already loaded by {@link DBDriverRegistry}, so that both the legacy connector
     * path and the new-style locator path share the same H2 class-loader instance. Without this, two independent
     * URLClassLoaders would be created for the same JAR, resulting in two separate H2 engine instances and an
     * {@link java.nio.channels.OverlappingFileLockException} when connecting to a file-based H2 database.
     */
    @Override
    public Driver getDriver(final DatabaseConnectionSettings settings) throws Exception {
        // should be org.knime.database.extension.deprecated.h2.H2DriverLocator.DRIVER_ID
        // but omitted here to break the dependency to enable "leaner" test builds.
        final String h2DriverId = "H2";
        return DBDriverRegistry.getInstance().getDriver(h2DriverId).map(DBDriverWrapper::getDriver)
            .orElseThrow(() -> new IllegalStateException("Legacy H2 driver not found in registry."));
    }
}
