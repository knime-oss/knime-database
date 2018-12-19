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

package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.HOST;
import static org.knime.database.testing.framework.DBProperties.PORT;

import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.DBValidator;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.Database.DatabaseBuilder;
import org.knime.database.testing.framework.Database.RemoteDatabaseBuilder;

/**
 * Abstract database builder implementation for client-server databases.
 * 
 * @param <B> the type of the {@link DatabaseBuilder}
 * @param <D> the type of the {@link Database}
 * @param <V> the type of the {@link DBValidator}
 * 
 * @author Viktor Buria
 */
abstract class AbstractRemoteBuilder<B extends RemoteDatabaseBuilder<B, D>, D extends Database<V>, V extends DBValidator>
    extends AbstractBuilder<B, D, V> implements RemoteDatabaseBuilder<B, D> {

    private String m_host;

    private int m_port;

    /**
     * Constructs an {@link AbstractRemoteBuilder} object.
     *
     * @param type the {@link DBType}
     * @param dialect the {@link DBSQLDialect} ID
     * @param driver the {@link DBDriverWrapper} ID
     * 
     */
    AbstractRemoteBuilder(final DBType type, final String dialect, final String driver) {
        super(type, dialect, driver);

        withHost(DBProperties.get(HOST, getId()));
        withPort(Integer.parseInt(DBProperties.get(PORT, getId())));
    }

    /**
     * @return the database host
     */
    protected String getHost() {
        return m_host;
    }

    /**
     * @return the database port
     */
    protected int getPort() {
        return m_port;
    }

    @Override
    public B withHost(final String host) {
        m_host = Objects.requireNonNull(host, "host");
        return self();
    }

    @Override
    public B withPort(final int port) {
        m_port = port;
        return self();
    }

    @SuppressWarnings("unchecked")
    private B self() {
        return (B)this;
    }

}
