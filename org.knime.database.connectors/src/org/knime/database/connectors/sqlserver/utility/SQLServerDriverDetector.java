/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 *
 * History
 *   Created on Jul 26, 2016 by sascha
 */
package org.knime.database.connectors.sqlserver.utility;

import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.database.DatabaseUtility;

/**
 * Detects registered SQL Server Drivers
 *
 * @author Ole Ostergaard, KNIME.com
 */
public class SQLServerDriverDetector {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(SQLServerDriverDetector.class);

    private static final String MS_DRIVER_NAME = "com.microsoft.sqlserver.jdbc.SQLServerDriver";

    /**
     * Searches for drivers and returns preferred driver to use (external drivers are preferred).
     *
     * @return the driver class name of the preferred driver to use.
     */
    public static String getDriverName() {
        String driverName;

        if (msDriverAvailable()) {
            driverName = MS_DRIVER_NAME;
            LOGGER.debug("Using Microsoft SQL Server Driver: " + driverName);

        } else {
            driverName = SQLServerUtility.DRIVER;
            LOGGER.debug("Using open source SQL Server Driver: " + driverName);
        }

        return driverName;
    }

    /**
     * Maps the driver name to a pretty String represenation for dialogs
     *
     * @param driverName the driver's name that should be mapped to it's pretty representation
     * @return a pretty driver name for display purposes
     */
    public static String mapToPrettyDriverName(final String driverName) {
        if (driverName.equals(MS_DRIVER_NAME)) {
            return String.format("Microsoft SQL Server Driver (%s)", driverName);
        } else if (driverName.equals(SQLServerUtility.DRIVER)) {
            return String.format("Open-Source SQL Server Driver (%s)", driverName);
        } else {
            return driverName;
        }
    }

    /**
     * Returns whether or not the proprietary sql server driver has been registered
     *
     * @return <code>true</code> if the microsoft driver has been registered
     */
    public static boolean msDriverAvailable() {
        return DatabaseUtility.getJDBCDriverClasses().contains(MS_DRIVER_NAME);
    }
}
