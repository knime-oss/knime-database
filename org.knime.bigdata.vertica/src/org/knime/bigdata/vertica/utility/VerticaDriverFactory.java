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
 *   Created on 20.05.2016 by koetter
 */
package org.knime.bigdata.vertica.utility;

import org.knime.core.node.port.database.connection.DefaultDBDriverFactory;

/**
 *
 * @author Tobias Koetter, KNIME.com
 */
public class VerticaDriverFactory extends DefaultDBDriverFactory {

    /**Driver class name.*/
    public static final String DRIVER = "com.vertica.jdbc.Driver";

    /**Constructor.*/
    VerticaDriverFactory() {
        super(DRIVER, "org.knime.bigdata.vertica", new String[] {
            "lib/vertica-jdk5-6.1.3-0.jar"
        });
    }
}
