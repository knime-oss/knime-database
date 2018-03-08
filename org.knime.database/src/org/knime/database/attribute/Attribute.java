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
 *   Jan 23, 2018 (Noemi_Balassa): created
 */
package org.knime.database.attribute;

import java.io.Serializable;
import java.util.Optional;
import java.util.Properties;
import java.util.function.Predicate;

/**
 * Uniquely identified generic attribute that contains an optionally editable value and an immutable default value.
 * <p>
 * A set of methods is for supporting interoperability with {@link Properties}:
 * </p>
 * <ul>
 * <li>{@link #convertFromString(String)}</li>
 * <li>{@link #convertToString(Serializable)}</li>
 * <li>{@link #getDefaultValueAsString()}</li>
 * <li>{@link #getValueAsString()}</li>
 * <li>{@link #setValueFromString(String, InvalidValueAction)}</li>
 * </ul>
 *
 * @author Noemi Balassa
 * @param <T> the type of both the default and current value of the attribute.
 */
public interface Attribute<T extends Serializable> extends Serializable {
    /**
     * The possible actions to take when the value is {@linkplain Attribute#setValue(Serializable, InvalidValueAction)
     * set} or {@linkplain Attribute#setValueFromString(String, InvalidValueAction) set from string} is not valid.
     *
     * @author Noemi Balassa
     */
    enum InvalidValueAction {
            /**
             * Do not change the value, keep the previously stored.
             */
            DO_NOT_CHANGE,
            /**
             * Set the {@linkplain Attribute#getDefaultValue() default value}.
             */
            SET_DEFAULT,
            /**
             * Set the non-null default value appropriate for the {@linkplain Attribute attribute's}
             * {@linkplain Attribute#getValueType() value type}.
             */
            SET_NON_NULL_TYPE_DEFAULT,
            /**
             * Throw an {@link IllegalArgumentException}.
             */
            THROW_EXCEPTION,
    }

    /**
     * Converts a {@link String} value to the value type of this {@link Attribute}.
     * <p>
     * This method is part of the support for the interoperability with {@link Properties}.
     * </p>
     * <p>
     * The following assertion must hold true:
     * </p>
     *
     * <pre>
     * final Attribute&lt;?&gt; a = ...;
     * final String s = ...;
     * assert s.equals(a.convertToString(a.convertFromString(s)));
     * </pre>
     *
     * @param value the {@code String} value to convert.
     * @return an object of type {@code T}, this attribute's value type.
     * @throws IllegalArgumentException if the argument cannot be converted to type {@code T}.
     */
    T convertFromString(String value);

    /**
     * Converts a value of type {@code T}, the value type of this {@link Attribute}, to a {@link String}.
     * <p>
     * This method is part of the support for the interoperability with {@link Properties}.
     * </p>
     * <p>
     * The following assertion must hold true:
     * </p>
     *
     * <pre>
     * final Attribute&lt;T&gt; a = ...;
     * final T t = ...;
     * assert t.equals(a.convertFromString(a.convertToString(t)));
     * </pre>
     *
     * @param value the value of type {@code T} to convert.
     * @return a {@link String} value.
     */
    String convertToString(T value);

    /**
     * Gets the default value of this {@link Attribute}.
     *
     * @return the immutable default value of this {@link Attribute}.
     */
    T getDefaultValue();

    /**
     * Gets the default value of this {@link Attribute} converted to a {@link String}.
     * <p>
     * This method is part of the support for the interoperability with {@link Properties}.
     * </p>
     * <p>
     * The result of this method must be the same as the following expression's:
     * </p>
     *
     * <pre>
     * convertToString(getDefaultValue());
     * </pre>
     *
     * @return the immutable default value of this {@link Attribute} as a {@code String}.
     */
    String getDefaultValueAsString();

    /**
     * Gets the description of this {@link Attribute}.
     *
     * @return the immutable description of this {@link Attribute}.
     */
    Optional<String> getDescription();

    /**
     * Gets the {@link AttributeGroup} this {@link Attribute} belongs to.
     *
     * @return the {@link AttributeGroup} this {@link Attribute} belongs to one, or {@code null} if it does not belong
     *         to any group.
     */
    AttributeGroup getGroup();

