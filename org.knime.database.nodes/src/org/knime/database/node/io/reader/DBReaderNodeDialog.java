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
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;

import org.knime.core.data.DataType;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DefaultNodeSettingsPane;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.DBSession;
import org.knime.database.api.impl.TypeConverterUtil;
import org.knime.database.node.io.reader.util.DBReaderConfig;
import org.knime.database.node.io.reader.util.DBReaderTable;
import org.knime.database.node.io.reader.util.DBReaderTableModel;
import org.knime.database.node.tablecreator.util.KNIMETypeCellEditor;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 *
 * @author Mor_Kalla
 */
public class DBReaderNodeDialog extends DefaultNodeSettingsPane {

    private static final int PANEL_DEFAULT_WIDTH = 720;

    private static final int PANEL_DEFAULT_HEIGHT = 380;

    private final DBReaderTableModel m_model = new DBReaderTableModel();

    private final DBReaderConfig m_config = new DBReaderConfig();

    private KNIMETypeCellEditor m_knimeTypeEditor;

    private final DBReaderTable m_table;

    /**
     * Constructor for class DBReaderNodeDialog.
     *
     */
    public DBReaderNodeDialog() {
        super();
        final JPanel panel = new JPanel(new BorderLayout());
        panel.setPreferredSize(new Dimension(PANEL_DEFAULT_WIDTH, PANEL_DEFAULT_HEIGHT));

        m_table = new DBReaderTable(m_model);
        m_table.getTableHeader().setReorderingAllowed(false);
        final JScrollPane scrollPane = new JScrollPane(m_table);

        TableColumn knimeTypeColumn = m_table.getColumnModel().getColumn(DBReaderTableModel.COLUMN_KNIME_TYPE_IDX);
        m_knimeTypeEditor = new KNIMETypeCellEditor();
        knimeTypeColumn.setCellEditor(m_knimeTypeEditor);
        knimeTypeColumn.setCellRenderer(new DefaultTableCellRenderer() {

            private static final long serialVersionUID = 1L;

            /**
             * {@inheritDoc}
             */
            @Override
            protected void setValue(final Object value) {
                DataType dt = (DataType)value;
                if (dt == null) {
                    setText("");
                } else {
                    setText(dt.toString());
                    setIcon(dt.getIcon());
                }
            }
        });


        panel.add(scrollPane);

        super.addTab("Converter Selection", panel);
    }

    @Override
    public void loadAdditionalSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {

        if (specs[0]==null) {
            throw new NotConfigurableException("Missing input parameter.");
        }

        final DBDataPortObjectSpec sessionSpec = (DBDataPortObjectSpec)specs[0];

        final DBSession dbSession = sessionSpec.getDBSession();
        DBDataObject dbDataObject = sessionSpec.getData();
        TypeConverterUtil typeConverterUtil = new TypeConverterUtil(dbSession.getTypeConverterRegistry(), dbSession.getDBType().getName());

        m_model.loadData(dbDataObject, typeConverterUtil);
        m_table.setCellEditorsByType(m_model.getCellEditors());

    }


}
