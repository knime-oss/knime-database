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

package org.knime.database.node.component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import javax.swing.Icon;
import javax.swing.table.TableModel;

import org.knime.core.node.util.SharedIcons;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.VariableType;
import org.knime.core.util.ContextProperties;
import org.knime.database.VariableContext;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.Value;
import org.knime.database.util.DerivableProperties.ValueType;
import org.knime.filehandling.core.data.location.variable.FSLocationVariableType;

/**
 * {@link TableModel} implementation for tables that contain a dynamic amount of rows with editable property keys,
 * values, and value types.
 *
 * @author Noemi Balassa
 */
public class DerivablePropertiesTableModel
    extends AbstractPropertiesTableModel<DerivablePropertiesTableModel.TableRowData> {

    /**
     * Row data with an editable property key and derivable value.
     *
     * @author Noemi Balassa
     */
    class TableRowData extends AbstractPropertiesTableModel<TableRowData>.TableRowData<TableRowData> {

        private String m_key;

        private String m_value;

        private ValueType m_valueType;

        /**
         * Constructs a {@link TableRowData} object with an {@linkplain String#isEmpty() empty} {@linkplain #getKey()
         * key} and {@linkplain PropertyValueType#LITERAL literal} {@linkplain #getValue() value}.
         */
        TableRowData() {
            this("", ValueType.LITERAL, "");
        }

        /**
         * Constructs a {@link TableRowData} object with the specified name and value.
         *
         * @param key the key value of the row.
         * @param valueType the type of the value.
         * @param value the value of the row.
         */
        TableRowData(final String key, final ValueType valueType, final String value) {
            this.m_key = Objects.requireNonNull(key, "key");
            this.m_valueType = Objects.requireNonNull(valueType, "valueType");
            this.m_value = Objects.requireNonNull(value, "value");
        }

        @Override
        public String getStringKey() {
            return m_key;
        }

        @Override
        public String getStringValue() {
            return m_value;
        }

        @Override
        public Object getValue() {
            final String value = m_value;
            final ValueType valueType = m_valueType;
            if (valueType != null && valueType.isRestricted()) {
                final Collection<String> values;
                switch (valueType) {
                    case CONTEXT_PROPERTY:
                        values = ContextProperties.getContextProperties();
                        break;
                    case CREDENTIALS_LOGIN:
                    case CREDENTIALS_PASSWORD:
                        values = m_variableContext.getCredentialsIds();
                        break;
                    case FLOW_VARIABLE:
                    case FSPATH:
                    case FSPATH_AS_URL:
                        final Map<String, FlowVariable> flowVariables = getFlowVariables(valueType, m_variableContext);
                        final FlowVariable flowVariable = flowVariables.get(value);
                        if (flowVariable == null) {
                            return new CellData(value, SharedIcons.TYPE_DEFAULT.get(), true);
                        }
                        return new CellData(value, getIconFor(flowVariable), false);
                    default:
                        values = null;
                        break;
                }
                if (values != null && !values.contains(value)) {
                    return new CellData(value, true);
                }
            }
            return value.isEmpty() ? EMPTY_CELL_DATA : value;
        }

        @Override
        public ValueType getValueType() {
            return m_valueType;
        }

        @Override
        public void setKey(final String key) {
            m_key = key;
        }

        @Override
        public void setValue(final String value) {
            m_value = value;
        }

        @Override
        @SuppressWarnings("null")
        public Optional<List<Object>> getValues() {
            final ValueType valueType = m_valueType;
            if (valueType != null) {
                final Collection<String> availableValues;
                final List<Object> values;
                Icon icon = null;
                switch (valueType) {
                    case CONTEXT_PROPERTY:
                        availableValues = ContextProperties.getContextProperties();
                        values = new ArrayList<>(availableValues);
                        break;
                    case CREDENTIALS_LOGIN:
                    case CREDENTIALS_PASSWORD:
                        availableValues = m_variableContext.getCredentialsIds();
                        values = new ArrayList<>(availableValues);
                        break;
                    case FLOW_VARIABLE:
                    case FSPATH:
                    case FSPATH_AS_URL:
                        final Map<String, FlowVariable> flowVariableMap =
                            getFlowVariables(valueType, m_variableContext);
                        availableValues = flowVariableMap.keySet();
                        final Collection<FlowVariable> flowVariables = flowVariableMap.values();
                        values = new ArrayList<>(flowVariables.size() + 1);
                        for (final FlowVariable flowVariable : flowVariables) {
                            values.add(new CellData(flowVariable.getName(), getIconFor(flowVariable), false));
                        }
                        icon = SharedIcons.TYPE_DEFAULT.get();
                        break;
                    default:
                        availableValues = null;
                        values = null;
                        break;
                }
                if (availableValues != null) {
                    assert values != null;
                    final String value = m_value;
                    if (!availableValues.contains(value)) {
                        if (value.isEmpty()) {
                            values.add(0, icon == null ? EMPTY_CELL_DATA : new CellData(null, icon, true));
                        } else {
                            values.add(new CellData(value, icon, true));
                        }
                    }
                    return Optional.of(values);
                }
            }
            return Optional.empty();
        }

        @Override
        public void setValueType(final ValueType valueType) {
            final ValueType oldValueType = m_valueType;
            m_valueType = valueType;
            if (oldValueType != valueType && valueType.isRestricted()) {
                final String value = m_value;
                final boolean valueInvalid;
                switch (valueType) {
                    case CONTEXT_PROPERTY:
                        valueInvalid = !ContextProperties.getContextProperties().contains(value);
                        break;
                    case CREDENTIALS_LOGIN:
                    case CREDENTIALS_PASSWORD:
                        valueInvalid = !m_variableContext.getCredentialsIds().contains(value);
                        break;
                    case FLOW_VARIABLE:
                    case FSPATH:
                    case FSPATH_AS_URL:
                        valueInvalid = !getFlowVariables(valueType, m_variableContext).containsKey(value);
                        break;
                    default:
                        valueInvalid = false;
                }
                if (valueInvalid) {
                    m_value = "";
                }
            }
        }

        @Override
        public int hashCode() {
            return Objects.hash(m_key, m_value);
        }

        @Override
        public boolean equals(final Object obj) {
            if (this == obj) {
                return true;
            }
            if (obj == null || getClass() != obj.getClass()) {
                return false;
            }
            final TableRowData other = (TableRowData)obj;
            return Objects.equals(m_key, other.m_key) && Objects.equals(m_value, other.m_value);
        }

        @Override
        public String toString() {
            return "TableRowData [m_key=" + m_key + ", m_value=" + m_value + "]";
        }

        @SuppressWarnings("deprecation")
        private static Map<String, FlowVariable> getFlowVariables(final ValueType valueType,
            final VariableContext variableContext) {
            switch (valueType) {
                case FLOW_VARIABLE:
                    return variableContext.getInputFlowVariables();
                case FSPATH:
                case FSPATH_AS_URL:
                    return variableContext.getInputFlowVariables(new VariableType[]{FSLocationVariableType.INSTANCE});
                default:
                    throw new IllegalStateException("Invalid flow variable type: " + valueType);
            }
        }

    }

    private static final long serialVersionUID = 6019067428030828364L;

    private static final String[] COLUMN_NAMES = {"Name", "Type", "Value"};

    private static final int INDEX_COLUMN_TYPE = 1;

    private static final int INDEX_COLUMN_VALUE = 2;

    /**
     * Gets the icon that represents a flow variable's type.
     *
     * @param flowVariable the flow variable to get the icon for.
     * @return an {@link Icon} object.
     */
    static Icon getIconFor(final FlowVariable flowVariable) {
        final VariableType<?> variableType = flowVariable.getVariableType();
        return variableType.getIcon();
    }

    private final VariableContext m_variableContext;

    /**
     * Constructs a {@link DerivablePropertiesTableModel}.
     *
     * @param keyErrorMessageFunction the function that results in an error message iff the key value argument is
     *            erroneous.
     * @param variableContext the provider of the currently available variables.
     */
    public DerivablePropertiesTableModel(final Function<String, String> keyErrorMessageFunction,
        final VariableContext variableContext) {
        super(COLUMN_NAMES, INDEX_COLUMN_TYPE, INDEX_COLUMN_VALUE, keyErrorMessageFunction);
        m_variableContext = Objects.requireNonNull(variableContext, "variableContext");
    }

    @Override
    public Class<?> getColumnClass(final int column) {
        if (column == INDEX_COLUMN_TYPE) {
            return ValueType.class;
        }
        return super.getColumnClass(column);
    }

    @Override
    TableRowData createEmptyRow() {
        return new TableRowData();
    }

    @Override
    TableRowData createDerivableRow(final Entry<String, Value> entry) {
        final DerivableProperties.Value value = entry.getValue();
        return new TableRowData(entry.getKey(), value.getType(), value.getValue());
    }

    @Override
    TableRowData createRow(final Entry<String, String> entry) {
        throw new UnsupportedOperationException("This table model supports only derivable properties.");
    }

    @Override
    TableRowData createRow(final String key, final String value) {
        throw new UnsupportedOperationException("This table model supports only derivable properties.");
    }

}
