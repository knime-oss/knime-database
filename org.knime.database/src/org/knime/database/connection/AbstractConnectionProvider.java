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
package org.knime.database.connection;

import static java.util.Objects.requireNonNull;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_INIT_STATEMENT;

import java.sql.Connection;
import java.sql.Driver;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.util.ContextProperties;
import org.knime.database.VariableContext;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeValueRepository;

/**
 * Abstract base class for connection providers, which lets subclasses create connections using a
 * {@link DBConnectionController}.
 *
 * @author Noemi Balassa
 */
public abstract class AbstractConnectionProvider implements ConnectionProvider {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(AbstractConnectionProvider.class);

    private static final Pattern CONTEXT_MATCHER = Pattern.compile("\\$\\{(context\\.[^}]+)\\}");

    /**
     * Creates a database connection.
     *
     * @param controller the {@link DBConnectionController} to pass the other arguments to, and received the connection
     *            from.
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     * @param driver the database driver to create the connection with.
     * @param variableContext the provider of the currently available variables.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @return a {@link Connection} object.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws NullPointerException if any of the arguments is {@code null}.
     * @throws SQLException if an error occurs during the creation of the connection.
     */
    protected static Connection createConnection(final DBConnectionController controller,
        final AttributeValueRepository attributeValues, final Driver driver, final VariableContext variableContext,
        final ExecutionMonitor monitor) throws CanceledExecutionException, SQLException {
        requireNonNull(controller, "controller");
        requireNonNull(attributeValues, "attributeValues");
        requireNonNull(driver, "driver");
        requireNonNull(variableContext, "variableContext");
        requireNonNull(monitor, "monitor");
        //get the init statement prior opening the connection to be sure that it does not throw any exception
        final String initStatement = resolveInitStatement(attributeValues.get(ATTRIBUTE_INIT_STATEMENT));
        @SuppressWarnings("resource")
        final Connection connection = controller.createConnection(attributeValues,
            requireNonNull(controller.prepareDriver(driver, monitor), "prepared driver"), variableContext, monitor);
        if (initStatement != null) {
            try (Statement stmt = connection.createStatement()) {
                LOGGER.debug("Executing initlialization statement");
                stmt.execute(initStatement);
            } catch (Exception ex) {
                final String msg =
                    "Error executing database connection initialization statement. Closing database connection.";
                LOGGER.error(msg, ex);
                if (connection != null) {
                    connection.close();
                }
                throw new SQLException(msg, ex);
            }
        }
        return connection;
    }

    /**
     * Resolves the optional initialization statement by checking if it contains any {@link ContextProperties} which
     * need resolving.
     *
     * @param stmt the statement to check for any {@link ContextProperties} or <code>null</code> or blank if none
     * should be used
     * @return he resolved statement or <code>null</code> if the input was <code>null</code> or blank
     * @since 4.5
     */
    protected static String resolveInitStatement(final String stmt) {
        if (stmt == null || stmt.isBlank()) {
            return null;
        }
        try {
            final Matcher m = CONTEXT_MATCHER.matcher(stmt);
            final StringBuilder sb = new StringBuilder();
            while (m.find()) {
                final String contextVar = m.group(1);
                //replace all \ with \\ since \ is removed by the appendReplacement method
                final String contextVal = ContextProperties.extractContextProperty(contextVar).replace("\\", "\\\\");
                if (contextVal != null) {
                    m.appendReplacement(sb, contextVal);
                }
            }
            m.appendTail(sb);
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException(
                "Error parsing database connection initialization statement: " + ex.getMessage(), ex);
        }
    }
}
