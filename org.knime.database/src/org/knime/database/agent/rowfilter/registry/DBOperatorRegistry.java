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

package org.knime.database.agent.rowfilter.registry;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.knime.base.data.filter.row.dialog.DateTimeOperatorRegistry;
import org.knime.base.data.filter.row.dialog.OperatorPanel;
import org.knime.base.data.filter.row.dialog.OperatorValidation;
import org.knime.base.data.filter.row.dialog.model.Operator;
import org.knime.base.data.filter.row.dialog.registry.AbstractOperatorRegistry;
import org.knime.base.data.filter.row.dialog.registry.OperatorKey;
import org.knime.base.data.filter.row.dialog.registry.OperatorRegistry;
import org.knime.core.data.DataType;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.agent.rowfilter.function.DBOperatorFunction;
import org.knime.database.util.ExtensionPoints;

/**
 * Implementation of the {@link OperatorRegistry} interface for the database Row Filter.
 *
 * @author Viktor Buria
 */
public final class DBOperatorRegistry extends AbstractOperatorRegistry<DBOperatorFunction>
    implements DateTimeOperatorRegistry<DBOperatorFunction> {

    private static final String EXTENSION_POINT_ATTRIBUTE_INITIALIZER = "initializer";

    private static final String EXTENSION_POINT_ID = "org.knime.database.RowFilter";

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBOperatorRegistry.class);

    private static final Map<DBType, DBOperatorRegistry> REGISTRIES = new HashMap<>();

    static {
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, EXTENSION_POINT_ATTRIBUTE_INITIALIZER,
            Runnable.class, (initializer, configuration) -> {
                try {
                    initializer.run();
                } catch (final Throwable throwable) {
                    LOGGER.error("Failure while running the row filter initialization performed by "
                        + configuration.getAttribute(EXTENSION_POINT_ATTRIBUTE_INITIALIZER) + ". Extension: "
                        + configuration.getDeclaringExtension().getNamespaceIdentifier(), throwable);
                }
            });
    }

    private final DBType m_dbType;

    /**
     * Gets single instance of the operator registry by database type.
     *
     * @param dbType the {@link DBType}
     * @return a single instance of the {@link DBOperatorRegistry}
     */
    public static synchronized DBOperatorRegistry getInstance(final DBType dbType) {
        Objects.requireNonNull(dbType, "dbType");
        return REGISTRIES.computeIfAbsent(dbType, key -> new DBOperatorRegistry(dbType));
    }

    /**
     * Gets single instance of the operator registry for any database type.
     *
     * @return a single instance of the {@link DBOperatorRegistry}
     */
    public static synchronized DBOperatorRegistry getDefaultInstance() {
        return REGISTRIES.computeIfAbsent(null, key -> new DBOperatorRegistry(null));
    }

    @Override
    public Optional<DBOperatorFunction> findFunction(final OperatorKey key) {
        final Optional<DBOperatorFunction> function = super.findFunction(key);
        return (!function.isPresent() && m_dbType != null) ? getDefaultInstance().findFunction(key) : function;
    }

    @Override
    public Optional<OperatorValidation> findValidation(final OperatorKey key) {
        final Optional<OperatorValidation> validation = super.findValidation(key);
        return (!validation.isPresent() && m_dbType != null) ? getDefaultInstance().findValidation(key) : validation;
    }

    @Override
    public Optional<OperatorPanel> findPanel(final OperatorKey key) {
        final Optional<OperatorPanel> panel = super.findPanel(key);
        return (!panel.isPresent() && m_dbType != null) ? getDefaultInstance().findPanel(key) : panel;
    }

    @Override
    public List<Operator> findRegisteredOperators(final DataType dataType) {
        final List<Operator> operators = super.findRegisteredOperators(dataType);
        if (m_dbType != null) {
            final List<Operator> defaultOperators = getDefaultInstance().findRegisteredOperators(dataType);
            defaultOperators.removeAll(operators);
            operators.addAll(defaultOperators);
        }
        return operators;
    }

    private DBOperatorRegistry(final DBType dbType) {
        m_dbType = dbType;
    }

}
