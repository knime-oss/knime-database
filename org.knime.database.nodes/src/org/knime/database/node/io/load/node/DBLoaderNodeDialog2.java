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
package org.knime.database.node.io.load.node;

import static java.util.Arrays.asList;
import static java.util.Collections.unmodifiableList;
import static org.knime.database.node.util.DBNodeDialogHelper.asDBPortObject;

import java.awt.Component;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.ArrayUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.context.NodeCreationConfiguration;
import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBType;
import org.knime.database.SettingsModelDBType;
import org.knime.database.node.io.load.DBLoaderNode2;
import org.knime.database.node.io.load.DBLoaderNode2.DialogBuilder;
import org.knime.database.node.io.load.DBLoaderNode2.DialogDelegate;
import org.knime.database.node.io.load.DBLoaderNodeRegistry2;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.session.DBSessionSummary;

/**
 * The node dialog for the <em>database file loader</em> node.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class DBLoaderNodeDialog2 extends NodeDialogPane {

    /**
     * The database type whose UI is shown.
     */
    private DBType m_dbType;

    /**
     * Used only for saving the database type as an invisible setting.
     */
    private final SettingsModelDBType m_dbTypeModel = new SettingsModelDBType("dbType");

    private DBLoaderNode2<?, ?> m_implementation;

    private Object m_customComponents;

    private final Collection<String> m_customTabTitles = new HashSet<>();

    private final List<DialogComponent> m_dialogComponents = new LinkedList<>();

    private List<PortObjectSpec> m_inputPortObjectSpecifications;

    private final List<DialogComponent> m_unmodifiableDialogComponents = unmodifiableList(m_dialogComponents);

    private final NodeCreationConfiguration m_creationConfig;

    /**
     * Constructor.
     * @param creationConfig the {@link NodeCreationConfiguration}
     */
    protected DBLoaderNodeDialog2(final NodeCreationConfiguration creationConfig) {
        m_creationConfig = creationConfig;
    }

    /**
     * Adds a new <em>custom</em> tab to the dialog.
     * <p>
     * All the component panels to be removed later must be added to <em>custom</em> tabs only.
     * </p>
     * <p>
     * All the custom tabs can removed by calling the {@link #removeAllCustomTabs()} method.
     * </p>
     *
     * @param index the non-negative index to add the tab at.
     * @param title the unique name of the tab.
     * @param component the component to be added to the tab.
     * @param wrapInScrollPane the indicator of whether to wrap {@code component} in a scroll pane ({@code true}) or
     *            not, before its addition to the tab.
     * @return the index of the new tab, which may differ from the value of {@code index}.
     * @see #addTabAt(int, String, Component, boolean)
     * @see #removeAllCustomTabs()
     */
    public int addCustomTab(final int index, final String title, final Component component,
        final boolean wrapInScrollPane) {
        final int realIndex = addTabAt(index, title, component, wrapInScrollPane);
        m_customTabTitles.add(title);
        return realIndex;
    }

    /**
     * {@inheritDoc}
     * <p>
     * This method in not called by the default {@link #loadSettingsFrom(NodeSettingsRO, PortObjectSpec[])}
     * implementation.
     * </p>
     */
    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final DataTableSpec[] specs)
        throws NotConfigurableException {
        super.loadSettingsFrom(settings, specs);
    }

    @Override
    protected final void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DBSessionSummary sessionSummary = DBNodeDialogHelper.getDBSessionSummary(
            asDBPortObject(specs[DBLoaderNodeModel2.getDBIdx(specs.length)], true, false), true);
        if (ArrayUtils.contains(specs, null)) {
            throw new NotConfigurableException("Please connect all input ports");
        }
        m_inputPortObjectSpecifications = unmodifiableList(asList(specs));
        final DBType dbType = sessionSummary.getDBType();
        final SettingsModelDBType dbTypeModel = m_dbTypeModel;
        dbTypeModel.loadSettingsForDialog(settings, specs);
        // We have to test early.
        // When we update the UI, (flow variable) listeners save and load the settings,
        // which results in dbTypeModel's value being updated to the current database type.
        final boolean compatibleSettings = dbType.equals(dbTypeModel.getDbType());
        // The value of m_dbTypeModel cannot be used in the condition, because it
        // does not reflect the UI last shown to the user without saving (OK/Apply).
        if (!dbType.equals(m_dbType)) {
            final DBLoaderNode2<?, ?> implementation = DBLoaderNodeRegistry2.getInstance().getImplementation(dbType);
            if (implementation == null) {
                throw new NotConfigurableException(
                    "Data loading is not supported for the current database type: " + dbType.getName());
            }
            updateImplementation(implementation);
            m_dbType = dbType;
            getPanel().setPreferredSize(null);
            callBuildDialog(new DialogBuilder(this));
            final List<String> tabTitles = getTabTitles();
            if (!tabTitles.isEmpty()) {
                setSelected(tabTitles.get(0));
            }
        }
        // Load the original settings only if they were for the current database type.
        // Otherwise load empty settings to update the components' stored port object specifications.
        callLoadSettingsFrom(compatibleSettings ? settings : new NodeSettings("empty"), specs);
        callValidateInputPortsForDialog(specs);
    }

    /**
     * Removes all the <em>custom</em> tabs of the dialog.
     */
    protected void removeAllCustomTabs() {
        final Collection<String> customTabTitles = m_customTabTitles;
        for (final String customTabTitle : customTabTitles) {
            removeTab(customTabTitle);
        }
        customTabTitles.clear();
    }

    @Override
    protected final void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        final SettingsModelDBType dbTypeModel = m_dbTypeModel;
        dbTypeModel.setDbType(m_dbType);
        dbTypeModel.saveSettingsForDialog(settings);
        callSaveSettingsTo(settings);
    }

    /**
     * Gets the current input port object specifications.
     *
     * @return an unmodifiable list of {@link PortObjectSpec} objects.
     */
    public List<PortObjectSpec> getInputPortObjectSpecifications() {
        return m_inputPortObjectSpecifications;
    }

    @Override
    public void onClose() {
        super.onClose();
        onCloseInDialog();
    }

    @SuppressWarnings("unchecked")
    private <T> void onCloseInDialog() {
        final DBLoaderNode2<T, ?> implementation = (DBLoaderNode2<T, ?>)m_implementation;
        implementation.onCloseInDialog((T)m_customComponents);
    }

    @SuppressWarnings("unchecked")
    private <T> void callBuildDialog(final DialogBuilder builder) {
        final DBLoaderNode2<T, ?> implementation = (DBLoaderNode2<T, ?>)m_implementation;
        implementation.buildDialog(builder, m_dialogComponents, (T)m_customComponents);
    }

    @SuppressWarnings("unchecked")
    private <T> void callLoadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DBLoaderNode2<T, ?> implementation = (DBLoaderNode2<T, ?>)m_implementation;
        implementation.loadDialogSettingsFrom(settings, specs, m_unmodifiableDialogComponents, (T)m_customComponents);
    }

    @SuppressWarnings("unchecked")
    private <T> void callSaveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        final DBLoaderNode2<T, ?> implementation = (DBLoaderNode2<T, ?>)m_implementation;
        implementation.saveDialogSettingsTo(settings, m_unmodifiableDialogComponents, (T)m_customComponents);
    }

    @SuppressWarnings("unchecked")
    private <T> void callValidateInputPortsForDialog(final PortObjectSpec[] specs) throws NotConfigurableException {
        final DBLoaderNode2<T, ?> implementation = (DBLoaderNode2<T, ?>)m_implementation;
        implementation.validateInputPortsForDialog(specs, m_unmodifiableDialogComponents, (T)m_customComponents);
    }

    private <T> void updateImplementation(final DBLoaderNode2<T, ?> implementation) throws NotConfigurableException {
        removeAllCustomTabs();
        m_implementation = implementation;
        final T customComponents = implementation.createCustomDialogComponents(new DialogDelegate(this));
        m_customComponents = customComponents;
        final List<DialogComponent> dialogComponents = m_dialogComponents;
        dialogComponents.clear();
        final List<DialogComponent> newDialogComponents = implementation.createDialogComponents(customComponents);
        if (newDialogComponents != null) {
            dialogComponents.addAll(newDialogComponents);
        }
    }

    /**
     * Gets the nodes {@link PortsConfiguration}.
     *
     * @return the PortsConfiguration
     */
    public Optional<? extends PortsConfiguration> getPortsConfiguration() {
        return m_creationConfig.getPortConfig();
    }
}
