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
 *   Jan 26, 2018 (Noemi_Balassa): created
 */
package org.knime.database.attribute;

import java.util.function.Predicate;

/**
 * Immutable {@link Integer} attribute that contains a default value.
 *
 * @author Noemi Balassa
 */
public class ReadOnlyIntegerAttribute extends ReadOnlyAttribute<Integer, ReadOnlyIntegerAttribute> {
    private static final long serialVersionUID = 1596939126788876029L;

    /**
     * Constructs a {@link ReadOnlyIntegerAttribute} object.
     *
     * @param group the {@link AttributeGroup} to which the constructed {@link ReadOnlyIntegerAttribute} is to belong.
     *            {@code null} to make it belong to no group.
     * @param id id the unique ID of the {@link ReadOnlyIntegerAttribute}.
     * @param defaultValue the default {@link String} value of the {@link ReadOnlyIntegerAttribute}.
     * @param label the label of the {@link ReadOnlyIntegerAttribute}. If {@code null} then {@code id} will take its
     *            place.
     * @param description the description of the {@link ReadOnlyIntegerAttribute}. (Optional, may be null.)
     * @param validationPredicate the {@link Predicate} to be incorporated into value validation.
     * @throws IllegalArgumentException if
     *             <ul>
     *             <li>{@code id} does not match the {@code [a-z\._]+} regular expression pattern,</li>
     *             <li>{@code label} or {@code description} is neither {@code null} nor contains any non-whitespace
     *             character,</li>
     *             <li>or {@code defaultValue} does not fulfill the requirements of {@code validationPredicate}.</li>
     *             </ul>
     * @throws NullPointerException if {@code group}, {@code id} {@code defaultValue}, or {@code validationPredicate} is
     *             {@code null}.
     */
    public ReadOnlyIntegerAttribute(final AttributeGroup group, final String id, final Integer defaultValue,
        final String label, final String description, final Predicate<Integer> validationPredicate) {
        super(group, id, Integer.class, defaultValue, label, description, validationPredicate);
    }

    @Override
    public Integer convertFromString(final String value) {
        try {
            return value == null ? null : Integer.valueOf(value);
        } catch (final NumberFormatException exception) {
            return null;
        }
    }

    @Override
    public String convertToString(final Integer value) {
        return value == null ? null : value.toString();
    }

    @Override
    @SuppressWarnings("boxing")
    public Integer getNullReplacementValue() {
        return 0;
    }

    @Override
    protected ReadOnlyIntegerAttribute copy(final AttributeGroup group, final Integer defaultValue, final String label,
        final String description, final Predicate<Integer> validationPredicate) {
        return new ReadOnlyIntegerAttribute(group, getId(), defaultValue, label, description, validationPredicate);
    }
}
