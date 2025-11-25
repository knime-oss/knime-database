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
package org.knime.database.node.io.load;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.core.runtime.IConfigurationElement;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.DBTypes;
import org.knime.database.util.ExtensionPoints;

/**
 * Registry for database loader dialog and model logic implementations.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.3
 */
public final class DBLoaderNodeRegistry2 {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBLoaderNodeRegistry2.class);

    private static final String EXTENSION_POINT_ATTRIBUTE_CLASS = "class";

    private static final String EXTENSION_POINT_ID = "org.knime.database.nodes.LoaderNode2";

    private static final DBLoaderNodeRegistry2 INSTANCE = new DBLoaderNodeRegistry2();

    private final Map<DBType, DBLoaderNode2Factory<?, ?>> m_implementations = new HashMap<>();

    /**
     * Gets the singleton instance of this class.
     *
     * @return the only {@link DBLoaderNodeRegistry2} instance.
     */
    public static DBLoaderNodeRegistry2 getInstance() {
        return INSTANCE;
    }

    private DBLoaderNodeRegistry2() {
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, EXTENSION_POINT_ATTRIBUTE_CLASS,
            DBLoaderNode2Factory.class, this::registerImplementation);
    }

    /**
     * Gets the {@linkplain DBLoaderNode2 implementation} of the database loader dialog and model logic for the database
     * type.
     *
     * @param dbType the database type to get the implementation for.
     * @return a registered implementation, or {@code null} if there is no implementation registered for the database
     *         type.
     */
    public DBLoaderNode2<?, ?> getImplementation(final DBType dbType) {
        return m_implementations.get(dbType).get();
    }

    /**
     * Gets the map of registered implementations (including deprecated ones).
     *
     * @return the map of registered implementations.
     * @since 5.10
     */
    public Map<DBType, DBLoaderNode2Factory<?, ?>> getImplementations() {
        return m_implementations;
    }

    private void registerImplementation(final DBLoaderNode2Factory<?, ?> implementation,
        final IConfigurationElement configuration) {
        final String extensionNamespace = configuration.getDeclaringExtension().getNamespaceIdentifier();
        final Map<DBType, DBLoaderNode2Factory<?, ?>> implementations = m_implementations;
        for (final DBType dbType : DBTypes.parseDBTypesAttribute(configuration)) {
            if (implementations.putIfAbsent(dbType, implementation) != null) {
                LOGGER.errorWithFormat(
                    "Duplicate database loader implementation for %s."
                        + " The implementation %s is not registered. Extension: %s",
                    dbType, implementation.getClass(), extensionNamespace);
            }
        }
    }

}
