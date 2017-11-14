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

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Objects;

import org.knime.core.node.ExecutionContext;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.ExecutionEnvironment;

/**
 *
 *
 * @author Viktor Buria, KNIME AG, Zurich, Switzerland
 */
@SuppressWarnings("javadoc")
public class NodeModelInvoker {

	private final NodeModel m_nodeModel;

	/**
	 * Constructor
	 *
	 * @param nodeModel wrapped {@link NodeModel} instance
	 */
	public NodeModelInvoker(final NodeModel nodeModel) {
		Objects.requireNonNull(nodeModel, "nodeModel must not be null");
		m_nodeModel = nodeModel;
	}

	public void saveSettingsTo(final NodeSettingsWO settings) throws Throwable {
		final Method method = NodeModel.class.getDeclaredMethod("saveSettingsTo", NodeSettingsWO.class);
		method.setAccessible(true);

		try {
			method.invoke(m_nodeModel, (Object) settings);
		} catch (final InvocationTargetException ite) {
			throw ite.getTargetException();
		}
	}

	public void loadSettingsFrom(final NodeSettingsRO settings) throws Throwable {
		final Method method = NodeModel.class.getDeclaredMethod("loadSettingsFrom", NodeSettingsRO.class);
		method.setAccessible(true);

		try {
			method.invoke(m_nodeModel, (Object) settings);
		} catch (final InvocationTargetException ite) {
			throw ite.getTargetException();
		}
	}

	public PortObjectSpec[] configureModel(final PortObjectSpec[] inSpecs) throws Throwable {
		final Method method = NodeModel.class.getDeclaredMethod("configureModel", PortObjectSpec[].class);
		method.setAccessible(true);

		final PortObjectSpec[] result;
		try {
			result = (PortObjectSpec[]) method.invoke(m_nodeModel, (Object) inSpecs);
		} catch (final InvocationTargetException ite) {
			throw ite.getTargetException();
		}
		return result;
	}

	public PortObject[] executeModel(final PortObject[] rawData, final ExecutionEnvironment exEnv,
			final ExecutionContext exec) throws Throwable {
		final Method method = NodeModel.class.getDeclaredMethod("executeModel", PortObject[].class,
				ExecutionEnvironment.class, ExecutionContext.class);
		method.setAccessible(true);

		final PortObject[] result;
		try {
			result = (PortObject[]) method.invoke(m_nodeModel, new Object[] { rawData, exEnv, exec });
		} catch (final InvocationTargetException ite) {
			throw ite.getTargetException();
		}
		return result;
	}

	public void resetModel() throws Throwable {
		final Method method = NodeModel.class.getDeclaredMethod("resetModel");
		method.setAccessible(true);

		try {
			method.invoke(m_nodeModel);
		} catch (final InvocationTargetException ite) {
			throw ite.getTargetException();
		}
	}

	public void onDispose() throws Throwable {
		final Method method = NodeModel.class.getDeclaredMethod("onDispose");
		method.setAccessible(true);

		try {
			method.invoke(m_nodeModel);
		} catch (final InvocationTargetException ite) {
			throw ite.getTargetException();
		}
	}

}
