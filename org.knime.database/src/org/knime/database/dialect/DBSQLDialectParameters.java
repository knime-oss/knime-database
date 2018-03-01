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
 *   Jan 16, 2018 (Noemi_Balassa): created
 */
package org.knime.database.dialect;

import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;

/**
 * Contains the parameter arguments for a {@link DBSQLDialect}.
 *
 * @author Noemi Balassa
 */
public class DBSQLDialectParameters {
    private final AttributeValueRepository m_attributeValues;

    private final String m_closingDelimiter;

    private final boolean m_identifierDelimitingEnabled;

    private final String m_openingDelimiter;

    /**
     * Constructs a {@link DBSQLDialectParameters} object.
     *
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     * @throws NullPointerException if {@code properties} is {@code null}.
     */
    public DBSQLDialectParameters(final AttributeValueRepository attributeValues) {
        m_attributeValues = Objects.requireNonNull(attributeValues, "attributeValues");
        m_closingDelimiter = StringUtils
            .trimToNull(attributeValues.get(SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING));
        m_openingDelimiter = StringUtils
            .trimToNull(attributeValues.get(SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING));
        m_identifierDelimitingEnabled = m_closingDelimiter != null && m_openingDelimiter != null;
    }

    /**
     * Gets the settings {@linkplain Attribute attribute} {@linkplain AttributeValueRepository values}.
     *
     * @return a {@linkplain AttributeValueRepository repository} of {@linkplain Attribute attribute} values.
     */
    public AttributeValueRepository getAttributeValues() {
        return m_attributeValues;
    }

    /**
     * Gets the closing delimiter string for delimiting identifiers. Usually the delimiter is {@code "\""} i.e.
     * {@code '"'} or e.g. {@code "]"}. {@code null} indicates that neither opening nor closing delimiter is to be used.
     *
     * @return a non-empty string to be used for delimiting identifiers, or {@code null} not to have identifiers
     *         delimited.
     */
    public String getClosingDelimiter() {
        return m_closingDelimiter;
    }

    /**
     * Gets the opening delimiter string for delimiting identifiers. Usually the delimiter is {@code "\""} i.e.
     * {@code '"'} or e.g. {@code "["}. {@code null} indicates that neither opening nor closing delimiter is to be used.
     *
     * @return a non-empty string to be used for delimiting identifiers, or {@code null} not to have identifiers
     *         delimited.
     */
    public String getOpeningDelimiter() {
        return m_openingDelimiter;
    }

    /**
     * Convenience method that tells whether {@linkplain #getOpeningDelimiter() opening} and
     * {@linkplain #getClosingDelimiter() closing} delimiters are to be used.
     *
     * @return {@code true} iff identifiers are to be delimited with the {@linkplain #getOpeningDelimiter() opening} and
     *         {@linkplain #getClosingDelimiter() closing} delimiter strings.
     */
    public boolean isIdentifierDelimitingEnabled() {
        return m_identifierDelimitingEnabled;
    }
}
