/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.node.testing.framework.invoker;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Objects;

import org.knime.core.node.NodeModel;

/**
 * This is a helper class to access hidden methods from the provided object and call them using Reflection API.
 *
 * @author Viktor Buria, KNIME
 * @param <T> the type of object for invoking
 */
public abstract class ObjectInvoker<T> {

    protected static final Object[] NO_PARAMETERS = new Object[0];

    protected static final Class<?>[] NO_PARAMETER_TYPES = new Class[0];

    private final T m_object;

    /**
     * Constructor
     *
     * @param object wrapped {@link NodeModel} instance
     */
    public ObjectInvoker(final T object) {
        Objects.requireNonNull(object, "input parameter must not be null");
        m_object = object;
    }

    @SuppressWarnings("unchecked")
    protected <R> R invokeMethod(final String methodName, final Class<?>[] parameterTypes, final Object[] parameters) throws Throwable {
        final Method method = findMethod(m_object.getClass(), c -> c.getDeclaredMethod(methodName, parameterTypes));
        try {
            return (R)method.invoke(m_object, parameters);
        } catch (final InvocationTargetException ite) {
            throw ite.getTargetException();
        }
    }

    /*********************** private members ***********************/

    @FunctionalInterface
    private interface MethodSupplier {
        Method getMethod(Class<?> clazz) throws NoSuchMethodException, SecurityException;
    }

    private Method findMethod(final Class<?> lastClazz, final MethodSupplier methodSupplier) throws NoSuchMethodException, SecurityException {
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
        throw noMethodException != null ? noMethodException : new NoSuchMethodException("Can't find method to call");
    }

}
