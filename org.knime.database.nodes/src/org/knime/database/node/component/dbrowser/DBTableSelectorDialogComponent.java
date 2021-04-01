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

package org.knime.database.node.component.dbrowser;

import java.awt.BorderLayout;
import java.sql.SQLType;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import org.apache.commons.lang3.tuple.Triple;
import org.knime.core.node.FlowVariableModel;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.util.Pair;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.component.dbrowser.filter.selected.SelectedColumnContainerFilter;
import org.knime.database.node.component.dbrowser.filter.selection.SelectionTableFilter;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBPortObject;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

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
     * @param portIdx the index of the {@link DBPortObject} to use to retrieve the meta data
     * @param viewEnabled <code>true</code> if view selection is enabled, false otherwise
     * @param creator {@link FlowVariableModelCreator} or {@code null}
     */
    @Deprecated
    public DBTableSelectorDialogComponent(final SettingsModelDBMetadata model, final int portIdx,
        final boolean viewEnabled, final FlowVariableModelCreator creator) {
        this(model, portIdx, viewEnabled, "Database Metadata Browser", "Show browser", "Database Metadata Browser",
            creator);
    }

    /**
     * Constructor for the table selector dialog component.
     *
     * @param model the settingsmodel for the DB metadata
     * @param portIdx the index of the {@link DBPortObject} to use to retrieve the meta data
     * @param viewEnabled <code>true</code> if view selection is enabled, false otherwise
     * @param borderLabel of the component
     * @param buttonText text of button that will open the dialog
     * @param dialogTitle title of the dialog
     * @param creator {@link FlowVariableModelCreator} or {@code null}
     */
    public DBTableSelectorDialogComponent(final SettingsModelDBMetadata model, final int portIdx,
        final boolean viewEnabled, final String borderLabel, final String buttonText, final String dialogTitle,
        final FlowVariableModelCreator creator) {
        this(model, portIdx, viewEnabled, borderLabel, buttonText, dialogTitle, false, creator);
    }

    /**
     * Constructor for the table selector dialog component.
     *
     * @param model the settingsmodel for the DB metadata
     * @param portIdx the index of the {@link DBPortObject} to use to retrieve the meta data
     * @param viewEnabled <code>true</code> if view selection is enabled, false otherwise
     * @param borderLabel of the component
     * @param buttonText text of button that will open the dialog
     * @param dialogTitle title of the dialog
     * @param creator {@link VariableModelCreator} or {@code null}
     * @since 4.4
     */
    public DBTableSelectorDialogComponent(final SettingsModelDBMetadata model, final int portIdx,
        final boolean viewEnabled, final String borderLabel, final String buttonText, final String dialogTitle,
        final VariableModelCreator<String> creator) {
        this(model, portIdx, viewEnabled, borderLabel, buttonText, dialogTitle, false, creator);
    }

    /**
     * Constructor for the table selector dialog component.
     *
     * @param model the settingsmodel for the DB metadata
     * @param portIdx the index of the {@link DBPortObject} to use to retrieve the meta data
     * @param viewEnabled <code>true</code> if view selection is enabled, false otherwise
     * @param borderLabel of the component
     * @param buttonText text of button that will open the dialog
     * @param dialogTitle title of the dialog
     * @param verticalLayout <code>true</code> if input boxes should be vertically arranged
     * @param creator {@link VariableModelCreator} or {@code null}
     * @since 4.4
     */
    public DBTableSelectorDialogComponent(final SettingsModelDBMetadata model, final int portIdx,
        final boolean viewEnabled, final String borderLabel, final String buttonText, final String dialogTitle,
        final boolean verticalLayout, final VariableModelCreator<String> creator) {
        super(model);
        if (portIdx < 0) {
            throw new IllegalArgumentException("DBSessionPortObject must not be negative");
        }
        m_portIdx = portIdx;

        final JPanel existingPanel = getComponentPanel();

        // add variable editor button if so desired
        final Triple<FlowVariableModel, FlowVariableModel, FlowVariableModel> fvm;
        if (creator != null) {
            fvm = model.registerVariableModels(creator);
            fvm.getLeft().addChangeListener(
                evt -> getModel().setEnabled(!fvm.getLeft().isVariableReplacementEnabled()));
            fvm.getMiddle().addChangeListener(
                evt -> getModel().setEnabled(!fvm.getMiddle().isVariableReplacementEnabled()));
            fvm.getRight().addChangeListener(
                evt -> getModel().setEnabled(!fvm.getRight().isVariableReplacementEnabled()));
        } else {
            fvm = null;
        }

        m_panel = new DBTableSelectorPanel(null, borderLabel, buttonText, dialogTitle,
            new SelectionTableFilter(viewEnabled), new SelectedColumnContainerFilter(), verticalLayout, fvm);
        //listen to changes in the panel to keep the model in sync
        m_panel.addChangeListener(e -> updateModel());

        existingPanel.setLayout(new BorderLayout());
        existingPanel.add(m_panel, BorderLayout.NORTH);
        existingPanel.setBorder(new EmptyBorder(10, 0, 0, 0));

        model.prependChangeListener((final ChangeEvent e) -> {
            updateComponent();
        });

        updateComponent();
    }

    /**
     * Constructor for the table selector dialog component.
     *
     * @param model the settingsmodel for the DB metadata
     * @param portIdx the index of the {@link DBPortObject} to use to retrieve the meta data
     * @param viewEnabled <code>true</code> if view selection is enabled, false otherwise
     * @param borderLabel of the component
     * @param buttonText text of button that will open the dialog
     * @param dialogTitle title of the dialog
     * @param verticalLayout <code>true</code> if input boxes should be vertically arranged
     * @param creator {@link FlowVariableModelCreator} or {@code null}
     */
    public DBTableSelectorDialogComponent(final SettingsModelDBMetadata model, final int portIdx,
        final boolean viewEnabled, final String borderLabel, final String buttonText, final String dialogTitle,
        final boolean verticalLayout, final FlowVariableModelCreator creator) {
        super(model);
        if (portIdx < 0) {
            throw new IllegalArgumentException("DBSessionPortObject must not be negative");
        }
        m_portIdx = portIdx;

        final JPanel existingPanel = getComponentPanel();

        // add variable editor button if so desired
        final Pair<FlowVariableModel, FlowVariableModel> fvm;
        if (creator != null) {
            fvm = model.registerFlowVariableModels(creator);
            fvm.getFirst().addChangeListener(new ChangeListener() {
                @Override
                public void stateChanged(final ChangeEvent evt) {
                    getModel().setEnabled(!fvm.getFirst().isVariableReplacementEnabled());
                }
            });
            fvm.getSecond().addChangeListener(new ChangeListener() {
                @Override
                public void stateChanged(final ChangeEvent evt) {
                    getModel().setEnabled(!fvm.getSecond().isVariableReplacementEnabled());
                }
            });
        } else {
            fvm = null;
        }

        m_panel = new DBTableSelectorPanel(null, borderLabel, buttonText, dialogTitle,
            new SelectionTableFilter(viewEnabled), new SelectedColumnContainerFilter(), verticalLayout, fvm);
        //listen to changes in the panel to keep the model in sync
        m_panel.addChangeListener(e -> updateModel());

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
        final String catalog = m_panel.getCatalog();
        final String newSchema = m_panel.getSchema();
        final String newTable = m_panel.getTable();

        final SettingsModelDBMetadata model = (SettingsModelDBMetadata)getModel();
        model.setValues(catalog, newSchema, newTable);

    }

    @Override
    protected void updateComponent() {
        final PortObjectSpec spec = getLastTableSpec(m_portIdx);
        final DBPortObject dbPortObject = (DBPortObject)spec;
        final DBSession session = DBNodeDialogHelper.getDBSession(dbPortObject).orElse(null);
        if (dbPortObject != null && session != null) {
            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
            m_panel.updateMetadataReader(metadataReader);
            final DBTypeMappingService<?, ?> mappingService =
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
            final DataTypeMappingConfiguration<SQLType> externalToKnime;
            try {
                externalToKnime = dbPortObject.getExternalToKnimeTypeMapping().resolve(mappingService,
                    DataTypeMappingDirection.EXTERNAL_TO_KNIME);
            } catch (final InvalidSettingsException e) {
                throw new IllegalStateException(e.getMessage(), e);
            }
            m_panel.setDataTypeMapping(() -> externalToKnime);

        } else {
            m_panel.updateMetadataReader(null);
        }

        final SettingsModelDBMetadata model = (SettingsModelDBMetadata)getModel();
        m_panel.setValues(model.getCatalog(), model.getSchema(), model.getTable());
        setEnabledComponents(model.isEnabled());

        getComponentPanel().updateUI();
    }

    @Override
    protected void validateSettingsBeforeSave() throws InvalidSettingsException {
        updateModel();

    }

    @Override
    protected void checkConfigurabilityBeforeLoad(final PortObjectSpec[] specs) throws NotConfigurableException {
        // nothing to do

    }

    @Override
    protected void setEnabledComponents(final boolean enabled) {
        m_panel.setEnabled(enabled);

    }

    @Override
    public void setToolTipText(final String text) {
        m_panel.setToolTipText(text);

    }

}
