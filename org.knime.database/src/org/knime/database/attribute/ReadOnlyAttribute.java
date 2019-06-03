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

package org.knime.database.attribute;

import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Immutable generic attribute that contains a default value.
 * <p>
 * Concrete sub-classes are required to have a constructor declared by {@link SubClassConstructor}.
 * </p>
 *
 * @author Noemi Balassa
 * @param <T> the type of the attribute's (default) value.
 * @param <S> the sub-type extending {@link ReadOnlyAttribute}.
 */
public abstract class ReadOnlyAttribute<T extends Serializable, S extends ReadOnlyAttribute<T, S>>
    implements Attribute<T> {
    /**
     * Represents a concrete {@link ReadOnlyAttribute} constructor function.
     *
     * @param <T> the type of the to-be-constructed attribute's (default) value.
     * @author Noemi Balassa
     */
    @FunctionalInterface
    public interface SubClassConstructor<T extends Serializable> {
        /**
         * Constructs a {@link ReadOnlyAttribute} object.
         *
         * @param group the {@link AttributeGroup} to which the constructed {@link ReadOnlyAttribute} is to belong.
         * @param id the unique ID of the {@link ReadOnlyAttribute}.
         * @param defaultValue the default value of the {@link ReadOnlyAttribute}.
         * @param label the label of the {@link ReadOnlyAttribute}. If {@code null} then {@code id} will take its place.
         * @param description the description of the {@link ReadOnlyAttribute}. (Optional, may be null.)
         * @param validationPredicate the {@link Predicate} to be incorporated into value validation.
         * @return a {@link ReadOnlyAttribute} object.
         * @throws IllegalArgumentException if
         *             <ul>
         *             <li>{@code id} does not match the {@code [a-z\._]+} regular expression pattern,</li>
         *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
         *             character, or</li>
         *             <li>{@code defaultValue} does not fulfill the requirements of {@code validationPredicate}.</li>
         *             </ul>
         * @throws NullPointerException if {@code group}, {@code id}, {@code defaultValue}, or
         *             {@code validationPredicate} is {@code null}.
         */
        ReadOnlyAttribute<T, ?> construct(AttributeGroup group, String id, T defaultValue, String label,
            String description, Predicate<T> validationPredicate);
    }

    private static final long serialVersionUID = 8829920403330281736L;

    private static final Pattern PATTERN_ID = Pattern.compile("[a-z\\._]+");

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

    private final Predicate<T> m_validationPredicate;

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
     * @param validationPredicate the {@link Predicate} to be incorporated into value validation.
     * @throws IllegalArgumentException if
     *             <ul>
     *             <li>{@code id} does not match the {@code [a-z\._]+} regular expression pattern,</li>
     *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
     *             character, or</li>
     *             <li>{@code defaultValue} does not fulfill the requirements of {@code validationPredicate}.</li>
     *             </ul>
     * @throws NullPointerException if {@code group}, {@code id}, {@code valueType}, {@code defaultValue}, or
     *             {@code validationPredicate} is {@code null}.
     */
    ReadOnlyAttribute(final AttributeGroup group, final String id, final Class<T> valueType, final T defaultValue,
        final String label, final String description, final Predicate<T> validationPredicate) {
        Objects.requireNonNull(group, "group");
        if (!PATTERN_ID.matcher(Objects.requireNonNull(id, "id")).matches()) {
            throw new IllegalArgumentException("id must match the \"" + PATTERN_ID.pattern() + "\" pattern.");
        }
        m_group = group;
        m_id = id;
        m_valueType = Objects.requireNonNull(valueType, "valueType");
        m_defaultValue = Objects.requireNonNull(defaultValue, "defaultValue");
        m_label = requireNullOrNonEmpty(label, "label") == null ? id : label;
        m_description = Optional.ofNullable(requireNullOrNonEmpty(description, "description"));
        m_validationPredicate = Objects.requireNonNull(validationPredicate, "validationPredicate");
        if (!validationPredicate.test(defaultValue)) {
            throw new IllegalArgumentException("Invalid default value according to the validation predicate argument.");
        }
        m_defaultStringValue = convertToString(defaultValue);
    }

    @Override
    public boolean equals(final Object obj) {
        return obj instanceof ReadOnlyAttribute && m_id.equals(((ReadOnlyAttribute<?, ?>)obj).m_id);
    }

    @Override
    public T getDefaultValue() {
        return m_defaultValue;
    }

    @Override
    public String getDefaultValueAsString() {
        return m_defaultStringValue;
    }

    @Override
    public Optional<String> getDescription() {
        return m_description;
    }

    @Override
    public AttributeGroup getGroup() {
        return m_group;
    }

    @Override
    public String getId() {
        return m_id;
    }

    @Override
    public String getLabel() {
        return m_label;
    }

    @Override
    public Predicate<T> getValidationPredicate() {
        return m_validationPredicate;
    }

    @Override
    public Class<T> getValueType() {
        return m_valueType;
    }

    @Override
    public T getValue() {
        return m_defaultValue;
    }

    @Override
    public String getValueAsString() {
        return m_defaultStringValue;
    }

    @Override
    public int hashCode() {
        return m_id.hashCode();
    }

    @Override
    public boolean isDefaultValueDifferent() {
        return false;
    }

    @Override
    public boolean isEditable() {
        return false;
    }

    @Override
    public void setValue(final T value, final InvalidValueAction invalidValueAction) {
        Objects.requireNonNull(invalidValueAction, "invalidValueAction");
        throw new UnsupportedOperationException("This attribute is immutable.");
    }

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
     * @param validationPredicate the {@link Predicate} to be incorporated into value validation.
     * @return a copy of this {@link ReadOnlyAttribute} with its properties changed to the arguments.
     * @throws IllegalArgumentException if
     *             <ul>
     *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
     *             character,</li>
     *             <li>or {@code defaultValue} does not fulfill the requirements of {@code validationPredicate}.</li>
     *             </ul>
     * @throws NullPointerException if {@code group}, {@code defaultValue}, or {@code validationPredicate} is
     *             {@code null}.
     */
    protected abstract S copy(AttributeGroup group, T defaultValue, String label, String description,
        Predicate<T> validationPredicate);

    /**
     * Validates the argument value before it is tested with the supplied validation predicate.
     *
     * @param value the value to validate.
     * @return {@code true} iff {@code value} is valid for this {@link ReadOnlyAttribute}.
     */
    protected boolean validate(final T value) {
        return value != null;
    }

    /**
     * Validates the argument value.
     *
     * @param value the value to validate.
     * @return {@code true} iff {@code value} is valid for this {@link ReadOnlyAttribute} according to both the
     *         inheritable and supplied predicates.
     */
    final boolean validateValue(final T value) {
        return validate(value) && m_validationPredicate.test(value);
    }

    @Override
    public String toString() {
        return getId() + ":" + getValueAsString();
    }
}
