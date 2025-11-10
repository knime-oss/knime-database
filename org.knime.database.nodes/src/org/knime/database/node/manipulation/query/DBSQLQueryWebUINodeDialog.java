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
 *   Sep 16, 2025 (benjaminwilhelm): created
 */
package org.knime.database.node.manipulation.query;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.knime.core.node.workflow.NodeContext;
import org.knime.core.webui.data.RpcDataService;
import org.knime.core.webui.node.dialog.NodeDialog;
import org.knime.core.webui.node.dialog.NodeSettingsService;
import org.knime.core.webui.node.dialog.SettingsType;
import org.knime.core.webui.node.dialog.scripting.GenericInitialDataBuilder;
import org.knime.core.webui.node.dialog.scripting.OutputTablePreviewUtils;
import org.knime.core.webui.node.dialog.scripting.ScriptingNodeSettingsService;
import org.knime.core.webui.node.dialog.scripting.WorkflowControl;
import org.knime.core.webui.page.Page;
import org.knime.database.node.webui.sql.SQLEditorInputOutputItemUtils;
import org.knime.database.port.DBPortObject;

/**
 * The dialog for the DB SQL Query node using the WebUI framework.
 *
 * @author Benjamin Wilhelm, KNIME GmbH, Berlin, Germany
 */
@SuppressWarnings("restriction") // WebUI API is still restricted
public class DBSQLQueryWebUINodeDialog implements NodeDialog {

    private final DBSQLQueryScriptingService m_scriptingService;

    private final DBOutputTablePreview m_tablePreview;

    DBSQLQueryWebUINodeDialog() {
        m_tablePreview = new DBOutputTablePreview();
        m_scriptingService = new DBSQLQueryScriptingService(m_tablePreview);
    }

    @Override
    public Page getPage() {
        return Page.create() //
            .fromFile() //
            .bundleClass(DBSQLQueryWebUINodeDialog.class) //
            .basePath("js-src/dist/") //
            .relativeFilePath("index.html") //
            .addResourceDirectory("assets") //
            .addResourceDirectory("monacoeditorwork")
            .addResources(OutputTablePreviewUtils::getCoreUIResource, "core-ui", true);
    }

    @Override
    public Set<SettingsType> getSettingsTypes() {
        return Set.of(SettingsType.MODEL);
    }

    @Override
    public NodeSettingsService getNodeSettingsService() {
        var workflowControl = new WorkflowControl(NodeContext.getContext().getNodeContainer());

        var initialData = GenericInitialDataBuilder.createDefaultInitialDataBuilder(NodeContext.getContext()) //
            .addDataSupplier("inputObjects", () -> List.of( //
                SQLEditorInputOutputItemUtils.createInputModel("DB Input", workflowControl.getInputSpec()[0])) //
            ) //
            .addDataSupplier("flowVariables", () -> {
                var flowVariables = Optional.ofNullable(workflowControl.getFlowObjectStack()) //
                    .map(stack -> stack.getAllAvailableFlowVariables().values()) //
                    .orElseGet(List::of);
                return SQLEditorInputOutputItemUtils.createFlowVarInputModel(flowVariables);
            }) //
            .addDataSupplier("outputObjects", Collections::emptyList) //
            .addDataSupplier("nodeId", () -> "db-query") //
            .addDataSupplier("isSessionActive", () -> {
                var inputSpecs = workflowControl.getInputSpec()[0];
                // Note: The specs of the DB ports implement the DBPortObject which provides the session check
                return inputSpecs != null && inputSpecs instanceof DBPortObject dbSpec && dbSpec.isSessionExists();
            });

        return new ScriptingNodeSettingsService(DBSQLQuerySettings::new, initialData);
    }

    @Override
    public Optional<RpcDataService> createRpcDataService() {
        return Optional.of(RpcDataService.builder() //
            .addService("ScriptingService", m_scriptingService.getJsonRpcService()) //
            .addService(OutputTablePreviewUtils.INITIAL_DATA_SERVICE_NAME, m_tablePreview) //
            .onDeactivate(m_scriptingService::onDeactivate) //
            .build());
    }

    @Override
    public boolean canBeEnlarged() {
        return true;
    }
}
