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

package org.knime.database.node;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Objects;

import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.ExecutionEnvironment;

/**
 *
 *
 * @author Viktor Buria, KNIME
 */
@SuppressWarnings("javadoc")
public class NodeModelInvoker {

	private static final Object[] NO_PARAMETERS = new Object[0];
	private static final Class<?>[] NO_PARAMETER_TYPES = new Class[0];

	private final NodeModel m_nodeModel;

	/**
	 * Constructor
	 *
	 * @param nodeModel
	 *            wrapped {@link NodeModel} instance
	 */
	public NodeModelInvoker(final NodeModel nodeModel) {
		Objects.requireNonNull(nodeModel, "nodeModel must not be null");
		m_nodeModel = nodeModel;
	}

	public void saveSettingsTo(final NodeSettingsWO settings) throws Throwable {
		invokeMethod("saveSettingsTo", new Class[] { NodeSettingsWO.class }, new Object[] { settings });
	}

	public void loadSettingsFrom(final NodeSettingsRO settings) throws Throwable {
		invokeMethod("loadSettingsFrom", new Class[] { NodeSettingsRO.class }, new Object[] { settings });
	}

	public void saveInternals(final File nodeInternDir, final ExecutionMonitor exec) throws Throwable {
		invokeMethod("saveInternals", new Class[] { File.class, ExecutionMonitor.class },
				new Object[] { nodeInternDir, exec });
	}

	public void loadInternals(final File nodeInternDir, final ExecutionMonitor exec) throws Throwable {
		invokeMethod("loadInternals", new Class[] { File.class, ExecutionMonitor.class },
				new Object[] { nodeInternDir, exec });
	}

	public PortObjectSpec[] configureModel(final PortObjectSpec[] inSpecs) throws Throwable {
		return (PortObjectSpec[]) invokeMethod("configureModel", new Class[] { PortObjectSpec[].class },
				new Object[] { inSpecs });
	}

	public PortObject[] executeModel(final PortObject[] rawData, final ExecutionContext exec) throws Throwable {
		return (PortObject[]) invokeMethod("executeModel",
				new Class[] { PortObject[].class, ExecutionEnvironment.class, ExecutionContext.class },
				new Object[] { rawData, ExecutionEnvironment.DEFAULT, exec });
	}

	public void resetModel() throws Throwable {
		invokeMethod("resetModel", NO_PARAMETER_TYPES, NO_PARAMETERS);
	}

	public void onDispose() throws Throwable {
		invokeMethod("onDispose", NO_PARAMETER_TYPES, NO_PARAMETERS);
	}

	public String getWarningMessage() throws Throwable {
		return (String) invokeMethod("getWarningMessage", NO_PARAMETER_TYPES, NO_PARAMETERS);
	}

	/*********************** private members ***********************/

	@FunctionalInterface
	private interface MethodSupplier {
		Method getMethod(Class<?> clazz) throws NoSuchMethodException, SecurityException;
	}

	private Object invokeMethod(final String methodName, final Class<?>[] parameterTypes, final Object[] parameters)
			throws Throwable {
		final Method method = findMethod(m_nodeModel.getClass(), c -> c.getDeclaredMethod(methodName, parameterTypes));
		try {
			return method.invoke(m_nodeModel, parameters);
		} catch (final InvocationTargetException ite) {
			throw ite.getTargetException();
		}
	}

	private Method findMethod(final Class<?> lastClazz, final MethodSupplier methodSupplier)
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
		throw noMethodException != null ? noMethodException : new NoSuchMethodException("Can't find method to call");
	}

}
