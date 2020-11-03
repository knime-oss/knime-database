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
package org.knime.database.node.io.load.impl.fs;

import static org.knime.database.node.io.load.impl.fs.ConnectableCsvLoaderNodeSettings2.SETTINGS_KEY_LOADER_MODE;

import java.nio.charset.Charset;
import java.util.List;
import java.util.Set;

import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.database.agent.loader.DBLoaderMode;
import org.knime.database.node.io.load.DBLoaderNode2.DialogDelegate;
import org.knime.database.node.io.load.component.DialogComponentLoaderMode;

/**
 * Node dialog components and corresponding settings for {@link ConnectedCsvLoaderNode2}.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.3
 */
public class ConnectableCsvLoaderNodeComponents2 extends ConnectedCsvLoaderNodeComponents2 {

    private final DialogComponentLoaderMode m_loaderModeComponent;

    private final SettingsModelString m_loaderModeModel;

    /**
     * Constructs a {@link ConnectableCsvLoaderNodeComponents2} object.
     *
     * @param dialogDelegate the delegate of the node dialog to create components for.
     * @param modes the ordered set of loader mode options to display.
     * @throws IllegalArgumentException if {@code modes} contains less than two elements.
     * @throws NullPointerException if {@code dialogDelegate}, {@code modes}, or any element of {@code modes} is
     *             {@code null}.
     */
    public ConnectableCsvLoaderNodeComponents2(final DialogDelegate dialogDelegate,
        final Set<DBLoaderMode> modes) {
        super(dialogDelegate);
        m_loaderModeModel = createLoaderModeModel();
        m_loaderModeComponent = createLoaderModeComponent(m_loaderModeModel, modes);
    }

    /**
     * Constructs a {@link ConnectableCsvLoaderNodeComponents2} object.
     *
     * @param dialogDelegate the delegate of the node dialog to create components for.
     * @param modes the ordered set of loader mode options to display.
     * @param charsets the allowed character set options.
     * @throws IllegalArgumentException if {@code modes} is empty.
     * @throws NullPointerException if {@code dialogDelegate}, {@code modes}, {@code charsets} or any of elements of
     *             either {@code modes} or {@code charsets} is {@code null}.
     */
    public ConnectableCsvLoaderNodeComponents2(final DialogDelegate dialogDelegate, final Set<DBLoaderMode> modes,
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
    private DialogComponentLoaderMode createLoaderModeComponent(final SettingsModelString loaderModeModel,
        final Set<DBLoaderMode> modes) {
        return new DialogComponentLoaderMode(loaderModeModel, "Loader mode", modes,
            mode -> getTargetFolderModel().setEnabled(mode.hasConnectedNature()));
    }

    /**
     * Creates the loader mode settings model.
     *
     * @return a {@link SettingsModelString} object.
     */
    private static SettingsModelString createLoaderModeModel() {
        return new SettingsModelString(SETTINGS_KEY_LOADER_MODE, "");
    }

}
