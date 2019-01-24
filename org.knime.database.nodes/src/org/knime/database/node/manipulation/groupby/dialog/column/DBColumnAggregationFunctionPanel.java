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

package org.knime.database.node.manipulation.groupby.dialog.column;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.swing.JPopupMenu;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;

import org.knime.base.data.aggregation.ColumnAggregator;
import org.knime.base.data.aggregation.dialogutil.AggregationFunctionAndRowTableCellRenderer;
import org.knime.base.data.aggregation.dialogutil.AggregationFunctionRowTableCellRenderer;
import org.knime.base.data.aggregation.dialogutil.AggregationFunctionRowTableCellRenderer.ValueRenderer;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.collection.CollectionCellFactory;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.database.aggregation.AggregationFunctionProvider;
import org.knime.core.node.util.DataColumnSpecListCellRenderer;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.CountDistinctDBAggregationFunction;
import org.knime.database.node.manipulation.groupby.dialog.AbstractDBAggregationPanel;
import org.knime.database.node.manipulation.groupby.dialog.DBAggregationFunctionProvider;

/**
 * This class creates the aggregation column panel that allows the user to define the aggregation columns and their
 * aggregation method.
 *
 * @author Mor Kalla
 */
public class DBColumnAggregationFunctionPanel extends AbstractDBAggregationPanel<DBAggregationFunction,
        DBColumnAggregationFunctionTableModel, DBColumnAggregationFunctionRow, DataColumnSpec> {

    /**
     * This field holds all columns of the input table.
     */
    private final List<DataColumnSpec> m_avAggrColSpecs = new LinkedList<>();

    private final String m_key;

    private DBColumnAggregationFunctionRowTableCellEditor m_aggregationFunctionCellEditor;

    @Override
    protected void createColumnSelectionMenu(final JPopupMenu menu) {
        createSelectColumnsBasedOnType(menu);
        addSelectAllMenuItem(menu);
    }

    @Override
    protected Collection<DataType> getAllPresentTypes() {
        final List<DBColumnAggregationFunctionRow> rows = getTableModel().getRows();
        return rows.stream().map(r -> r.getColumnSpec().getType()).collect(Collectors.toSet());
    }

    @Override
    protected List<DBAggregationFunction> getAggregationFunctionsForPopUpMenu() {
        return getMethodsForSelectedItems();
    }

    /**
     * Constructor for DBColumnAggregationFunctionPanel.
     *
     * @param key the unique settings key
     *
     */
    public DBColumnAggregationFunctionPanel(final String key) {
        this(" Aggregation settings ", key);
    }

    /**
     * Constructor for DBColumnAggregationFunctionPanel.
     *
     * @param title the title of the border or <code>null</code> for no border
     * @param key the unique settings key
     */
    public DBColumnAggregationFunctionPanel(final String title, final String key) {
        super(title, " Available columns ", new DataColumnSpecListCellRenderer(),
            " To change multiple columns use right mouse click for context menu. ",
            new DBColumnAggregationFunctionTableModel());
        if (key == null) {
            throw new IllegalArgumentException("key must not be null");
        }
        m_key = key;
    }

    /**
     * Sets the aggregation function provider to the panel.
     *
     * @param provider the {@link AggregationFunctionProvider}
     */
    public void setAggregationFunctionProvider(final AggregationFunctionProvider<DBAggregationFunction> provider) {
        getTableModel().setAggregationFunctionProvider(provider);
        m_aggregationFunctionCellEditor.setAggregationFunctionProvider(provider);
    }

    @Override
    protected void adaptTableColumnModel(final TableColumnModel columnModel) {
        columnModel.getColumn(0).setCellRenderer(
            new AggregationFunctionRowTableCellRenderer<>(new ValueRenderer<DBColumnAggregationFunctionRow>() {
                @Override
                public void renderComponent(final DefaultTableCellRenderer c,
                    final DBColumnAggregationFunctionRow row) {
                    final DataColumnSpec spec = row.getColumnSpec();
                    c.setText(spec.getName());
                    c.setIcon(spec.getType().getIcon());
                }
            }, true, "Double click to remove column. Right mouse click for context menu."));
        m_aggregationFunctionCellEditor = new DBColumnAggregationFunctionRowTableCellEditor(null);
        columnModel.getColumn(1).setCellEditor(m_aggregationFunctionCellEditor);
        columnModel.getColumn(1).setCellRenderer(new AggregationFunctionAndRowTableCellRenderer());
        columnModel.getColumn(0).setPreferredWidth(170);
        columnModel.getColumn(1).setPreferredWidth(150);
    }

    /**
     * Returns the number of rows that are compatible to the given type.
     *
     * @param type the type to check for
     * @return the number of compatible rows
     */
    int noOfCompatibleRows(final DataType type) {
        return getTableModel().getCompatibleRowIndices(type).size();
    }

    /**
     * Gets the number of selected aggregation functions.
     *
     * @return the number of selected aggregation functions
     */
    public int getNumberOfRows() {
        return getTableModel().getRows().size();
    }

    /**
     * Gets the selected aggregation functions.
     *
     * @return the selected aggregation functions
     */
    public List<DBColumnAggregationFunctionRow> getSelectedFunctions() {
        return getTableModel().getRows();
    }

    /**
     * Synchronizes the available aggregation column list and the selected columns.
     *
     * @param excludeColNames the name of all columns that should be excluded from the aggregation panel
     */
    public void excludeColsChange(final Collection<String> excludeColNames) {
        final Set<String> excludeColNameSet = new HashSet<>(excludeColNames);
        final List<DataColumnSpec> newList = new LinkedList<>();
        //include all columns that are not in the exclude list
        for (final DataColumnSpec colSpec : m_avAggrColSpecs) {
            if (!excludeColNameSet.contains(colSpec.getName())) {
                newList.add(colSpec);
            }
        }
        final List<DBColumnAggregationFunctionRow> oldAggregators = getTableModel().getRows();
        final List<DBColumnAggregationFunctionRow> newAggregators = new LinkedList<>();
        for (final DBColumnAggregationFunctionRow aggregator : oldAggregators) {
            if (!excludeColNameSet.contains(aggregator.getColumnSpec().getName())) {
                newAggregators.add(aggregator);
            }
        }
        initialize(newList, newAggregators, getInputTableSpec());
    }

    /**
     * Saves the settings.
     *
     * @param settings the {@link NodeSettingsWO} object to write to
     */
    public void saveSettingsTo(final NodeSettingsWO settings) {
        DBColumnAggregationFunctionRow.saveFunctions(settings, m_key, getTableModel().getRows());
    }

    /**
     * Loads the settings.
     *
     * @param settings the {@link NodeSettingsRO} to read from
     * @param functionProvider the {@link DBAggregationFunctionProvider} to get aggregation function
     * @param spec initializes the component
     * @throws InvalidSettingsException if the settings are invalid
     */
    public void loadSettingsFrom(final NodeSettingsRO settings, final DBAggregationFunctionProvider functionProvider,
        final DataTableSpec spec) throws InvalidSettingsException {
        setAggregationFunctionProvider(functionProvider);
        initialize(spec, DBColumnAggregationFunctionRow.loadFunctions(settings, m_key, functionProvider, spec));
    }

    @Override
    public void validate() throws InvalidSettingsException {
        final List<DBColumnAggregationFunctionRow> rows = getTableModel().getRows();
        for (final DBColumnAggregationFunctionRow row : rows) {
            final DBAggregationFunction function = row.getFunction();
            try {
                function.validate();
            } catch (InvalidSettingsException e) {
                throw new InvalidSettingsException("Exception for column '" + row.getColumnSpec().getName()
                    + "' and function '" + function.getLabel() + "': " + e.getMessage());
            }
            if (!row.isValid()) {
                throw new InvalidSettingsException("Row for column '" + row.getColumnSpec().getName()
                    + "' and function '" + function.getLabel() + "' is invalid.");
            }
        }

    }

    /**
     * Initializes the panel.
     *
     * @param spec the {@link DataTableSpec} of the input table
     * @param colAggrs the {@link List} of {@link ColumnAggregator}s that are initially used
     */
    public void initialize(final DataTableSpec spec, final List<DBColumnAggregationFunctionRow> colAggrs) {
        m_avAggrColSpecs.clear();
        final List<DataColumnSpec> listElements = new LinkedList<>();
        for (final DataColumnSpec colSpec : spec) {
            m_avAggrColSpecs.add(colSpec);
            listElements.add(colSpec);
        }
        //remove all invalid column aggregator
        final List<DBColumnAggregationFunctionRow> colAggrs2Use = new ArrayList<>(colAggrs.size());
        for (final DBColumnAggregationFunctionRow colAggr : colAggrs) {
            final DataColumnSpec colSpec = spec.getColumnSpec(colAggr.getColumnSpec().getName());
            final boolean valid;
            if (colSpec != null && colSpec.getType().equals(colAggr.getColumnSpec().getType())) {
                valid = true;
            } else {
                valid = false;
            }
            colAggr.setValid(valid);
            colAggrs2Use.add(colAggr);
        }
        initialize(listElements, colAggrs2Use, spec);
    }

    /**
     * Returns the aggregation function list for pop up menu based on selected items.
     *
     * @return a label list of all supported methods for the currently selected rows
     */
    protected List<DBAggregationFunction> getMethodsForSelectedItems() {
        final int[] selectedColumns = getSelectedRows();
        final Set<DataType> types = new HashSet<>(selectedColumns.length);
        for (final int row : selectedColumns) {
            final DBColumnAggregationFunctionRow aggregator = getTableModel().getRow(row);
            types.add(aggregator.getColumnSpec().getType());
        }
        final DataType superType = CollectionCellFactory.getElementType(types.toArray(new DataType[0]));
        final List<DBAggregationFunction> list =
            getTableModel().getAggregationFunctionProvider().getCompatibleFunctions(superType, true);
        return list;
    }

    @Override
    protected DBColumnAggregationFunctionRow createRow(final DataColumnSpec colSpec) {
        final AggregationFunctionProvider<DBAggregationFunction> provider =
            getTableModel().getAggregationFunctionProvider();
        final DBAggregationFunction defaultFunction;
        if (provider != null) {
            defaultFunction = provider.getDefaultFunction(colSpec.getType());
        } else {
            defaultFunction = new CountDistinctDBAggregationFunction.Factory().createInstance();
        }
        return new DBColumnAggregationFunctionRow(colSpec, defaultFunction);
    }

}