    /**
     * Gets the unique ID of this {@link Attribute}.
     * <p>
     * If the IDs of multiple attributes collide, the behavior is not defined. In most cases the last one encountered
     * with the same ID will be used but that will most likely still lead to exceptions or subtle bugs.
     * </p>
     *
     * @return the unique identifier of this {@link Attribute}.
     */
    String getId();

    /**
     * Gets the label of this {@link Attribute}.
     *
     * @return the descriptive and short label of this {@link Attribute}.
     */
    String getLabel();

    /**
     * Gets the non-{@code null} replacement value to be {@linkplain #setValue(Serializable, InvalidValueAction) set}
     * instead of {@code null}.
     *
     * @return the non-{@code null} value to be set when the argument passed to
     *         {@link #setValue(Serializable, InvalidValueAction)} is {@code null}.
     */
    T getNullReplacementValue();

    /**
     * Gets the {@link Predicate} supplied for value validation.
     *
     * @return a non-{@code null} {@link Predicate}.
     */
    Predicate<T> getValidationPredicate();

    /**
     * Gets the value type of this {@link Attribute}.
     *
     * @return the {@link Class} representing the value type of this {@link Attribute}.
     */
    Class<T> getValueType();

    /**
     * Gets the possibly mutable value of this {@link Attribute}.
     *
     * @return the value of this {@link Attribute} that may be changed via
     *         {@link #setValue(Serializable, InvalidValueAction)} iff {@link #isEditable()} returns {@code true}.
     */
    T getValue();

    /**
     * Gets the possibly mutable value of this {@link Attribute} converted to a {@link String}.
     * <p>
     * This method is part of the support for the interoperability with {@link Properties}.
     * </p>
     * <p>
     * The result of this method must be the same as the following expression's:
     * </p>
     *
     * <pre>
     * convertToString(getValue());
     * </pre>
     *
     * @return the value of this {@link Attribute} that may be changed via
     *         {@link #setValue(Serializable, InvalidValueAction)} iff {@link #isEditable()} returns {@code true}, as a
     *         {@code String}.
     */
    String getValueAsString();

    /**
     * Gets whether the value of this {@link Attribute} is equal to its default value or not.
     *
     * @return {@code true} iff the {@linkplain #getValue() value} and {@linkplain #getDefaultValue() default value} of
     *         this {@link Attribute} are equal.
     */
    boolean isDefaultValueDifferent();

    /**
     * Gets whether the {@linkplain #getValue() value} of this {@link Attribute} is mutable.
     *
     * @return {@code true} iff the {@linkplain #getValue() value} of this {@link Attribute} can be changed via
     *         {@link #setValue(Serializable, InvalidValueAction)}.
     */
    boolean isEditable();

    /**
     * Sets the value of this {@link Attribute}.
     *
     * <p>
     * {@link #isEditable()} should always be called first to confirm support for this operation.
     * </p>
     *
     * @param value the new value of this {@link Attribute}.
     * @param invalidValueAction the {@linkplain InvalidValueAction action} to take when {@code value} is not valid.
     * @throws NullPointerException if {@code invalidValueAction} is {@code null}.
     * @throws UnsupportedOperationException if this {@link Attribute} is immutable.
     */
    void setValue(T value, InvalidValueAction invalidValueAction);

    /**
     * Sets the value of this {@link Attribute}, converted from a {@link String}.
     * <p>
     * This method is part of the support for the interoperability with {@link Properties}.
     * </p>
     * <p>
     * {@link #isEditable()} should always be called first to confirm support for this operation.
     * </p>
     * <p>
     * The effect of this method on this {@link Attribute} object must be the same as the following statement's:
     * </p>
     *
     * <pre>
     * setValue(convertFromString(value));
     * </pre>
     *
     * @param value the {@link String} value to be converted to the new value of this {@link Attribute}.
     * @param invalidValueAction the action to take when {@code value} is not valid.
     * @throws NullPointerException if {@code invalidValueAction} is {@code null}.
     * @throws UnsupportedOperationException if this {@link Attribute} is immutable.
     */
    void setValueFromString(String value, InvalidValueAction invalidValueAction);
}
