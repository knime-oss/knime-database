/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   2017. nov. 7. (Mor_Kalla): created
 */
package org.knime.database.node.io.writer;

import static org.knime.database.node.io.converter.TypeSelectorTableModel.COLUMN_CONVERT_TO_TYPE_IDX;
import static org.knime.database.node.io.converter.TypeSelectorTableModel.COLUMN_TYPE_IDX;
import static org.knime.database.node.util.PortSpecHelper.isClassNotEqual;

import java.awt.BorderLayout;
import java.awt.Dimension;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DefaultNodeSettingsPane;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.DialogComponentNumber;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.api.DBSession;
import org.knime.database.metadata.dialog.DBTableSelectorDialogComponent;
import org.knime.database.node.io.writer.util.DBWriterCellEditor;
import org.knime.database.node.io.writer.util.DBWriterConfig;
import org.knime.database.node.io.writer.util.DBWriterKnimeTypeColumnCellRenderer;
import org.knime.database.node.io.writer.util.DBWriterSQLTypeColumnCellRenderer;
import org.knime.database.node.io.writer.util.DBWriterTableModel;
import org.knime.database.node.io.writer.util.DBWriterTableMouseListener;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Viktor Buria, KNIME
 */
public class DBWriterNodeDialog extends DefaultNodeSettingsPane {

    private static final int PANEL_DEFAULT_WIDTH = 720;

    private static final int PANEL_DEFAULT_HEIGHT = 380;

    private final DBWriterTableModel m_model = new DBWriterTableModel();

    private final DBWriterConfig m_config = new DBWriterConfig();

    private final DBWriterCellEditor m_sqlTypeEditor;

    private final DBWriterSQLTypeColumnCellRenderer m_sqlTypeRenderer;

    private final JTable m_table;

    private final DBWriterTableMouseListener m_dbReaderTableMouseListener;

    private final DBTableSelectorDialogComponent m_tableSelector =
        new DBTableSelectorDialogComponent(m_config.getTableSelector(), 1, true);

    private final DialogComponentNumber m_batchSize =
        new DialogComponentNumber(m_config.getBatchSize(), "Batch Size:", 1);

    private final DialogComponentBoolean m_failOnError =
        new DialogComponentBoolean(m_config.getFailOnError(), "Fail if an error occurs");

    /**
     * Default Constructor.
     *
     */
    public DBWriterNodeDialog() {
        addDialogComponent(m_tableSelector);
        addDialogComponent(m_batchSize);
        addDialogComponent(m_failOnError);

        final JPanel panel = new JPanel(new BorderLayout());
        panel.setPreferredSize(new Dimension(PANEL_DEFAULT_WIDTH, PANEL_DEFAULT_HEIGHT));

        m_table = new JTable(m_model);
        m_table.getTableHeader().setReorderingAllowed(false);
        m_table.setFillsViewportHeight(true);
        m_dbReaderTableMouseListener = new DBWriterTableMouseListener();
        m_table.addMouseListener(m_dbReaderTableMouseListener);
        final JScrollPane scrollPane = new JScrollPane(m_table);

        TableColumnModel tableModel = m_table.getColumnModel();

        TableColumn knimeTypeColumn = tableModel.getColumn(COLUMN_TYPE_IDX);
        knimeTypeColumn.setCellRenderer(new DBWriterKnimeTypeColumnCellRenderer());

        TableColumn sqlTypeColumn = tableModel.getColumn(COLUMN_CONVERT_TO_TYPE_IDX);
        m_sqlTypeEditor = new DBWriterCellEditor();
        sqlTypeColumn.setCellEditor(m_sqlTypeEditor);
        m_sqlTypeRenderer = new DBWriterSQLTypeColumnCellRenderer();
        sqlTypeColumn.setCellRenderer(m_sqlTypeRenderer);

        panel.add(scrollPane);
        super.addTab("Converter Selection", panel);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void loadAdditionalSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {

        if (isClassNotEqual(specs[0], DataTableSpec.class)
            || isClassNotEqual(specs[1], DBSessionPortObjectSpec.class)) {
            throw new NotConfigurableException("Wrong input port specifications");
        }

        final DataTableSpec tableSpec = (DataTableSpec)specs[0];
        final DBSessionPortObjectSpec sessionSpec = (DBSessionPortObjectSpec)specs[1];
        final DBSession dbSession = sessionSpec.getDBSession();

        m_config.loadValidatedSettingsForDialog(settings, tableSpec, dbSession);

        final DBTypeConverterRegistry typeConverterRegistry = dbSession.getTypeConverterRegistry();

        m_dbReaderTableMouseListener.setconverterRegistry(typeConverterRegistry);

        m_sqlTypeEditor.setDBTypeConverterRegistry(typeConverterRegistry);
        m_sqlTypeRenderer.setDBTypeConverterRegistry(typeConverterRegistry);
        m_model.updateElements(m_config.getRows());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void saveAdditionalSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_config.saveSettingsTo(settings);
    }

}
