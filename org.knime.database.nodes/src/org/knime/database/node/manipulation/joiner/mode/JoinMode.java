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
 *   Mar 28, 2018 (Mor Kalla): created
 */
package org.knime.database.node.manipulation.joiner.mode;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * This enum holds all ways of joining two tables.
 * <ul>
 * <li>{@link #INNER_JOIN}</li>
 * <li>{@link #LEFT_OUTER_JOIN}</li>
 * <li>{@link #RIGHT_OUTER_JOIN}</li>
 * <li>{@link #FULL_OUTER_JOIN}</li>
 * </ul>
 *
 * @author Mor Kalla
 */
public enum JoinMode {

        /**
         * Make an INNER JOIN.
         */
        INNER_JOIN("Inner Join", "JOIN"),

        /**
         * Make a LEFT OUTER JOIN.
         */
        LEFT_OUTER_JOIN("Left Outer Join", "LEFT JOIN"),

        /**
         * Make a RIGHT OUTER JOIN.
         */
        RIGHT_OUTER_JOIN("Right Outer Join", "RIGHT JOIN"),

        /**
         * Make a FULL OUTER JOIN.
         */
        FULL_OUTER_JOIN("Full Outer Join", "FULL OUTER JOIN");

    private final String m_text;

    private final String m_keyword;

    JoinMode(final String text, final String keyword) {
        m_text = text;
        m_keyword = keyword;
    }

    @Override
    public String toString() {
        return m_text;
    }

    /**
     * Gets the SQL Keyword for query creation.
     *
     * @return the SQL keyword for this join mode
     */
    public String getKeyword() {
        return m_keyword;
    }

    /**
     * Gets the {@code JoinMode} by the given text or throws and {@code IllegalArgumentException} if it's not available.
     *
     * @param text the text of {@link JoinMode}
     * @return the {@link JoinMode} object by text
     */
    public static JoinMode getJoinModeByText(final String text) {
        try {
            return Arrays.stream(JoinMode.values()).filter(j -> j.toString().equals(text)).findFirst().get();
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid JoinMode text (" + text + ")");
        }
    }

    /**
     * Gets the UI text values.
     *
     * @return the UI texts of {@link JoinMode} values
     */
    public static List<String> getTexts() {
        return Arrays.stream(JoinMode.values()).map(JoinMode::toString).collect(Collectors.toList());
    }
}
