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
 *   Jul 12, 2018 (Noemi_Balassa): created
 */
package org.knime.node.datatype.mapping;

import java.io.Serializable;
import java.util.Objects;

import org.knime.core.data.DataType;
import org.knime.core.data.convert.ConverterFactory;

/**
 * A cell value that represents a valid value only if it contains a converter factory.
 * <p>
 * Invalid cell values represent either that nothing is chosen or values that are no longer valid.
 * </p>
 *
 * @author Noemi_Balassa
 */
public class ConverterFactoryCellValue implements Serializable {

    /**
     * The only empty {@link ConverterFactoryCellValue} instance.
     */
    public static final ConverterFactoryCellValue EMPTY = new ConverterFactoryCellValue();

    private static final long serialVersionUID = 585821903621498316L;

    private final transient ConverterFactory<Class<?>, ?> m_factory;

    private final String m_text;

    /**
     * Constructs a {@link ConverterFactoryCellValue}.
     *
     * @param factory the converter factory the cell value is constructed for.
     */
    public ConverterFactoryCellValue(final ConverterFactory<Class<?>, ?> factory) {
        m_factory = Objects.requireNonNull(factory, "factory");
        final Object destinationType = factory.getDestinationType();
        final String destinationTypeName =
            destinationType instanceof DataType ? ((DataType)destinationType).getName() : destinationType.toString();
        m_text = "\u2192 " + factory.getSourceType().getSimpleName() + " \u2192 " + destinationTypeName;
    }

    /**
     * Constructs an invalid {@link ConverterFactoryCellValue}.
     *
     * @param text the text of the cell value.
     */
    public ConverterFactoryCellValue(final String text) {
        m_factory = null;
        m_text = DataTypeMappingTableModel.requireNonBlank(text, "text");
    }

    private ConverterFactoryCellValue() {
        m_factory = null;
        m_text = "";
    }

    /**
     * Gets the converter factory of this cell value.
     *
     * @return the converter factory of this cell value, or {@code null} if this value is not valid.
     */
    ConverterFactory<Class<?>, ?> getFactory() {
        return m_factory;
    }

    @Override
    public boolean equals(final Object object) {
        if (object == null || object.getClass() != getClass()) {
            return false;
        }
        final ConverterFactoryCellValue other = (ConverterFactoryCellValue)object;
        return m_factory == null ? other.m_factory == null && m_text.equals(other.m_text)
            : m_factory.equals(other.m_factory);
    }

    @Override
    public int hashCode() {
        return (m_factory == null ? m_text : m_factory).hashCode();
    }

    @Override
    public String toString() {
        return m_text;
    }

}
