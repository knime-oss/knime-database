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

import org.knime.core.data.convert.datacell.JavaToDataCellConverterFactory;
import org.knime.core.data.convert.map.ProductionPath;

/**
 * A cell value that represents a valid value only if it contains a production path.
 * <p>
 * Invalid cell values represent either that nothing is chosen or values that are no longer valid.
 * </p>
 *
 * @author Noemi Balassa
 */
public class ProductionPathCellValue implements Serializable {
    /**
     * The only empty {@link ProductionPathCellValue} instance.
     */
    public static final ProductionPathCellValue EMPTY = new ProductionPathCellValue();

    private static final long serialVersionUID = 3604557606649564065L;

    private final transient ProductionPath m_productionPath;

    private final String m_text;

    /**
     * Constructs a {@link ProductionPathCellValue}.
     *
     * @param productionPath the production path the cell value is constructed for.
     */
    public ProductionPathCellValue(final ProductionPath productionPath) {
        m_productionPath = Objects.requireNonNull(productionPath, "productionPath");
        final JavaToDataCellConverterFactory<?> converterFactory = productionPath.m_converterFactory;
        m_text = "\u2192 " + converterFactory.getSourceType().getSimpleName() + " \u2192 "
            + converterFactory.getDestinationType().toString();
//        m_text = converterFactory.getDestinationType().toString();
    }

    /**
     * Constructs an invalid {@link ProductionPathCellValue}.
     *
     * @param text the text of the cell value.
     */
    public ProductionPathCellValue(final String text) {
        m_productionPath = null;
        m_text = DataTypeMappingTableModel.requireNonBlank(text, "text");
    }

    private ProductionPathCellValue() {
        m_productionPath = null;
        m_text = "";
    }

    /**
     * Gets the production path of this cell value.
     *
     * @return the production path of this cell value, or {@code null} if this value is not valid.
     */
    ProductionPath getProductionPath() {
        return m_productionPath;
    }

    @Override
    public boolean equals(final Object object) {
        if (object == null || object.getClass() != getClass()) {
            return false;
        }
        final ProductionPathCellValue other = (ProductionPathCellValue)object;
        return m_productionPath == null ? other.m_productionPath == null && m_text.equals(other.m_text)
            : m_productionPath.equals(other.m_productionPath);
    }

    @Override
    public int hashCode() {
        return (m_productionPath == null ? m_text : m_productionPath).hashCode();
    }

    @Override
    public String toString() {
        return m_text;
    }
}
