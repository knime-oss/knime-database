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

package org.knime.database.node.io.delete.filter;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ChangeListener;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.data.filter.row.dialog.component.DefaultRowFilterElementFactory;
import org.knime.base.data.filter.row.dialog.component.RowFilterComponent;
import org.knime.base.data.filter.row.dialog.component.RowFilterElementFactory;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.context.NodeCreationConfiguration;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.NodeContext;
import org.knime.core.util.SwingWorkerWithContext;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.rowfilter.panel.DBOperatorPanelParameters;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.model.DBTable;
import org.knime.database.node.component.dbrowser.DBTableSelectorDialogComponent;
import org.knime.database.node.component.dbrowser.VariableModelCreator;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBPortObject;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * This is the dialog for the database delete filter node.
 *
 * @author Zkriya Rakhimberdiyev
 */
public class DBDeleteFilterNodeDialog extends NodeDialogPane {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBDeleteFilterNodeDialog.class);

    private final DBDeleteFilterConfig m_config =
        new DBDeleteFilterConfig(DBDeleteFilterNodeModel.CFG_CONDITIONS, DBDeleteFilterNodeModel.GROUP_TYPES);

    private final RowFilterElementFactory m_elementFactory = new DefaultRowFilterElementFactory();

    private final RowFilterComponent m_rowFilterComponent =
        new RowFilterComponent(m_config.getRowFilterModel(), m_elementFactory, false);

    private final DBTableSelectorDialogComponent m_tableSelectorComponent;

    private final AtomicReference<ExecutionMonitor> m_executionMonitor = new AtomicReference<>();

    private DBPortObject m_portObject;

    private ChangeListener m_changeListener = event -> updateRowFilterComponent(true);

    /**
     * Constructs a new {@link DBFilterRowNodeDialog} object.
     *
     * @param creationConfig {@link NodeCreationConfiguration}
     */
    DBDeleteFilterNodeDialog(final NodeCreationConfiguration creationConfig) {
        m_tableSelectorComponent = new DBTableSelectorDialogComponent(m_config.getTableModel(), 0, true,
            "Table to delete from ", "Select a table", "Database Metadata Browser", // Forced line break.
            (VariableModelCreator<String>)(keys, type) -> createFlowVariableModel(keys, type));

        m_tableSelectorComponent.getModel().addChangeListener(m_changeListener);

        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(m_tableSelectorComponent.getComponentPanel(), gbc);

        final JPanel rowFilter = m_rowFilterComponent.getPanel();
        rowFilter.setBorder(BorderFactory.createTitledBorder("Conditions"));
        rowFilter.setBorder(new EmptyBorder(2, 2, 2, 2));

        gbc.gridy++;
        panel.add(rowFilter, gbc);
        super.addTab("Settings", panel);
    }

    private void updateRowFilterComponent(final boolean tableSpecChanged) {
        final ExecutionMonitor monitor = new ExecutionMonitor();
        if (m_executionMonitor.compareAndSet(null, monitor)) {

            NodeContext.pushContext(NodeContext.getContext());
            try {
                setTableSpec(monitor, tableSpecChanged);
            } finally {
                //remove the previously set NodeContext
                NodeContext.removeLastContext();
            }
        } else {
            cancelUpdateTableSpec();
        }
    }

    private void setTableSpec(final ExecutionMonitor exec, final boolean tableSpecChanged) {
        Objects.requireNonNull(exec, "monitor");

        new SwingWorkerWithContext<Void, Void>() {
            @Override
            protected Void doInBackgroundWithContext() throws Exception {
                setTableSpec();
                return null;
            }

            @Override
            protected void doneWithContext() {
                if (m_executionMonitor.get() != exec) {
                    // This is no longer the current operation. (It has been canceled.)
                    return;
                }
                String errorMessage = null;
                try {
                    super.get();

                } catch (InterruptedException | ExecutionException e) {
                    errorMessage = "Error during fetching data from the database: " + e.getMessage();
                    LOGGER.warn(errorMessage, e);
                }

                // Only remove the monitor of this load operation.
                // Not in a finally block to allow cancelling if an exception slips through.
                if (!m_executionMonitor.compareAndSet(exec, null)) {
                    // This should never happen.
                    LOGGER.warn("The execution monitor has been replaced on a thred other than the EDT.");
                }
            }

            private void setTableSpec() throws CanceledExecutionException, InvalidSettingsException, SQLException {
                try {
                    if (m_portObject != null && StringUtils.isNotBlank(m_config.getTableModel().getTable())) {

                        final DBSession session = m_portObject.getDBSession();

                        final DBTypeMappingService<?, ?> mappingService =
                            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

                        final DataTypeMappingConfiguration<SQLType> externalToKnime =
                            m_portObject.getExternalToKnimeTypeMapping().resolve(mappingService,
                                DataTypeMappingDirection.EXTERNAL_TO_KNIME);

                        final DBTable table = m_config.getTableModel().toDBTable();
                        final SQLQuery query = session.getDialect().dataManipulation().createSelectStatement(table);

                        final DBDataObject dataObject =
                            session.getAgent(DBMetadataReader.class).getDBDataObject(exec, query, externalToKnime);

                        final DBOperatorPanelParameters parameters =
                            new DBOperatorPanelParameters(session, dataObject, externalToKnime);

                        final DBOperatorRegistry operatorRegistry = DBOperatorRegistry.getInstance(session.getDBType());

                        if (tableSpecChanged) {
                            //Store current state of root node
                            m_config.getRowFilterModel().setRoot(m_rowFilterComponent.getRootNode());
                        }
                        m_rowFilterComponent.setDataTableSpec(dataObject.getKNIMETableSpec(),
                            parameters, operatorRegistry);
                    }

                } catch (CanceledExecutionException | InvalidSettingsException | SQLException ex) {
                    if (LOGGER.isDebugEnabled()) {
                        LOGGER.debug("Preview data retrieval: " + ex.getMessage(), ex);
                    }
                    throw ex;
                }
            }
        }.execute();
    }

    private void cancelUpdateTableSpec() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new UnsupportedOperationException("Must be run on the EDT.");
        }
        final ExecutionMonitor monitor = m_executionMonitor.getAndSet(null);
        if (monitor != null) {
            monitor.getProgressMonitor().setExecuteCanceled();
        }
    }

    @Override
    public void onClose() {
        m_rowFilterComponent.cancelEveryExecution();
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {

        try {
            m_portObject = DBNodeDialogHelper.asDBPortObject(specs[0]);
            //Load row filter configurations
            m_config.getRowFilterModel().loadValidatedSettingsFrom(settings);

            if (m_portObject != null && m_config.getRowFilterModel().getRoot() == null) {
                //If root node is null then initialize row filter component
                //with empty table spec in order to not get NullPointerException
                final DBSession session = m_portObject.getDBSession();
                m_rowFilterComponent.setDataTableSpec(new DataTableSpec(), null,
                    DBOperatorRegistry.getInstance(session.getDBType()));
            }

            //Remove change listener before loading settings
            m_tableSelectorComponent.getModel().removeChangeListener(m_changeListener);

            m_tableSelectorComponent.loadSettingsFrom(settings, specs);
            //Add change listener after loading settings
            m_tableSelectorComponent.getModel().addChangeListener(m_changeListener);

            updateRowFilterComponent(false);
        } catch (InvalidSettingsException ex) {
            m_tableSelectorComponent.getModel().addChangeListener(m_changeListener);
            throw new NotConfigurableException(ex.getMessage());
        }
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        if (m_portObject != null) {
            m_config.setTypeModel(m_portObject.getDBSession().getDBType());
            m_config.getTypeModel().saveSettingsTo(settings);
        }
        m_tableSelectorComponent.saveSettingsTo(settings);
        m_rowFilterComponent.saveSettingsTo(settings);
    }
}
