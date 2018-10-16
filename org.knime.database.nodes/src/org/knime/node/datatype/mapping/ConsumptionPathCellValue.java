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
 *   Jun 25, 2018 (Noemi_Balassa): created
 */
package org.knime.node.datatype.mapping;

import java.io.Serializable;
import java.util.Objects;

import org.knime.core.data.convert.map.CellValueConsumerFactory;
import org.knime.core.data.convert.map.ConsumptionPath;

/**
 * A cell value that represents a valid value only if it contains a consumption path.
 * <p>
 * Invalid cell values represent either that nothing is chosen or values that are no longer valid.
 * </p>
 *
 * @author Noemi Balassa
 */
public class ConsumptionPathCellValue implements Serializable {
    /**
     * The only empty {@link ConsumptionPathCellValue} instance.
     */
    public static final ConsumptionPathCellValue EMPTY = new ConsumptionPathCellValue();

    private static final long serialVersionUID = -7439411178306419964L;

    private final transient ConsumptionPath m_consumptionPath;

    private final String m_text;

    /**
     * Constructs a {@link ConsumptionPathCellValue}.
     *
     * @param consumptionPath the consumption path the cell value is constructed for.
     */
    public ConsumptionPathCellValue(final ConsumptionPath consumptionPath) {
        m_consumptionPath = Objects.requireNonNull(consumptionPath, "consumptionPath");
        final CellValueConsumerFactory<?, ?, ?, ?> consumerFactory = consumptionPath.m_consumerFactory;
        m_text = "\u2192 " + consumerFactory.getSourceType().getSimpleName() + " \u2192 "
            + consumerFactory.getDestinationType().toString();
//        m_text = consumerFactory.getDestinationType().toString();
    }

    /**
     * Constructs an invalid {@link ConsumptionPathCellValue}.
     *
     * @param text the text of the cell value.
     */
    public ConsumptionPathCellValue(final String text) {
        m_consumptionPath = null;
        m_text = DataTypeMappingTableModel.requireNonBlank(text, "text");
    }

    private ConsumptionPathCellValue() {
        m_consumptionPath = null;
        m_text = "";
    }

    /**
     * Gets the consumption path of this cell value.
     *
     * @return the consumption path of this cell value, or {@code null} if this value is not valid.
     */
    ConsumptionPath getConsumptionPath() {
        return m_consumptionPath;
    }

    @Override
    public boolean equals(final Object object) {
        if (object == null || object.getClass() != getClass()) {
            return false;
        }
        final ConsumptionPathCellValue other = (ConsumptionPathCellValue)object;
        return m_consumptionPath == null ? other.m_consumptionPath == null && m_text.equals(other.m_text)
            : m_consumptionPath.equals(other.m_consumptionPath);
    }

    @Override
    public int hashCode() {
        return (m_consumptionPath == null ? m_text : m_consumptionPath).hashCode();
    }

    @Override
    public String toString() {
        return m_text;
    }
}
