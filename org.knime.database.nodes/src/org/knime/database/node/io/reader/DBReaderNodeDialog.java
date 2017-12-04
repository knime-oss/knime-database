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
package org.knime.database.node.io.reader;

import java.awt.BorderLayout;
import java.awt.Dimension;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DefaultNodeSettingsPane;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.api.DBSession;
import org.knime.database.node.io.reader.util.DBReaderCellEditor;
import org.knime.database.node.io.reader.util.DBReaderConfig;
import org.knime.database.node.io.reader.util.DBReaderKnimeTypeColumnCellRenderer;
import org.knime.database.node.io.reader.util.DBReaderSQLTypeColumnCellRenderer;
import org.knime.database.node.io.reader.util.DBReaderTableModel;
import org.knime.database.node.io.reader.util.DBReaderTableMouseListener;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Mor_Kalla
 */
public class DBReaderNodeDialog extends DefaultNodeSettingsPane {

    private static final int PANEL_DEFAULT_WIDTH = 720;

    private static final int PANEL_DEFAULT_HEIGHT = 380;

    private final DBReaderTableModel m_model = new DBReaderTableModel();

    private final DBReaderConfig m_config = new DBReaderConfig();

    private DBReaderCellEditor m_knimeTypeEditor;

    private DBReaderKnimeTypeColumnCellRenderer m_knimeTypeRenderer;

    private final JTable m_table;

    private DBReaderTableMouseListener m_dbReaderTableMouseListener;

    /**
     * Default Constructor.
     *
     */
    public DBReaderNodeDialog() {
        super();
        final JPanel panel = new JPanel(new BorderLayout());
        panel.setPreferredSize(new Dimension(PANEL_DEFAULT_WIDTH, PANEL_DEFAULT_HEIGHT));

        m_table = new JTable(m_model);
        m_table.getTableHeader().setReorderingAllowed(false);
        m_table.setFillsViewportHeight(true);
        m_dbReaderTableMouseListener = new DBReaderTableMouseListener();
        m_table.addMouseListener(m_dbReaderTableMouseListener);
        final JScrollPane scrollPane = new JScrollPane(m_table);

        TableColumnModel tableModel = m_table.getColumnModel();
        TableColumn sqlTypeColumn = tableModel.getColumn(DBReaderTableModel.COLUMN_SQL_TYPE_IDX);

        sqlTypeColumn.setCellRenderer(new DBReaderSQLTypeColumnCellRenderer());
        TableColumn knimeTypeColumn = tableModel.getColumn(DBReaderTableModel.COLUMN_KNIME_TYPE_IDX);
        m_knimeTypeEditor = new DBReaderCellEditor();
        m_knimeTypeRenderer = new DBReaderKnimeTypeColumnCellRenderer();
        knimeTypeColumn.setCellEditor(m_knimeTypeEditor);
        knimeTypeColumn.setCellRenderer(m_knimeTypeRenderer);

        panel.add(scrollPane);

        super.addTab("Converter Selection", panel);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void loadAdditionalSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {

        if (specs[0] == null || !(specs[0] instanceof DBDataPortObjectSpec)) {
            throw new NotConfigurableException("Wrong input parameter.");
        }

        final DBDataPortObjectSpec sessionSpec = (DBDataPortObjectSpec)specs[0];
        m_config.loadValidatedSettingsForDialog(settings, sessionSpec);

        final DBSession dbSession = sessionSpec.getDBSession();
        final DBTypeConverterRegistry dbTypeConverterRegistry = dbSession.getTypeConverterRegistry();

        m_dbReaderTableMouseListener.setDbTypeConverterRegistry(dbTypeConverterRegistry);

        m_knimeTypeEditor.setDBTypeConverterRegistry(dbTypeConverterRegistry);
        m_knimeTypeRenderer.setDBTypeConverterRegistry(dbTypeConverterRegistry);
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
