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

package org.knime.database.agent.session;

import org.knime.core.util.Version;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.session.DBSessionParameters;
import org.knime.database.api.agent.session.DBSessionProvider;
import org.knime.database.api.agent.session.DBSessionProviderFactory;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class DefaultDBSessionProviderFactory implements DBSessionProviderFactory {

    /**
     * {@inheritDoc}
     */
    @Override
    public DBType getDBType() {
        return DBType.DEFAULT;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Version getSupportedDBVersion() {
        return new Version(1, 0, 0);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBSessionProvider createSessionProvider(final DBSessionParameters sessionParameters) {
        return DefaultDBSessionProvider.builder(getDBType(), getSupportedDBVersion(), sessionParameters).build();
    }

}
