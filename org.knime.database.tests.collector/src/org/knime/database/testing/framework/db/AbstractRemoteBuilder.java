/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.HOST;
import static org.knime.database.testing.framework.DBProperties.PORT;

import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.DatabaseBuilder;
import org.knime.database.testing.framework.RemoteDatabaseBuilder;
import org.knime.database.testing.framework.validator.DBValidator;

/**
 * Abstract database builder implementation for client-server databases.
 *
 * @param <B> the type of the {@link DatabaseBuilder}
 * @param <D> the type of the {@link Database}
 * @param <V> the type of the {@link DBValidator}
 *
 * @author Viktor Buria
 */
public abstract class AbstractRemoteBuilder<B extends RemoteDatabaseBuilder<B, D>, D extends Database<V>,
    V extends DBValidator> extends AbstractBuilder<B, D, V> implements RemoteDatabaseBuilder<B, D> {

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
    protected AbstractRemoteBuilder(final DBType type, final String dialect, final String driver) {
        super(type, dialect, driver);
    }

    @Override
    public B withDBProperties(final DBProperties properties) {
        super.withDBProperties(properties);
        withHost(properties.get(HOST, getId()));
        withPort(Integer.parseInt(properties.get(PORT, getId())));
        return self();
    }

    /**
     * Gets the database host.
     *
     * @return the database host
     */
    protected String getHost() {
        return m_host;
    }

    /**
     * Gets the database port.
     *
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
