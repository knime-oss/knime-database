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
package org.knime.database.agent.joiner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
public enum JoinType {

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

    private static final List<String> LABELS;

    private static final Map<String, JoinType> LABEL_TO_INSTANCE_MAPPING;

    static {
        final JoinType[] values = JoinType.values();
        final List<String> labels = new ArrayList<>(values.length);
        final Map<String, JoinType> labelToInstanceMapping = new HashMap<>(values.length);
        for (final JoinType type : values) {
            final String label = type.m_label;
            labels.add(label);
            labelToInstanceMapping.put(label, type);
        }
        LABELS = Collections.unmodifiableList(labels);
        LABEL_TO_INSTANCE_MAPPING = Collections.unmodifiableMap(labelToInstanceMapping);
    }

    /**
     * Gets the {@link JoinType} by the given label or throws an {@link IllegalArgumentException} if it's not available.
     *
     * @param label the label of {@link JoinType}.
     * @return a {@link JoinType} object.
     * @throws IllegalArgumentException if the given label does not exist
     */
    public static JoinType forLabel(final String label) throws IllegalArgumentException {
        final JoinType result = LABEL_TO_INSTANCE_MAPPING.get(label);
        if (result == null) {
            throw new IllegalArgumentException("Invalid JoinType label: " + label);
        }
        return result;
    }

    /**
     * Gets the UI labels.
     *
     * @return the UI labels of the {@link JoinType} values.
     */
    public static List<String> getLabels() {
        return LABELS;
    }

    private final String m_label;

    private final String m_sql;

    /**
     * Constructs a {@link JoinType}.
     *
     * @param label the label of the join type.
     * @param sql the SQL syntax of the join type.
     */
    JoinType(final String label, final String sql) {
        m_label = label;
        m_sql = sql;
    }

    @Override
    public String toString() {
        return m_label;
    }

    /**
     * Gets the SQL syntax for query creation.
     *
     * @return the SQL syntax for this join type.
     */
    public String getSql() {
        return m_sql;
    }
}
