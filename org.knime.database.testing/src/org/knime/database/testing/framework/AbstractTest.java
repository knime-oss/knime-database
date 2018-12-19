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

package org.knime.database.testing.framework;

import org.junit.Rule;
import org.junit.rules.TestRule;
import org.junit.rules.TestWatcher;
import org.junit.runner.Description;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeLogger.LEVEL;

/**
 * A base class any unit tests to add an extra logging capabilities.
 * 
 * @author Viktor Buria
 */
public abstract class AbstractTest {

    static {
        NodeLogger.setAppenderLevelRange(NodeLogger.STDOUT_APPENDER, LEVEL.DEBUG, LEVEL.INFO);
        NodeLogger.setAppenderLevelRange(NodeLogger.STDERR_APPENDER, LEVEL.WARN, LEVEL.FATAL);
    }

    private final NodeLogger m_logger = NodeLogger.getLogger(this.getClass());

    /**
     * @return the Node logger
     */
    protected NodeLogger getLogger() {
        return m_logger;
    }

    /**
     * A JUnit rule to log a test method name.
     */
    @Rule
    public final TestRule m_testWatcher = new TestWatcher() {
        @Override
        protected void starting(final Description description) {
            m_logger.infoWithFormat("");
            m_logger.infoWithFormat("Testing ... %s", description.getMethodName());
            m_logger.infoWithFormat("");
        }
    };

}
