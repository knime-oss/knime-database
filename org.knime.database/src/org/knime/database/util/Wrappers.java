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
package org.knime.database.util;

import static java.util.Objects.requireNonNull;

import java.sql.SQLException;
import java.sql.Wrapper;

import org.knime.core.node.NodeLogger;

/**
 * Static utility methods for working with {@link Wrapper} implementations and/or performing {@link Wrapper} methods
 * statically on objects implementing specific interfaces.
 *
 * @author Noemi Balassa
 */
public final class Wrappers {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(Wrappers.class);

    /**
     * Returns {@code true} if {@code object} implements the interface represented by {@code interfaceClass} or is
     * directly or indirectly a wrapper for an object that does. Returns false otherwise. If {@code object} does not
     * implement the interface argument but implements {@link Wrapper} the result of calling
     * {@link Wrapper#isWrapperFor(Class) isWrapperFor(Class)} on {@code object} is returned.
     *
     * @param object the object to be tested for implementing the interface or being a wrapper for an object that
     *            implements it.
     * @param interfaceClass a {@link Class} object defining an interface.
     * @return {@code true} iff {@code object} implements the interface represented by {@code interfaceClass} or is
     *         directly or indirectly a wrapper for an object that does.
     * @throws IllegalArgumentException if {@code interfaceClass} does not represent an interface.
     * @throws NullPointerException if {@code interfaceClass} is {@code null}.
     * @throws SQLException if {@code object} is a {@link Wrapper} and an error occurs while determining whether it is a
     *             wrapper for an object with the given interface.
     */
    public static boolean isWrapperFor(final Object object, final Class<?> interfaceClass) throws SQLException {
        if (!requireNonNull(interfaceClass, "interfaceClass").isInterface()) {
            throw new IllegalArgumentException("interfaceClass must represent an interface");
        }
        return interfaceClass.isInstance(object)
            || object instanceof Wrapper && callIsWrapperFor((Wrapper)object, interfaceClass);
    }

    private static boolean callIsWrapperFor(final Wrapper wrapper, final Class<?> interfaceClass) throws SQLException {
        try {
            return wrapper.isWrapperFor(interfaceClass);
        } catch (final SQLException sqlException) {
            throw sqlException;
        } catch (final Throwable throwable) {
            // Debug message because our wrappers do not throw these errors.
            // (The interface class has already been verified by the caller.)
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("An error of unexpected type occurred while checking if an object is a wrapper for "
                    + interfaceClass.getTypeName() + '.', throwable);
            }
            return false; // The driver object is not a wrapper for the interface.
        }
    }

    private Wrappers() {
        throw new UnsupportedOperationException();
    }
}
