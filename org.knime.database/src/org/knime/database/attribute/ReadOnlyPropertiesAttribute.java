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
import java.util.Properties;

/**
 *
 * @author Noemi_Balassa
 */
public class ReadOnlyPropertiesAttribute extends ReadOnlyAttribute<Properties, ReadOnlyPropertiesAttribute> {
    private static final long serialVersionUID = -5856941340386134621L;

    private static final int EXPECTED_AVERAGE_PROPERTY_LINE_LENGTH = 32;

    /**
     * Constructs a {@link ReadOnlyPropertiesAttribute} object.
     *
     * @param group the {@link AttributeGroup} to which the constructed {@link ReadOnlyPropertiesAttribute} is to
     *            belong. {@code null} to make it belong to no group.
     * @param id id the unique ID of the {@link ReadOnlyPropertiesAttribute}.
     * @param defaultValue the default {@link String} value of the {@link ReadOnlyPropertiesAttribute}.
     * @param label the label of the {@link ReadOnlyPropertiesAttribute}. If {@code null} then {@code id} will take its
     *            place.
     * @param description the description of the {@link ReadOnlyPropertiesAttribute}. (Optional, may be null.)
     * @throws IllegalArgumentException if {@code label} or {@code description} neither is {@code null} nor contains any
     *             non-whitespace character.
     * @throws NullPointerException if {@code id} or {@code defaultValue} is {@code null}.
     */
    public ReadOnlyPropertiesAttribute(final AttributeGroup group, final String id, final Properties defaultValue,
        final String label, final String description) {
        super(group, id, Properties.class, defaultValue, label, description);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Properties convertFromString(final String value) {
        if (value == null) {
            return null;
        }
        final Properties properties = new Properties();
        try (Reader reader = new StringReader(value)) {
            properties.load(reader);
        } catch (final IOException exception) {
            throw new IllegalArgumentException(exception);
        }
        return properties;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String convertToString(final Properties value) {
        if (value == null) {
            return null;
        }
        String result = null;
        try (Writer writer = new StringWriter(value.size() * EXPECTED_AVERAGE_PROPERTY_LINE_LENGTH)) {
            value.store(writer, null);
            result = writer.toString();
        } catch (final IOException ignored) {
        }
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Properties getNullReplacementValue() {
        return new Properties();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected ReadOnlyPropertiesAttribute copy(final AttributeGroup group, final Properties defaultValue,
        final String label, final String description) {
        return new ReadOnlyPropertiesAttribute(group, getId(), defaultValue, label, description);
    }
}
