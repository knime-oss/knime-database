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

package org.knime.database.dialect;

import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;

/**
 * Contains the parameter arguments for a {@link DBSQLDialect}.
 *
 * @author Noemi Balassa
 */
public class DBSQLDialectParameters {
    private AttributeValueRepository m_attributeValues;

    private String m_closingDelimiter;

    private boolean m_identifierDelimitingEnabled;

    private volatile boolean m_initialized;

    private String m_openingDelimiter;

    private DBSessionReference m_sessionReference;

    private boolean m_delimitIdentifierWithSpacesOnly;

    /**
     * Constructs a {@link DBSQLDialectParameters} object.
     *
     * @param sessionReference the reference to the session whose dialect will contact the constructed
     *            {@link DBSQLDialectParameters} object.
     * @throws NullPointerException if {@code sessionReference} is {@code null}.
     */
    public DBSQLDialectParameters(final DBSessionReference sessionReference) {
        // Only the session reference is set not to force an order the session must create components in.
        m_sessionReference = Objects.requireNonNull(sessionReference, "sessionReference");
    }

    /**
     * Gets the settings {@linkplain Attribute attribute} {@linkplain AttributeValueRepository values}.
     *
     * @return a {@linkplain AttributeValueRepository repository} of {@linkplain Attribute attribute} values.
     */
    public AttributeValueRepository getAttributeValues() {
        initializeIfNeeded();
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
        initializeIfNeeded();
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
        initializeIfNeeded();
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
        initializeIfNeeded();
        return m_identifierDelimitingEnabled;
    }

    /**
     *  Gets the flag that indicates if only identifier with spaces should be delimited.
     *
     * @return {@code true} if only identifier with spaces should be delimited otherwise all identifier will be quoted
     */
    public boolean isDelimitIdentifierWithSpacesOnly() {
        initializeIfNeeded();
        return m_delimitIdentifierWithSpacesOnly;
    }

    /**
     * Performs post-construction initialization.
     * <p>
     * Initialization is delayed because {@link DBSQLDialectParameters} objects are created as part of session
     * construction. No method invocation must occur prior to these objects before the session is complete, otherwise
     * this method may fail. In case of failure, i.e. an exception being thrown during the process, initialization will
     * be attempted again, but this behavior must not be depended upon.
     * </p>
     *
     * @param sessionReference the {@linkplain DBSessionReference reference} to the {@linkplain DBSession session} to
     *            initialize this {@link DBSQLDialectParameters} with.
     * @throws IllegalStateException if the referent session has not been initialized.
     */
    protected void initialize(final DBSessionReference sessionReference) {
        final AttributeValueRepository attributeValues = sessionReference.get().getAttributeValues();
        m_attributeValues = Objects.requireNonNull(attributeValues, "attributeValues");
        m_closingDelimiter = StringUtils
            .trimToNull(attributeValues.get(SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING));
        m_openingDelimiter = StringUtils
            .trimToNull(attributeValues.get(SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING));
        m_identifierDelimitingEnabled = m_closingDelimiter != null && m_openingDelimiter != null;
        m_delimitIdentifierWithSpacesOnly = attributeValues.get(
            SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_DELIMITING_ONLY_SPACES);
    }

    private void initializeIfNeeded() {
        if (m_initialized) {
            return;
        }
        synchronized (this) {
            if (!m_initialized) {
                initialize(m_sessionReference);
                m_initialized = true;
                // We no longer need the reference to the session.
                m_sessionReference = null;
            }
        }
    }
}
