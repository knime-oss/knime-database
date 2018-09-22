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
 *   Jan 25, 2018 (Noemi_Balassa): created
 */
package org.knime.database.attribute;

import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Generic attribute that contains an immutable default and a mutable actual value.
 *
 * @author Noemi Balassa
 * @param <T> the type of the attribute's immutable default and mutable value.
 */
public class EditableAttribute<T extends Serializable> implements Attribute<T> {
    private static final long serialVersionUID = -2885745103184692927L;

    private final ReadOnlyAttribute<T, ?> m_attribute;

    private boolean m_defaultValueDifferent;

    private String m_stringValue;
    private T m_value;

    /**
     * Constructs a {@link EditableAttribute} object.
     *
     * @param attribute the {@linkplain ReadOnlyAttribute read-only attribute} to create a mutable attribute for.
     * @throws NullPointerException if {@code attribute} is {@code null}.
     */
    public EditableAttribute(final ReadOnlyAttribute<T, ?> attribute) {
        m_attribute = Objects.requireNonNull(attribute, "attribute");
        m_value = attribute.getDefaultValue();
    }

    @Override
    public T convertFromString(final String value) {
        return m_attribute.convertFromString(value);
    }

    @Override
    public String convertToString(final T value) {
        return m_attribute.convertToString(value);
    }

    @Override
    public T getDefaultValue() {
        return m_attribute.getDefaultValue();
    }

    @Override
    public String getDefaultValueAsString() {
        return m_attribute.getDefaultValueAsString();
    }

    @Override
    public Optional<String> getDescription() {
        return m_attribute.getDescription();
    }

    @Override
    public AttributeGroup getGroup() {
        return m_attribute.getGroup();
    }

    @Override
    public String getId() {
        return m_attribute.getId();
    }

    @Override
    public String getLabel() {
        return m_attribute.getLabel();
    }

    @Override
    public T getNullReplacementValue() {
        return m_attribute.getNullReplacementValue();
    }

    @Override
    public Predicate<T> getValidationPredicate() {
        return m_attribute.getValidationPredicate();
    }

    @Override
    public Class<T> getValueType() {
        return m_attribute.getValueType();
    }

    @Override
    public T getValue() {
        return m_value;
    }

    @Override
    public String getValueAsString() {
        return m_stringValue;
    }

    @Override
    public boolean isDefaultValueDifferent() {
        return m_defaultValueDifferent;
    }

    @Override
    public boolean isEditable() {
        return true;
    }

    @Override
    public void setValue(final T value, final InvalidValueAction invalidValueAction) {
        Objects.requireNonNull(invalidValueAction, "invalidValueAction");
        final T validValue;
        if (m_attribute.validateValue(value)) {
            validValue = value;
        } else {
            // Invalid value.
            switch (invalidValueAction) {
                case DO_NOT_CHANGE:
                    validValue = m_value;
                    break;
                case SET_DEFAULT:
                    validValue = m_attribute.getDefaultValue();
                    break;
                case SET_NON_NULL_TYPE_DEFAULT:
                    validValue = getNullReplacementValue();
                    break;
                case THROW_EXCEPTION:
                    throw new IllegalArgumentException("value is invalid.");
                default:
                    throw new IllegalArgumentException("invalidValueAction = " + invalidValueAction);
            }
        }
        final T nonNullValue = validValue == null ? getNullReplacementValue() : validValue;
        m_value = nonNullValue;
        m_defaultValueDifferent = !Objects.equals(m_attribute.getDefaultValue(), nonNullValue);
    }

    @Override
    public void setValueFromString(final String value, final InvalidValueAction invalidValueAction) {
        Objects.requireNonNull(invalidValueAction, "invalidValueAction");
        if (!Objects.equals(m_stringValue, value)) {
            setValue(convertFromString(value), invalidValueAction);
            m_stringValue = value;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        return getId() + ":" + getValueAsString();
    }
}
