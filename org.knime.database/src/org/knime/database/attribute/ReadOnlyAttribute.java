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

import org.apache.commons.lang3.StringUtils;

/**
 * Immutable generic attribute that contains a default value.
 *
 * @author Noemi Balassa
 * @param <T> the type of the attribute's (default) value.
 * @param <S> the sub-type extending {@link ReadOnlyAttribute}.
 */
public abstract class ReadOnlyAttribute<T extends Serializable, S extends ReadOnlyAttribute<T, S>>
    implements Attribute<T> {
    private static final long serialVersionUID = 8829920403330281736L;

    private static String requireNullOrNonEmpty(final String value, final String variableName) {
        if (value != null && value.trim().isEmpty()) {
            throw new IllegalArgumentException(variableName + " must be null or non-empty.");
        }
        return value;
    }

    private final T m_defaultValue;

    private final String m_defaultStringValue;

    private final Optional<String> m_description;

    private final AttributeGroup m_group;

    private final String m_id;

    private final String m_label;

    private final Class<T> m_valueType;

    /**
     * Constructs a {@link ReadOnlyAttribute} object.
     *
     * @param group the {@link AttributeGroup} to which the constructed {@link ReadOnlyAttribute} is to belong.
     * @param id the unique ID of the {@link ReadOnlyAttribute}.
     * @param valueType the type of the {@link ReadOnlyAttribute}'s value.
     * @param defaultValue the default value of the {@link ReadOnlyAttribute}.
     * @param label the label of the {@link ReadOnlyAttribute}. If {@code null} then {@code id} will take its place.
     * @param description the description of the {@link ReadOnlyAttribute}. (Optional, may be null.)
     * @throws IllegalArgumentException if {@code label} or {@code description} neither is {@code null} nor contains any
     *             non-whitespace character.
     * @throws NullPointerException if {@code group}, {@code id}, {@code valueType}, or {@code defaultValue} is
     *             {@code null}.
     */
    ReadOnlyAttribute(final AttributeGroup group, final String id, final Class<T> valueType,
        final T defaultValue, final String label, final String description) {
        Objects.requireNonNull(group, "group");
        if (StringUtils.isBlank(Objects.requireNonNull(id, "id"))) {
            throw new IllegalArgumentException("id must not be " + (id.isEmpty() ? "empty." : "whitespace only."));
        }
        m_valueType = Objects.requireNonNull(valueType, "valueType");
        m_label = requireNullOrNonEmpty(label, "label") == null ? id : label;
        m_description = Optional.ofNullable(requireNullOrNonEmpty(description, "description"));
        m_defaultValue = Objects.requireNonNull(defaultValue, "defaultValue");
        m_defaultStringValue = convertToString(defaultValue);
        m_group = group;
        m_id = id;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean equals(final Object obj) {
        return obj instanceof ReadOnlyAttribute && m_id.equals(((ReadOnlyAttribute<?, ?>)obj).m_id);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public T getDefaultValue() {
        return m_defaultValue;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDefaultValueAsString() {
        return m_defaultStringValue;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<String> getDescription() {
        return m_description;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public AttributeGroup getGroup() {
        return m_group;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getId() {
        return m_id;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getLabel() {
        return m_label;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<T> getValueType() {
        return m_valueType;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public T getValue() {
        return m_defaultValue;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getValueAsString() {
        return m_defaultStringValue;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int hashCode() {
        return m_id.hashCode();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isDefaultValueDifferent() {
        return false;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isEditable() {
        return false;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setValue(final T value, final InvalidValueAction invalidValueAction) {
        Objects.requireNonNull(invalidValueAction, "invalidValueAction");
        throw new UnsupportedOperationException("This attribute is immutable.");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setValueFromString(final String value, final InvalidValueAction invalidValueAction) {
        Objects.requireNonNull(invalidValueAction, "invalidValueAction");
        throw new UnsupportedOperationException("This attribute is immutable.");
    }

    /**
     * Creates a copy of this {@link ReadOnlyAttribute}.
     *
     * @param group the {@link AttributeGroup} to which the constructed {@link ReadOnlyAttribute} is to belong.
     *            {@code null} to make it belong to no group.
     * @param defaultValue the default value of the {@link ReadOnlyAttribute}.
     * @param label the label of the {@link ReadOnlyAttribute}. If {@code null} then {@code id} will take its place.
     * @param description the description of the {@link ReadOnlyAttribute}. (Optional, may be null.)
     * @throws IllegalArgumentException if {@code label} or {@code description} neither is {@code null} nor contains any
     *             non-whitespace character.
     * @throws NullPointerException if {@code defaultValue} is {@code null}.
     * @return a copy of this {@link ReadOnlyAttribute} with its properties changed to the arguments.
     */
    protected abstract S copy(AttributeGroup group, T defaultValue, String label, String description);

    /**
     * Validates the argument value.
     *
     * @param value the value to validate.
     * @return {@code true} iff {@code value} is valid for this {@link ReadOnlyAttribute}.
     */
    protected boolean validate(final T value) {
        return value != null;
    }
}
