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
 *   Dec 12, 2025 (paulbaernreuther): created
 */
package org.knime.database.node.io.load.impl.fs;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.node.io.load.impl.fs.ConnectedLoaderParametersBase.TargetFolderModifier;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.persistence.NodeParametersPersistor;
import org.knime.node.parameters.persistence.Persistor;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.StateProvider.StateProviderInitializer;
import org.knime.node.parameters.updates.ValueProvider;

/**
 * Use this subclass of {@link ConnectedLoaderParametersBase} to depending on circumstances show or hide the target
 * folder. Use the {@link TargetFolderModifier} to define the circumstances.
 *
 * For legacy reasons we need to add a field in case the target folder is not always enabled to save this enablement to
 * the NodeSettings since it is used in the model.
 *
 * @since 5.10
 */
@SuppressWarnings("restriction")
public class ConnectedLoaderParametersWithEnabledField extends ConnectedLoaderParametersBase {

    /**
     * For legacy reasons: Saves whether the target folder is enabled or not. This is used to prevent validation in case
     * it is not enabled.
     */
    @Modification.WidgetReference(TargetFolderEnabledRef.class)
    @ValueProvider(SetToTruePerDefault.class)
    @Persistor(TargetFolderEnabledPersistor.class)
    boolean m_targetFolderEnabled = true;

    static final class SetToTruePerDefault implements StateProvider<Boolean> {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public Boolean computeState(final NodeParametersInput parametersInput) throws StateComputationFailureException {
            return true;
        }

    }

    interface TargetFolderEnabledRef extends Modification.Reference {
    }

    static final class TargetFolderEnabledPersistor implements NodeParametersPersistor<Boolean> {

        private static final String TARGET_FOLDER_INTERNALS = "targetFolder_Internals";

        private static final String ENABLED_STATUS = "EnabledStatus";

        private static final String SETTINGS_MODEL_ID = "SettingsModelID";

        @Override
        public Boolean load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var internals = settings.getNodeSettings(TARGET_FOLDER_INTERNALS);
            return internals.getBoolean(ENABLED_STATUS, true);
        }

        @Override
        public void save(final Boolean param, final NodeSettingsWO settings) {
            final var internals = settings.addNodeSettings(TARGET_FOLDER_INTERNALS);
            internals.addString(SETTINGS_MODEL_ID, "SMID_WriterFileChooser");
            internals.addBoolean(ENABLED_STATUS, param);

        }

        @Override
        public String[][] getConfigPaths() {
            return new String[0][];
        }

    }

}
