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
