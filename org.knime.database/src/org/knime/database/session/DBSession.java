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

package org.knime.database.session;

import java.util.Optional;

import org.knime.core.node.ExecutionMonitor;
import org.knime.database.DBComponentNotFoundException;
import org.knime.database.DBTypeProvider;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriver;
import org.knime.database.function.aggregation.DBAggregationFunctionSet;
import org.knime.database.session.impl.DefaultDBMetadata;

/**
 * Main entry point to work with a DB. Bundles all interfaces that are necessary to work with the DB.
 *
 * @author Tobias Koetter
 */
public interface DBSession extends DBTypeProvider {
    /**
     * Gets a database agent of the argument type.
     *
     * @param <T> the interface type of the agent.
     * @param type the {@link Class} representing the agent interface type.
     * @return an implementation of the agent type.
     * @throws DBComponentNotFoundException if no registered factory is found for this session's database type and the
     *             argument type.
     * @throws IllegalArgumentException if {@code type} is not an {@linkplain Class#isInterface() interface}.
     * @throws NullPointerException if {@code type} is {@code null}.
     */
    <T> T getAgent(Class<T> type);

    /**
     * Gets the aggregation functions for the database.
     *
     * @return the {@link DBAggregationFunctionSet} for the database.
     */
    DBAggregationFunctionSet getAggregationFunctions();

    /**
     * Gets the meta data for the database.
     *
     * @return the {@link DBMetadata} for the database.
     * @since 4.6
     */
    default DBMetadata getMetadata() {
        return new DefaultDBMetadata(getSQLFunctions(), getSQLKeywords(), false, false);
    }

    /**
     * Gets an array of SQL functions available with this database.
     *
     * @return the array of SQL functions supported by this database
     * @deprecated use {@link #getMetadata()} instead
     */
    @Deprecated
    String[] getSQLFunctions();

    /**
     * Gets an array of all of this database's SQL keywords
     * that are NOT also SQL:2003 keywords.
     *
     * @return the list of this database's keywords that are not also
     *         SQL:2003 keywords
     * @deprecated use {@link #getMetadata()} instead
     */
    @Deprecated
    String[] getSQLKeywords();

    /**
     * Gets the settings {@linkplain Attribute attribute} {@linkplain AttributeValueRepository values}.
     *
     * @return a {@linkplain AttributeValueRepository repository} of {@linkplain Attribute attribute} values.
     */
    AttributeValueRepository getAttributeValues();

    /**
     * Gets the provider of database connections.
     *
     * @return a {@link ConnectionProvider} implementation.
     */
    ConnectionProvider getConnectionProvider();

    /**
     * Gets the {@link DBSQLDialect} that provides low-level methods for creating SQL statements and fragments
     * e.g.&nbsp;a select statement or delimited identifiers.
     *
     * @return a {@link DBSQLDialect} implementation.
     */
    DBSQLDialect getDialect();

    /**
     * Gets an object representing the database driver that is being used by this session.
     * <p>
     * The returned driver's {@linkplain DBDriver#getDriverDefinition() definition} may be different from the definition
     * {@linkplain DBSessionInformation#getDriverDefinition() obtainable from} {@linkplain #getSessionInformation() the
     * session information}. This can happen e.g. when the definition loaded as part of the session information does not
     * match the definition of the driver currently associated with the same ID, or if no driver could be found with the
     * stored ID and the latest driver compatible with the database type is being used.
     * </p>
     *
     * @return a {@link DBDriver} implementation.
     */
    DBDriver getDriver();

    /**
     * Gets the unique ID of this {@link DBSession}.
     *
     * @return the unique ID of this {@link DBSession}.
     * @see DBSessionInformation#getID()
     */
    DBSessionID getID();

    /**
     * Gets the ID of the parent of this session, if it has a parent session.
     *
     *
     * @return {@linkplain Optional optionally} the {@linkplain DBSessionID ID} of this session's parent session,
     *         otherwise {@linkplain Optional#empty() empty}.
     */
    Optional<DBSessionID> getParentId();

    /**
     * Gets the session related information.
     *
     * @return the {@link DBSessionInformation} object containing the session related information.
     */
    DBSessionInformation getSessionInformation();

    /**
     * Gets whether a database agent is available for the argument type.
     *
     * @param type the {@link Class} representing the agent interface type.
     * @return {@code true} iff an implementation of the agent type is available.
     * @throws IllegalArgumentException if {@code type} is not an {@linkplain Class#isInterface() interface}.
     * @throws NullPointerException if {@code type} is {@code null}.
     */
    boolean hasAgent(Class<?> type);

    /**
     * Validate this session and throw an {@link IllegalStateException} if the connection to database cannot be
     * established.
     *
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @throws IllegalStateException if this session is invalid.
     * @throws NullPointerException if {@code monitor} is {@code null}.
     */
    void validate(ExecutionMonitor monitor) throws IllegalStateException;

}
