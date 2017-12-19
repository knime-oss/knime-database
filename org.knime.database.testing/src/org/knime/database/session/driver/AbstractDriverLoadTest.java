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

package org.knime.database.session.driver;

import org.knime.database.api.session.driver.DriverRegistry;
import org.knime.database.session.driver.DefaultDriverRegistry;
import org.knime.database.testing.framework.AbstractTest;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class AbstractDriverLoadTest extends AbstractTest {

	protected static final DriverRegistry DRIVER_REGISTRY = DefaultDriverRegistry.getInstance();

}
