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
 *   Mar 20, 2017 (adewi): created
 */
package org.knime.database.node.component.dbrowser;

import java.awt.BorderLayout;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ChangeEvent;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.node.component.dbrowser.filter.selected.SelectedColumnContainerFilter;
import org.knime.database.node.component.dbrowser.filter.selection.SelectionTableFilter;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * Dialog component for database table selector.
 *
 * @author Andisa Dewi, KNIME.com, Berlin, Germany
 */
public class DBTableSelectorDialogComponent extends DialogComponent {

    private final DBTableSelectorPanel m_panel;

    private int m_portIdx;

    /**
     * Constructor for the table selector dialog component.
     *
     * @param model the settingsmodel for the DB metadata
     * @param portIdx the index of the {@link DBSessionPortObjectSpec} to use to retrieve the meta data
     * @param viewEnabled <code>true</code> if view selection is enabled, false otherwise
     */
    public DBTableSelectorDialogComponent(final SettingsModelDBMetadata model, final int portIdx,
        final boolean viewEnabled) {
        this(model, portIdx, viewEnabled, "Database Metadata Browser", "Show browser", "Database Metadata Browser");
    }

    /**
     * Constructor for the table selector dialog component.
     *
     * @param model the settingsmodel for the DB metadata
     * @param portIdx the index of the {@link DBSessionPortObjectSpec} to use to retrieve the meta data
     * @param viewEnabled <code>true</code> if view selection is enabled, false otherwise
     * @param borderLabel of the component
     * @param buttonText text of button that will open the dialog
     * @param dialogTitle
     */
    public DBTableSelectorDialogComponent(final SettingsModelDBMetadata model, final int portIdx,
        final boolean viewEnabled, final String borderLabel, final String buttonText, final String dialogTitle) {
        super(model);
        if (portIdx < 0) {
            throw new IllegalArgumentException("DBSessionPortObject must not be negative");
        }
        m_portIdx = portIdx;

        final JPanel existingPanel = getComponentPanel();

        m_panel = new DBTableSelectorPanel(null, borderLabel, buttonText, dialogTitle,
            new SelectionTableFilter(viewEnabled), new SelectedColumnContainerFilter());

        existingPanel.setLayout(new BorderLayout());
        existingPanel.add(m_panel, BorderLayout.NORTH);
        existingPanel.setBorder(new EmptyBorder(10, 0, 0, 0));

        model.prependChangeListener((final ChangeEvent e) -> {
            updateComponent();
        });

        updateComponent();
    }

    /**
     * Update the schema and table name in the settingsmodel.
     */
    protected void updateModel() {
        String newSchema = m_panel.getSchema();
        String newTable = m_panel.getTable();

        SettingsModelDBMetadata model = (SettingsModelDBMetadata)getModel();
        model.setValues(newSchema, newTable);

    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void updateComponent() {
        final PortObjectSpec spec = getLastTableSpec(m_portIdx);
        if (spec instanceof DBSessionPortObjectSpec) {
            final DBSessionPortObjectSpec dbSpec = (DBSessionPortObjectSpec)spec;
            final DBSession dbSession = dbSpec.getDBSession();
            final DBMetadataProvider metadataProvider = dbSession.getDBMetadataProvider();
            final DBTypeConverterRegistry dbTypeConverterRegistry = dbSession.getTypeConverterRegistry();

            updateMetadataProviderAndTypeConverterUtil(metadataProvider, dbTypeConverterRegistry);
        } else {
            updateMetadataProviderAndTypeConverterUtil(null, null);
        }
        final SettingsModelDBMetadata model = (SettingsModelDBMetadata)getModel();

        m_panel.setSchema(model.getSchema());
        m_panel.setTable(model.getTable());

        // update enable status
        setEnabledComponents(model.isEnabled());

        getComponentPanel().updateUI();

    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettingsBeforeSave() throws InvalidSettingsException {
        updateModel();

    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void checkConfigurabilityBeforeLoad(final PortObjectSpec[] specs) throws NotConfigurableException {
        // nothing to do

    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void setEnabledComponents(final boolean enabled) {
        m_panel.setEnabled(enabled);

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setToolTipText(final String text) {
        m_panel.setToolTipText(text);

    }

    /**
     * Update metadata provider
     *
     * @param dbMetadata the metadata provider to be updated
     * @param dbTypeConverterRegistry from database session data
     */
    public void updateMetadataProviderAndTypeConverterUtil(final DBMetadataProvider dbMetadata,
        final DBTypeConverterRegistry dbTypeConverterRegistry) {
        m_panel.updateMetadataProviderAndDBTypeConverterRegistry(dbMetadata, dbTypeConverterRegistry);
    }

}
