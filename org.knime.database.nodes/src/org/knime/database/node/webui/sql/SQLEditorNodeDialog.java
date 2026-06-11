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
 *   22 Dec 2025 (chaubold): created
 */
package org.knime.database.node.webui.sql;

import java.util.Collections;

import org.knime.core.node.workflow.NodeContext;
import org.knime.core.webui.data.RpcDataService;
import org.knime.core.webui.data.RpcDataService.RpcDataServiceBuilder;
import org.knime.core.webui.node.dialog.NodeSettingsService;
import org.knime.core.webui.node.dialog.scripting.AbstractDefaultScriptingNodeDialog;
import org.knime.core.webui.node.dialog.scripting.AbstractScriptingNodeDialog;
import org.knime.core.webui.node.dialog.scripting.GenericInitialDataBuilder;
import org.knime.core.webui.node.dialog.scripting.OutputTablePreviewUtils;
import org.knime.core.webui.node.dialog.scripting.ScriptingService;
import org.knime.core.webui.node.dialog.scripting.WorkflowControl;
import org.knime.core.webui.page.Page;
import org.knime.database.node.webui.dbbrowsertree.DBBrowserTreeAPI;
import org.knime.database.node.webui.dbbrowsertree.DBBrowserTreeService;
import org.knime.node.parameters.NodeParameters;

/**
 * Minimal WebUI dialog for the DB SQL Scripting nodes.
 * <ul>
 * <li>Extends the {@link AbstractDefaultScriptingNodeDialog} with SQL-specific settings for the initial data.</li>
 * <li>Uses a custom {@link NodeSettingsService} that copies type mapping settings from previous settings to the new
 * ones.</li>
 * <li>Provides the database metadata browser backend service.</li>
 * <li>Does <em>not</em> provide preview execution.</li>
 * </ul>
 *
 * @param <T> type of the {@link ScriptingService}
 * @author Carsten Haubold, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction") // WebUI API is not yet public
public abstract class SQLEditorNodeDialog<T extends ScriptingService> extends AbstractScriptingNodeDialog {

    private final String m_nodeId;

    private final String m_scriptConfigKey;

    /** The scripting service to use for this dialog. */
    protected final T m_scriptingService;

    /**
     * Creates a new SQL Editor node dialog with a custom scripting service.
     *
     * @param nodeId the identifier of the node dialog to load
     * @param scriptConfigKey the script configuration key to use for this node
     * @param modelSettings the class of the {@link NodeParameters} used for this node
     * @param scriptingService the scripting service to use
     */
    protected SQLEditorNodeDialog(final String nodeId, final String scriptConfigKey,
        final Class<? extends NodeParameters> modelSettings, final T scriptingService) {
        super(modelSettings);
        m_nodeId = nodeId;
        m_scriptConfigKey = scriptConfigKey;
        m_scriptingService = scriptingService;
    }

    @Override
    public Page getPage() {
        return Page.create() //
            .fromFile() //
            .bundleClass(SQLEditorNodeDialog.class) //
            .basePath("js-src/dist/") //
            .relativeFilePath("index.html") //
            .addResourceDirectory("assets") //
            .addResourceDirectory("monacoeditorwork")
            .addResources(OutputTablePreviewUtils::getCoreUIResource, "core-ui", true);
    }

    @Override
    protected GenericInitialDataBuilder getInitialData(final NodeContext context) {
        var workflowControl = new WorkflowControl(context.getNodeContainer());
        return GenericInitialDataBuilder.createDefaultInitialDataBuilder(NodeContext.getContext(), false) //
            .addDataSupplier("mainScriptConfigKey", () -> m_scriptConfigKey) //
            .addDataSupplier("inputObjects",
                () -> SQLEditorDialogUtils.createInputModels(workflowControl.getInputInfo())) //
            .addDataSupplier("flowVariables",
                () -> SQLEditorDialogUtils.createFlowVarInputModel(workflowControl.getFlowObjectStack())) //
            .addDataSupplier("outputObjects", Collections::emptyList) //
            .addDataSupplier("nodeId", () -> m_nodeId) //
            .addDataSupplier("isSessionActive",
                () -> SQLEditorDialogUtils.isSessionActive(workflowControl.getInputSpec()))
            .addDataSupplier("completionItems", () -> SQLEditorAutoCompletion.getCompletionItems(workflowControl));
    }

    @Override
    protected RpcDataServiceBuilder getDataServiceBuilder(final NodeContext context) {
        var workflowControl = new WorkflowControl(context.getNodeContainer());

        // DB Metadata browser backend
        final DBBrowserTreeAPI dbBrowserTreeService;
        var dbPortOpt = SQLEditorDialogUtils.findDBPortObject(workflowControl.getInputSpec());
        if (dbPortOpt.isPresent() && dbPortOpt.get().isSessionExists()) {
            var dbPort = dbPortOpt.get();
            var session = dbPort.getDBSession();
            dbBrowserTreeService =
                new DBBrowserTreeService(session, () -> SQLEditorDialogUtils.getExternalToKnimeMapping(dbPort));
        } else {
            dbBrowserTreeService = DBBrowserTreeAPI.withStaticError("No valid database connection available.", null);
        }

        return RpcDataService.builder() //
            .addService("DBBrowserTree", dbBrowserTreeService) //
            .addService("ScriptingService", m_scriptingService.getJsonRpcService()) //
            .onDeactivate(m_scriptingService::onDeactivate);
    }
}
