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

import java.io.File;
import java.util.Objects;

import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.ExecutionEnvironment;
import org.knime.core.node.workflow.FlowObjectStack;

/**
 * Wrapper for the {@link NodeModel} class to extend an accessibility of the node model API.
 *
 * @author Viktor Buria
 */
public class NodeModelInvoker extends ObjectInvoker<NodeModel> {

    private static final String METHOD_EXECUTE_MODEL = "executeModel";

    /**
     * Creates a {@link NodeModelInvoker} object.
     *
     * @param nodeModel the {@link NodeModel} object to wrap
     */
    public NodeModelInvoker(final NodeModel nodeModel) {
        super(nodeModel);
    }

    /**
     * Calls the <em>saveSettingsTo()</em> method.
     * 
     * @param settings the {@link NodeSettingsWO} object
     * @throws Throwable if any exception has occurred
     */
    public void saveSettingsTo(final NodeSettingsWO settings) throws Throwable {
        invokeMethod("saveSettingsTo", new Class[]{NodeSettingsWO.class}, new Object[]{settings});
    }

    /**
     * Calls the <em>validateSettings()</em> method.
     * 
     * @param settings the {@link NodeSettingsRO} object
     * @throws Throwable if any exception has occurred
     */
    public void validateSettings(final NodeSettingsRO settings) throws Throwable {
        invokeMethod("validateSettings", new Class[]{NodeSettingsRO.class}, new Object[]{settings});
    }

    /**
     * Calls the <em>loadSettingsFrom()</em> method.
     * 
     * @param settings the {@link NodeSettingsRO} object
     * @throws Throwable if any exception has occurred
     */
    public void loadSettingsFrom(final NodeSettingsRO settings) throws Throwable {
        invokeMethod("loadSettingsFrom", new Class[]{NodeSettingsRO.class}, new Object[]{settings});
    }

    /**
     * Calls the <em>saveInternals()</em> method.
     * 
     * @param nodeInternDir the internal directory for the given node model object
     * @param exec the {@link ExecutionMonitor}
     * @throws Throwable if any exception has occurred
     */
    public void saveInternals(final File nodeInternDir, final ExecutionMonitor exec) throws Throwable {
        invokeMethod("saveInternals", new Class[]{File.class, ExecutionMonitor.class},
            new Object[]{nodeInternDir, exec});
    }

    /**
     * Calls the <em>loadInternals()</em> method.
     * 
     * @param nodeInternDir the internal directory for the given node model object
     * @param exec the {@link ExecutionMonitor}
     * @throws Throwable if any exception has occurred
     */
    public void loadInternals(final File nodeInternDir, final ExecutionMonitor exec) throws Throwable {
        invokeMethod("loadInternals", new Class[]{File.class, ExecutionMonitor.class},
            new Object[]{nodeInternDir, exec});
    }

    /**
     * Calls the <em>configureModel()</em> method.
     * 
     * @param inSpecs an array of the input {@link PortObjectSpec} objects
     * @return an array of the output {@link PortObjectSpec} objects
     * @throws Throwable if any exception has occurred
     */
    public PortObjectSpec[] configureModel(final PortObjectSpec[] inSpecs) throws Throwable {
        return invokeMethod("configureModel", new Class[]{PortObjectSpec[].class}, new Object[]{inSpecs});
    }

    /**
     * Calls the <em>executeModel()</em> method.
     * 
     * @param rawData an array of the input {@link PortObject} objects
     * @param exec the {@link ExecutionMonitor}
     * @return an array of the output {@link PortObject} objects
     * @throws Throwable if any exception has occurred
     */
    public PortObject[] executeModel(final PortObject[] rawData, final ExecutionContext exec) throws Throwable {
        return requireNonNullElements(invokeMethod(METHOD_EXECUTE_MODEL,
            new Class[]{PortObject[].class, ExecutionEnvironment.class, ExecutionContext.class},
            new Object[]{rawData, ExecutionEnvironment.DEFAULT, exec}), METHOD_EXECUTE_MODEL);
    }

    /**
     * Calls the <em>resetModel()</em> method.
     * 
     * @throws Throwable if any exception has occurred
     */
    public void resetModel() throws Throwable {
        invokeMethod("resetModel", NO_PARAMETER_TYPES, NO_PARAMETERS);
    }

    /**
     * Calls the <em>onDispose()</em> method.
     * 
     * @throws Throwable if any exception has occurred
     */
    public void onDispose() throws Throwable {
        invokeMethod("onDispose", NO_PARAMETER_TYPES, NO_PARAMETERS);
    }

    /**
     * Calls the <em>getWarningMessage()</em> method.
     * 
     * @return the warning message
     * @throws Throwable if any exception has occurred
     */
    public String getWarningMessage() throws Throwable {
        return invokeMethod("getWarningMessage", NO_PARAMETER_TYPES, NO_PARAMETERS);
    }

    /**
     * Calls the <em>setFlowObjectStack()</em> method.
     * 
     * @param incomingStack the incoming {@link FlowObjectStack} stack
     * @param outgoingStack the outgoing {@link FlowObjectStack} stack
     * @throws Throwable if any exception has occurred
     */
    public void setFlowObjectStack(final FlowObjectStack incomingStack, final FlowObjectStack outgoingStack)
        throws Throwable {
        invokeMethod("setFlowObjectStack", new Class[]{FlowObjectStack.class, FlowObjectStack.class},
            new Object[]{incomingStack, outgoingStack});
    }

    private static <T> T[] requireNonNullElements(final T[] elements, final String methodName) {
        for (final T element : elements) {
            Objects.requireNonNull(element,
                "A result of the " + methodName + " method must not contains NULL elements!");
        }
        return elements;
    }

}
