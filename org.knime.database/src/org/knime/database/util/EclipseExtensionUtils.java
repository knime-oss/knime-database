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
 *
 * History
 *
 */
package org.knime.database.util;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.IExtension;
import org.eclipse.core.runtime.IExtensionPoint;
import org.eclipse.core.runtime.IExtensionRegistry;
import org.eclipse.core.runtime.Platform;
import org.knime.core.node.NodeLogger;

/**
 * This is a helper class to deal with Eclipse extension points
 *
 * @author Viktor Buria, KNIME
 */
public final class EclipseExtensionUtils {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(EclipseExtensionUtils.class);

    /**
     * This method can iterate over the provided extension point and handle result by means of provided lambda function
     *
     * @param extensionPointID the extension point ID
     * @param executableAttribute the name of attribute to provide factory class
     * @param extensionClass the type of provided factory class. It is mostly here for type safety.
     * @param handler the lambda expression to accept an extension
     */
    public static <T> void loadExecutableExtensionsBy(final String extensionPointID, final String executableAttribute,
        final Class<T> extensionClass, final ExecutableExtensionHandler<T> handler) {
        final IExtensionRegistry extensionRegistry = Platform.getExtensionRegistry();

        LOGGER.debugWithFormat("Loading extension by Extension Point %s", extensionPointID);

        final IExtensionPoint extensionPoint = extensionRegistry.getExtensionPoint(extensionPointID);

        if (extensionPoint == null) {
            throw new IllegalStateException("Invalid extension point id:" + extensionPointID);
        }

        for (IExtension ext : extensionPoint.getExtensions()) {
            final IConfigurationElement[] elements = ext.getConfigurationElements();
            try {
                for (IConfigurationElement configuration : elements) {

                    final Object extension = configuration.createExecutableExtension(executableAttribute);
                    if (extension != null) {
                        final String extensionClassName = extension.getClass().getSimpleName();
                        LOGGER.debugWithFormat("Executable extension %s has been created", executableAttribute);

                        if (extensionClass.isInstance(extension)) {
                            LOGGER.debugWithFormat("Executable is instance of %s", extensionClassName);

                            handler.handleExtension(extensionClass.cast(extension), configuration);
                        } else {
                            LOGGER.warnWithFormat("Extension isn't instance of %s", extensionClassName);
                        }

                    } else {
                        LOGGER.warnWithFormat("Executable extension %s can't be created", executableAttribute);
                    }

                }
            } catch (CoreException coreException) {
                LOGGER.error(coreException);
            }
        }

    }

    /**
     * The functional interface to handle an Eclipse executable extension.
     *
     * @author Viktor_Buria
     * @param <T> a type of executable extension
     */
    @FunctionalInterface
    public interface ExecutableExtensionHandler<T> {

        /**
         * The Eclipse extension handler
         *
         * @param extension the Eclipse extension
         * @param config the Eclipse extension's configuration object
         */
        void handleExtension(T extension, IConfigurationElement config);
    }

}
