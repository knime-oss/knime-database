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
 */
package org.knime.database.node.io.load.impl;

import static org.knime.database.node.io.load.impl.ConnectableCsvLoaderNodeSettings.SETTINGS_KEY_LOADER_MODE;
import static org.knime.database.node.io.load.impl.ConnectedCsvLoaderNodeSettings.SETTINGS_KEY_TARGET_FOLDER;

import java.nio.charset.Charset;
import java.util.List;
import java.util.Set;

import org.knime.base.filehandling.remote.dialog.DialogComponentRemoteFileChooser;
import org.knime.base.filehandling.remote.dialog.RemoteFileChooser;
import org.knime.core.node.FlowVariableModel;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.agent.loader.DBLoaderMode;
import org.knime.database.node.io.load.DBLoaderNode.DialogDelegate;
import org.knime.database.node.io.load.component.DialogComponentLoaderMode;

/**
 * Node dialog components and corresponding settings for {@link ConnectedCsvLoaderNode}.
 *
 * @author Noemi Balassa
 * @deprecated
 */
@Deprecated
public class ConnectableCsvLoaderNodeComponents extends ConnectedCsvLoaderNodeComponents {

    /**
     * Dialog component to choose a file from a remote location.
     * <p>
     * The component only manages its enabled status only during saving and loading if its
     * {@link #setEnabledComponents(boolean)} method is used.
     * </p>
     *
     * @author Noemi Balassa
     */
    public static class OptionalDialogComponentRemoteFileChooser extends DialogComponentRemoteFileChooser {
        /**
         * Constructs a {@link DialogComponentRemoteFileChooser} object.
         *
         * @param model the string model for storing the current selection.
         * @param label the label of the file chooser to show on the border, if enabled, and in messages.
         * @param border the indicator of whether to show the border.
         * @param portIndex the index of the port to check for connection information specification. A negative value
         *            indicates not to try getting the specification from any of the input ports, which always disables
         *            browsing.
         * @param historyId the identifier for the persistent history.
         * @param selectionMode the mode allowing the selection of a file, directory, or both.
         * @param flowVariableModel the model for the flow variable button.
         * @throws IllegalArgumentException if {@code label} is <em>blank</em>.
         * @see RemoteFileChooser#SELECT_FILE
         * @see RemoteFileChooser#SELECT_DIR
         * @see RemoteFileChooser#SELECT_FILE_OR_DIR
         */
        public OptionalDialogComponentRemoteFileChooser(final SettingsModelString model, final String label,
            final boolean border, final int portIndex, final String historyId, final int selectionMode,
            final FlowVariableModel flowVariableModel) {
            super(model, label, border, portIndex, historyId, selectionMode, flowVariableModel);
        }

        @Override
        public void setEnabledComponents(final boolean enabled) {
            super.setEnabledComponents(enabled);
            getComponentPanel().setEnabled(enabled);
        }

        @Override
        protected void validateSettingsBeforeSave() throws InvalidSettingsException {
            getModel().setEnabled(getComponentPanel().isEnabled());
            super.validateSettingsBeforeSave();
        }
    }

    private final DialogComponentLoaderMode m_loaderModeComponent;

    private final SettingsModelString m_loaderModeModel;

    /**
     * Constructs a {@link ConnectableCsvLoaderNodeComponents} object.
     *
     * @param dialogDelegate the delegate of the node dialog to create components for.
     * @param modes the ordered set of loader mode options to display.
     * @throws IllegalArgumentException if {@code modes} contains less than two elements.
     * @throws NullPointerException if {@code dialogDelegate}, {@code modes}, or any element of {@code modes} is
     *             {@code null}.
     */
    public ConnectableCsvLoaderNodeComponents(final DialogDelegate dialogDelegate, final Set<DBLoaderMode> modes) {
        super(dialogDelegate);
        m_loaderModeModel = createLoaderModeModel();
        m_loaderModeComponent = createLoaderModeComponent(m_loaderModeModel, modes);
    }

    /**
     * Constructs a {@link ConnectableCsvLoaderNodeComponents} object.
     *
     * @param dialogDelegate the delegate of the node dialog to create components for.
     * @param modes the ordered set of loader mode options to display.
     * @param charsets the allowed character set options.
     * @throws IllegalArgumentException if {@code modes} is empty.
     * @throws NullPointerException if {@code dialogDelegate}, {@code modes}, {@code charsets} or any of elements of
     *             either {@code modes} or {@code charsets} is {@code null}.
     */
    public ConnectableCsvLoaderNodeComponents(final DialogDelegate dialogDelegate, final Set<DBLoaderMode> modes,
        final List<Charset> charsets) {
        super(dialogDelegate, charsets);
        m_loaderModeModel = createLoaderModeModel();
        m_loaderModeComponent = createLoaderModeComponent(m_loaderModeModel, modes);
    }

    /**
     * Gets the loader mode selection dialog component.
     *
     * @return a {@link DialogComponentLoaderMode} object.
     */
    public DialogComponentLoaderMode getLoaderModeComponent() {
        return m_loaderModeComponent;
    }

    /**
     * Gets the settings model of the loader mode for choosing the data loading method.
     *
     * @return a {@linkplain SettingsModelString} object that contains a loader mode ID string.
     */
    public SettingsModelString getLoaderModeModel() {
        return m_loaderModeModel;
    }

    @Override
    public OptionalDialogComponentRemoteFileChooser getTargetFolderComponent() {
        return (OptionalDialogComponentRemoteFileChooser)super.getTargetFolderComponent();
    }

    /**
     * Creates the loader mode component.
     *
     * @param loaderModeModel the already created loader mode settings model.
     * @param modes the ordered set of loader mode options to display.
     * @return a {@link DialogComponentLoaderMode} object.
     * @throws IllegalArgumentException if {@code modes} is empty.
     * @throws NullPointerException if {@code loaderModeModel}, {@code modes}, or any element of {@code modes} is
     *             {@code null}.
     */
    protected DialogComponentLoaderMode createLoaderModeComponent(final SettingsModelString loaderModeModel,
        final Set<DBLoaderMode> modes) {
        return new DialogComponentLoaderMode(loaderModeModel, "Loader mode", modes,
            mode -> getTargetFolderComponent().setEnabledComponents(mode.hasConnectedNature()));
    }

    @Override
    protected OptionalDialogComponentRemoteFileChooser
        createTargetFolderComponent(final SettingsModelString targetFolderModel) {
        return new OptionalDialogComponentRemoteFileChooser(targetFolderModel, "Target folder", false, 2,
            "targetHistory", RemoteFileChooser.SELECT_DIR, getDialogDelegate().getDialog()
                .createFlowVariableModel(SETTINGS_KEY_TARGET_FOLDER, FlowVariable.Type.STRING));
    }

    /**
     * Creates the loader mode settings model.
     *
     * @return a {@link SettingsModelString} object.
     */
    protected SettingsModelString createLoaderModeModel() {
        return new SettingsModelString(SETTINGS_KEY_LOADER_MODE, "");
    }

}
