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

package org.knime.database.node.testing.framework.invoker;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Objects;

import org.knime.core.node.NodeModel;

/**
 * Wrapper class to allow access hidden members of the given object by mans of the Java Reflection API.
 *
 * @param <T> the type of object to wrap and extend accessibility
 * 
 * @author Viktor Buria
 */
public abstract class ObjectInvoker<T> {

    /**
     * A substitution object to call a method without any arguments.
     */
    protected static final Object[] NO_PARAMETERS = new Object[0];

    /**
     * A substitution object type to call a method without any arguments.
     */
    protected static final Class<?>[] NO_PARAMETER_TYPES = new Class[0];

    private final T m_object;

    /**
     * Constructs an {@link ObjectInvoker} object.
     *
     * @param object the wrapped {@link NodeModel} object
     */
    public ObjectInvoker(final T object) {
        Objects.requireNonNull(object, "input parameter must not be null");
        m_object = object;
    }

    /**
     * Calls the given method by means of Java Reflection API.
     * 
     * @param methodName the method name to call
     * @param parameterTypes the types of the method parameters
     * @param parameters the values of the method parameters
     * @param <R> a type of the result
     * @return the method call result
     * @throws Throwable if any exception has occurred during the method call
     */
    @SuppressWarnings("unchecked")
    protected <R> R invokeMethod(final String methodName, final Class<?>[] parameterTypes, final Object[] parameters)
        throws Throwable {
        final Method method = findMethod(m_object.getClass(), c -> c.getDeclaredMethod(methodName, parameterTypes));
        try {
            return (R)method.invoke(m_object, parameters);
        } catch (final InvocationTargetException ite) {
            throw ite.getTargetException();
        }
    }

    //-------------------------------- private members --------------------------------/

    @FunctionalInterface
    private interface MethodSupplier {
        Method getMethod(Class<?> clazz) throws NoSuchMethodException, SecurityException;
    }

    private static Method findMethod(final Class<?> lastClazz, final MethodSupplier methodSupplier)
        throws NoSuchMethodException, SecurityException {
        Class<?> clazz = lastClazz;
        NoSuchMethodException noMethodException = null;
        while (clazz != null) {
            final Method method;
            try {
                method = methodSupplier.getMethod(clazz);
                method.setAccessible(true);
                return method;
            } catch (final NoSuchMethodException e) {
                noMethodException = e;
            }
            clazz = clazz.getSuperclass();
        }
        throw noMethodException != null ? noMethodException : new NoSuchMethodException("Couldn't call a method");
    }

}
