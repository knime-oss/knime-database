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
 *   Jan 20, 2026 (paulbaernreuther): created
 */
package org.knime.database.node.webui.dbtableselection;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;

import org.eclipse.core.runtime.FileLocator;
import org.knime.core.webui.node.dialog.defaultdialog.internal.extension.CustomWidgetRenderer;
import org.knime.core.webui.node.dialog.defaultdialog.internal.extension.DefaultNodeDialogWidget;
import org.knime.core.webui.node.dialog.defaultdialog.internal.extension.TreeNodeReadOnly;
import org.knime.database.port.DBPortObject;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.WidgetGroup;
import org.osgi.framework.FrameworkUtil;

/**
 * The widget that allows using {@link DBTableSelection} in {@link NodeParameters}.
 *
 * It's currently not possible to customize the input port from which tables can be chosen. The first available
 * {@link DBPortObject} input port is used so the assumption currently is that there is either one such session port or
 * none if the session is not open.
 *
 * @author Paul Baernreuther (KNIME GmbH, Konstanz, Germany)
 */
public final class DBTableSelectionWidgetExtension implements DefaultNodeDialogWidget {

    @Override
    public boolean isApplicable(final TreeNodeReadOnly<WidgetGroup> node) {
        return node.getRawClass().equals(DBTableSelection.class);
    }

    @Override
    public CustomWidgetRenderer createRendererSpec(final TreeNodeReadOnly<WidgetGroup> node,
        final NodeParametersInput parametersInput) {
        var builder = CustomWidgetRenderer.builder(this.getClass());
        final var session = DBTableSelectionWidgetUtil.getDBSession(parametersInput);
        final var dbConnectionError = DBTableSelectionWidgetUtil.getDBConnectionError(session);
        if (dbConnectionError.isPresent()) {
            builder = builder.withOption("dbConnectionError", dbConnectionError.get());
        }
        if (dbConnectionError.isEmpty()) {
            builder = builder.withOption("catalogsSupported", DBTableSelectionWidgetUtil.isCatalogsSupported(session));
        }
        final var annotation = node.getAnnotation(DBTableSelectionWidget.class);
        if (annotation.isPresent() && annotation.get().allowViews()) {
            builder = builder.withOption("allowViews", true);
        }
        return builder.build();
    }

    @Override
    public InputStream getRenderer() {
        var bundle = FrameworkUtil.getBundle(DBTableSelectionWidgetExtension.class);
        var bundleUrl = bundle.getEntry(".");
        try {
            // must not use url.toURI() -- FileLocator leaves spaces in the URL (see eclipse bug 145096)
            var url = FileLocator.toFileURL(bundleUrl);
            var basePath = Paths.get(new URI(url.getProtocol(), url.getFile(), null));
            var filePath = basePath.resolve("js-src/dist-widget/db-table-selection-widget.js").normalize();
            return Files.newInputStream(filePath);
        } catch (IOException | URISyntaxException ex) {
            throw new IllegalStateException("Failed to load the renderer JavaScript file", ex);
        }
    }

    @Override
    public Optional<Object> getRpcDataService() {
        return Optional.of(new DBTableSelectionWidgetRpcDataService());
    }


    @Override
    public CustomWidgetRpcService getCustomWidgetRpcService() {
        final var rpcService = new DBTableSelectionWidgetRpcDataService();
        return new CustomWidgetRpcService(rpcService, rpcService::stopFetchAllTables, null);
    }

    @Override
    public AnnotationSyntax getSyntax() {
        return new AnnotationSyntax(//
            List.of(DBTableSelectionWidget.class), //
            List.of() // no state providers
        );
    }

}
