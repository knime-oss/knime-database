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

import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.IExtensionPoint;
import org.eclipse.core.runtime.IExtensionRegistry;
import org.eclipse.core.runtime.Platform;
import org.knime.core.node.NodeLogger;

/**
 * This is a helper class for working with Eclipse extension points.
 *
 * @author Noemi Balassa
 * @author Viktor Buria
 */
public final class ExtensionPoints {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(ExtensionPoints.class);

    /**
     * Iterates over the extensions assigned to an extension point, handing their executable extensions and
     * configuration over to the provided function for processing.
     *
     * @param <T> the type of the executable extension.
     * @param extensionPointId the extension point ID.
     * @param executableAttribute the name of attribute that specifies the executable extension.
     * @param extensionClass the class that represents the type of the executable extension. It is mostly here for type
     *            safety.
     * @param handler the function that accepts an executable extension and a configuration element.
     */
    public static <T> void loadExecutableExtensions(final String extensionPointId, final String executableAttribute,
        final Class<T> extensionClass, final BiConsumer<T, IConfigurationElement> handler) {
        final IExtensionRegistry extensionRegistry = Platform.getExtensionRegistry();
        LOGGER.debugWithFormat("Loading executable extensions of extension point: %s", extensionPointId);
        final IExtensionPoint extensionPoint = extensionRegistry.getExtensionPoint(extensionPointId);
        if (extensionPoint == null) {
            LOGGER.error("Invalid extension point: " + extensionPointId);
            throw new IllegalStateException("Invalid extension point id:" + extensionPointId);
        }
        for (IConfigurationElement configuration : extensionPoint.getConfigurationElements()) {
            try {
                final Object extension = configuration.createExecutableExtension(executableAttribute);
                if (extension != null) {
                    final String extensionClassName = extension.getClass().getSimpleName();
                    LOGGER.debugWithFormat("Executable extension %s has been created", executableAttribute);
                    if (extensionClass.isInstance(extension)) {
                        LOGGER.debugWithFormat("Executable is instance of %s", extensionClassName);
                        handler.accept(extensionClass.cast(extension), configuration);
                    } else {
                        LOGGER.warnWithFormat("Extension is not instance of %s", extensionClassName);
                    }
                } else {
                    LOGGER.warnWithFormat("Executable extension %s could not be created", executableAttribute);
                }
            } catch (final Throwable throwable) {
                LOGGER.error(throwable);
            }
        }
    }

    /**
     * Iterates over the extensions assigned to an extension point, handing their configuration over to the provided
     * function for processing.
     *
     * @param extensionPointId the extension point ID.
     * @param handler the function that accepts a configuration element.
     */
    public static void loadExtensions(final String extensionPointId,
        final Consumer<IConfigurationElement> handler) {
        final IExtensionRegistry extensionRegistry = Platform.getExtensionRegistry();
        LOGGER.debugWithFormat("Loading extensions of extension point: %s", extensionPointId);
        final IExtensionPoint extensionPoint = extensionRegistry.getExtensionPoint(extensionPointId);
        if (extensionPoint == null) {
            LOGGER.error("Invalid extension point: " + extensionPointId);
            throw new IllegalStateException("Invalid extension point id:" + extensionPointId);
        }
        for (IConfigurationElement configuration : extensionPoint.getConfigurationElements()) {
            try {
                handler.accept(configuration);
            } catch (final Throwable throwable) {
                LOGGER.error(throwable);
            }
        }
    }

    private ExtensionPoints() {
        throw new UnsupportedOperationException();
    }
}
