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
import java.util.Random;

import org.apache.commons.lang3.StringUtils;
import org.knime.database.KNIMEDBProperties;

/**
 * Contains the parameter arguments for a {@link DBDialect}.
 *
 * @author Noemi Balassa
 */
public class DBDialectParameters {
    private final ColumnNamePolicy m_columnNamePolicy;

    private final KNIMEDBProperties m_properties;

    private final String m_delimiter;

    private final Random m_random;

    /**
     * Constructs a {@link DBDialectParameters} object.
     *
     * @param properties {@linkplain KNIMEDBProperties KNIME specific DB properties} to be added to the constructed
     *            object.
     * @throws NullPointerException if {@code properties} is {@code null}.
     */
    public DBDialectParameters(final KNIMEDBProperties properties, final ColumnNamePolicy columnNamePolicy) {
        m_columnNamePolicy = Objects.requireNonNull(columnNamePolicy, "columnNamePolicy");
        m_properties = Objects.requireNonNull(properties, "properties");
        m_delimiter = StringUtils.trimToNull(properties.getIdentifierQuoteString());
        m_random = new Random();
    }

    /**
     * Gets the {@linkplain ColumnNamePolicy column name policy} to adhere to when generating statements.
     *
     * @return the {@linkplain ColumnNamePolicy column name policy} to keep.
     */
    public ColumnNamePolicy getColumnNamePolicy() {
        return m_columnNamePolicy;
    }

    /**
     * Gets the delimiter string for delimiting identifiers. Usually the delimiter is {@code "\""}, i.e. {@code '"'}.
     * {@code null} indicates that no delimiter is to be used.
     *
     * @return a non-empty string to be used for delimiting identifiers, or {@code null} not to have identifiers
     *         delimited.
     */
    public String getDelimiter() {
        return m_delimiter;
    }

    /**
     * Gets the {@linkplain KNIMEDBProperties KNIME specific DB properties}.
     *
     * @return the {@linkplain KNIMEDBProperties KNIME specific DB properties} that may be consulted for determining the
     *         required behavior.
     */
    public KNIMEDBProperties getProperties() {
        return m_properties;
    }

    /**
     * Gets the random number generator for temporary identifier generation.
     *
     * @return a generator of pseudorandom numbers.
     */
    public Random getRandom() {
        return m_random;
    }

    /**
     * Convenience method that tells whether a {@linkplain #getDelimiter() delimiter} is to be used.
     *
     * @return {@code true} iff identifiers are to be delimited with the {@linkplain #getDelimiter() delimiter string}
     *         available.
     */
    public boolean isIdentifierDelimitingEnabled() {
        return m_delimiter != null;
    }
}
