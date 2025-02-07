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
package org.knime.database.connection;

import static java.util.Objects.requireNonNull;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES;

import java.sql.Connection;
import java.sql.Driver;
import java.sql.SQLException;
import java.util.Optional;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.VariableContext;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.util.DerivableProperties;

/**
 * Controller that contains data for, and implements database connection management operations.
 *
 * @author Noemi Balassa
 */
public abstract class DBConnectionController {

    private static final String NULL_JDBC_PROPERTIES_MESSAGE =
        "attributeValues[" + ATTRIBUTE_JDBC_PROPERTIES.getId() + ']';

    /**
     * Constructs a {@link DBConnectionController} object.
     */
    protected DBConnectionController() {
        // Visibility.
    }

    /**
     * Gets the optional description of the connection this controller can create. The result may be used e.g. for
     * logging purposes, thus it must not contain any sensitive information.
     *
     * @return a connection description string or {@code null}.
     */
    public abstract String getConnectionDescription();

    /**
     * Gets a controller object if it is accessible as the given type.
     * <p>
     * The default implementation of this method always returns {@linkplain Optional#empty() empty}.
     * </p>
     * <p>
     * Overridden implementations may return this controller object, surrogate objects, and/or any related object
     * depending on the given argument. E.g. if {@code controllerType} is an interface, the
     * {@link DBConnectionController} subclass may implement the interface and return {@code this}, or a separate object
     * implementing the interface may be returned to prevent direct access to the subclass instance. An implementation
     * of this method may also return field values based on their distinctive types.
     * </p>
     *
     * @param <T> the type of the connection controller object to get.
     * @param controllerType the class object representing the type of the requested connection controller object.
     * @return {@linkplain Optional optionally} an object of type {@code T} or {@linkplain Optional#empty() empty}.
     */
    public <T> Optional<T> getController(final Class<? extends T> controllerType) {
        return Optional.empty();
    }

    /**
     * Saves the internals of this database connection management controller.
     *
     * @param settings the settings to save to.
     * @throws NullPointerException if {@code settings} is {@code null}.
     */
    public abstract void saveInternalsTo(NodeSettingsWO settings);

    /**
     * Creates a database connection.
     *
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     * @param driver the database driver to create the connection with.
     * @param variableContext the provider of the currently available variables.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @return a {@link Connection} object.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if an error occurs during the creation of the connection.
     */
    protected abstract Connection createConnection(AttributeValueRepository attributeValues, Driver driver,
        VariableContext variableContext, ExecutionMonitor monitor) throws CanceledExecutionException, SQLException;

    /**
     * Gets the derivable JDBC properties from an attribute value repository.
     * <p>
     * If this method is called with the {@code attributeValues} argument of
     * {@link #createConnection(AttributeValueRepository, Driver, VariableContext, ExecutionMonitor)}, when that method
     * is invoked by the database framework, then there always is a result and no {@link NullPointerException} is
     * thrown.
     * </p>
     *
     * @param attributeValues the value repository to get the value of the corresponding attribute from.
     * @return a {@link DerivableProperties} object.
     * @throws IllegalArgumentException if JDBC properties attribute is not defined in {@code attributeValues}, or
     *             {@code attributeValues} has an incompatible definition of the attribute.
     * @throws IllegalStateException if the corresponding value cannot be converted to {@link DerivableProperties}.
     * @throws NullPointerException if {@code attributeValues} or the corresponding attribute value is {@code null}.
     */
    protected DerivableProperties getDerivableJdbcProperties(final AttributeValueRepository attributeValues) {
        return requireNonNull(requireNonNull(attributeValues, "attributeValues").get(ATTRIBUTE_JDBC_PROPERTIES),
            NULL_JDBC_PROPERTIES_MESSAGE);
    }

    /**
     * Prepares the driver to be passed to
     * {@link #createConnection(AttributeValueRepository, Driver, VariableContext, ExecutionMonitor)}.
     * <p>
     * The default implementation of this method returns the argument without any changes. Subclasses may override this
     * method to initialize, store, or wrap the driver, instead of requiring the implementations of
     * {@link #createConnection(AttributeValueRepository, Driver, VariableContext, ExecutionMonitor)} to always repeat
     * the procedure.
     * </p>
     *
     * @param driver the native driver to be used for creating a connection by
     *            {@link #createConnection(AttributeValueRepository, Driver, VariableContext, ExecutionMonitor)}.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @return a {@link Driver} prepared for creating a connection.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if an error occurs during the preparation of the driver.
     */
    protected Driver prepareDriver(final Driver driver, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        return driver;
    }

    /**
     * Is called when the corresponding DB session is destroyed and can be used to cleanup any resources the
     * {@link DBConnectionController} has created and maintained during session creation.
     */
    public void cleanup() {
        //override if needed
    }

}
