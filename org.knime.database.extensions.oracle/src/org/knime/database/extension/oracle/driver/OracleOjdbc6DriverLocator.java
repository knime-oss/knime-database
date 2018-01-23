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
 */

package org.knime.database.extension.oracle.driver;

/**
 * ojdbc6 Oracle driver locator
 *
 * @author Viktor Buria, KNIME AG, Zurich, Switzerland
 */
public class OracleOjdbc6DriverLocator extends AbstractOracleDriverLocator {

    @Override
    public String getDriverName() {
        return "ojdbc6 Oracle driver";
    }

    @Override
    public String[] getDriverFiles() {
        return new String[]{"lib/ojdbc6.jar"};
    }

}
