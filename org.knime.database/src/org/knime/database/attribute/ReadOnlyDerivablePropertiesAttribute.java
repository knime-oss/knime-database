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
 *   Jan 29, 2018 (Noemi_Balassa): created
 */
package org.knime.database.attribute;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.Writer;
import java.util.function.Predicate;

import org.knime.database.util.DerivableProperties;

/**
 * Immutable {@link DerivableProperties} attribute that contains a default value.
 *
 * @author Noemi Balassa
 */
public class ReadOnlyDerivablePropertiesAttribute
    extends ReadOnlyAttribute<DerivableProperties, ReadOnlyDerivablePropertiesAttribute> {
    private static final long serialVersionUID = -4391444226544540698L;

    private static final int EXPECTED_AVERAGE_PROPERTY_LINE_LENGTH = 32;

    /**
     * Constructs a {@link ReadOnlyDerivablePropertiesAttribute} object.
     *
     * @param group the {@link AttributeGroup} to which the constructed {@link ReadOnlyDerivablePropertiesAttribute} is
     *            to belong. {@code null} to make it belong to no group.
     * @param id id the unique ID of the {@link ReadOnlyDerivablePropertiesAttribute}.
     * @param defaultValue the default {@link String} value of the {@link ReadOnlyDerivablePropertiesAttribute}.
     * @param label the label of the {@link ReadOnlyDerivablePropertiesAttribute}. If {@code null} then {@code id} will
     *            take its place.
     * @param description the description of the {@link ReadOnlyDerivablePropertiesAttribute}. It must be valid HTML
     *            syntax that can be inserted into {@code <body>} elements. Optional, may be {@code null}.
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
    public ReadOnlyDerivablePropertiesAttribute(final AttributeGroup group, final String id,
        final DerivableProperties defaultValue, final String label, final String description,
        final Predicate<DerivableProperties> validationPredicate) {
        super(group, id, DerivableProperties.class, defaultValue, label, description, validationPredicate);
    }

    @Override
    public DerivableProperties convertFromString(final String value) {
        if (value == null) {
            return null;
        }
        final DerivableProperties properties = new DerivableProperties();
        try (Reader reader = new StringReader(value)) {
            properties.load(reader);
        } catch (final IOException exception) {
            throw new IllegalArgumentException(exception);
        }
        return properties;
    }

    @Override
    public String convertToString(final DerivableProperties value) {
        if (value == null) {
            return null;
        }
        String result = null;
        try (Writer writer = new StringWriter(value.size() * EXPECTED_AVERAGE_PROPERTY_LINE_LENGTH)) {
            value.store(writer);
            result = writer.toString();
        } catch (final IOException ignored) {
        }
        return result;
    }

    @Override
    public DerivableProperties getNullReplacementValue() {
        return new DerivableProperties();
    }

    @Override
    protected ReadOnlyDerivablePropertiesAttribute copy(final AttributeGroup group,
        final DerivableProperties defaultValue, final String label, final String description,
        final Predicate<DerivableProperties> validationPredicate) {
        return new ReadOnlyDerivablePropertiesAttribute(group, getId(), defaultValue, label, description,
            validationPredicate);
    }
}
