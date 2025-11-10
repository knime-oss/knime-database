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
package org.knime.database.node.manipulation.query;

import static org.knime.core.webui.node.view.table.RowHeightPersistorUtil.LEGACY_CUSTOM_ROW_HEIGHT_COMPACT;

import java.io.IOException;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.NodeLogger;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettingsSerializer;
import org.knime.core.webui.node.dialog.defaultdialog.setting.selection.SelectionMode;
import org.knime.core.webui.node.dialog.scripting.OutputTablePreviewUtils.OutputTableInitialDataSupplier;
import org.knime.core.webui.node.view.table.TableViewViewSettings;
import org.knime.core.webui.node.view.table.TableViewViewSettings.RowHeightMode;
import org.knime.core.webui.node.view.table.TableViewViewSettings.VerticalPaddingMode;
import org.knime.core.webui.node.view.table.data.DataType;
import org.knime.core.webui.node.view.table.data.Table;
import org.knime.core.webui.node.view.table.data.TableViewInitialData;

/**
 * Holds a preview table that can be shown in the node dialog by providing the initial data for the Table UI Extension.
 *
 * @author Benjamin Wilhelm, KNIME GmbH, Berlin, Germany
 */
@SuppressWarnings("restriction") // usage of internal TableView API
public final class DBOutputTablePreview implements OutputTableInitialDataSupplier {
    // NOTE: This needs to be public to be accessible as a service

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBOutputTablePreview.class);

    private DBPreviewTable m_table;

    /**
     * Called by the frontend client to get the initial table data.
     *
     * @return serialized table view initial data, or null if no table is available
     */
    @Override
    public String getInitialData() {
        if (m_table == null) {
            return null;
        }

        try {
            return new DefaultNodeSettingsSerializer<>().serialize(Map.of("result", createInitialData(m_table)));
        } catch (IOException e) {
            LOGGER.error("Failed to serialize table preview data", e);
            return null;
        }
    }

    /**
     * Updates the table data shown in the preview.
     *
     * @param resultTable the table to show in the preview
     */
    public void updateTable(final DBPreviewTable resultTable) {
        m_table = resultTable;
    }

    private static TableViewInitialData createInitialData(final DBPreviewTable table) {
        var spec = table.spec();
        var numRows = table.getNumRows();

        return new TableViewInitialData() {

            @Override
            public Table getTable() {
                return table.getTable();
            }

            @Override
            public TableViewViewSettings getSettings() {
                return getSettingsForPreview(spec, numRows);
            }

            @Override
            public Map<String, DataType> getDataTypes() {
                return IntStream.range(0, spec.getNumColumns()) //
                    .mapToObj(spec::getColumnSpec) //
                    .map(DataColumnSpec::getType) //
                    .distinct() //
                    .map(type -> Map.entry(String.valueOf(type.hashCode()), DataType.create(type))) //
                    .collect(Collectors.toMap(Entry::getKey, Entry::getValue));
            }

            @Override
            public Map<String, String[]> getColumnDomainValues() {
                return Map.of();
            }
        };
    }

    private static TableViewViewSettings getSettingsForPreview(final DataTableSpec tableSpec, final int numRows) {
        var settings = new TableViewViewSettings(tableSpec);
        settings.m_enableGlobalSearch = false;
        settings.m_enableSortingByHeader = false;
        settings.m_enableColumnSearch = false;
        settings.m_rowHeightMode = RowHeightMode.CUSTOM;
        settings.m_verticalPaddingMode = VerticalPaddingMode.COMPACT;
        settings.m_customRowHeight = LEGACY_CUSTOM_ROW_HEIGHT_COMPACT;
        settings.m_selectionMode = SelectionMode.OFF;
        settings.m_showColumnDataType = true;
        settings.m_title = "";
        // enable pagination in order to not lazily fetch data (there isn't any) after the initial data
        settings.m_enablePagination = true;
        // set the page size to the number of rows so that no page buttons show up
        settings.m_pageSize = numRows;
        settings.m_enableRendererSelection = false;
        settings.m_showRowKeys = true;
        settings.m_showRowIndices = true;
        settings.m_showOnlySelectedRowsConfigurable = false;
        settings.m_showTableSize = false;
        return settings;
    }
}
