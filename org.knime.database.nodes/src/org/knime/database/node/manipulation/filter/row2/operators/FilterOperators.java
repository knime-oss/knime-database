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
 *   31 Mar 2026 (Codex): created
 */
package org.knime.database.node.manipulation.filter.row2.operators;

import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.extensions.filtervalue.builtin.EqualsOperator;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.extensions.filtervalue.builtin.GreaterThanOperator;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.extensions.filtervalue.builtin.GreaterThanOrEqualOperator;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.extensions.filtervalue.builtin.LessThanOperator;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.extensions.filtervalue.builtin.LessThanOrEqualOperator;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.extensions.filtervalue.builtin.NotEqualsOperator;
import org.knime.database.agent.rowfilter.DBOperators;

/**
 * Built-in operator IDs used by the DB Row Filter parameter registry, which mirror the
 * {@link org.knime.database.agent.rowfilter.DBOperators} available in the DB Row Filter agent.
 *
 * @author Manuel Hotz
 * @since 5.12
 */
// Note: we need to have a mapping and not directly use the DBFilterOperators, since the latter
// have a duplicate ID for NULL/IS_NULL...
public enum FilterOperators {

        /**
         * {@link DBOperators#IS_NULL}.
         */
        IS_NULL("IS_NULL"),
        /**
         * {@link DBOperators#IS_NOT_NULL}.
         */
        IS_NOT_NULL("IS_NOT_NULL"),
        /**
         * {@link DBOperators#EQUAL}.
         */
        @SuppressWarnings("restriction")
        EQUALS(EqualsOperator.ID),
        /**
         * {@link DBOperators#NOT_EQUAL}.
         */
        @SuppressWarnings("restriction")
        NOT_EQUALS(NotEqualsOperator.ID),
        /**
         * {@link DBOperators#LESS}.
         */
        @SuppressWarnings("restriction")
        LESS_THAN(LessThanOperator.ID),
        /**
         * {@link DBOperators#LESS_OR_EQUAL}.
         */
        @SuppressWarnings("restriction")
        LESS_THAN_OR_EQUAL(LessThanOrEqualOperator.ID),
        /**
         * {@link DBOperators#GREATER}.
         */
        @SuppressWarnings("restriction")
        GREATER_THAN(GreaterThanOperator.ID),
        /**
         * {@link DBOperators#GREATER_OR_EQUAL}.
         */
        @SuppressWarnings("restriction")
        GREATER_THAN_OR_EQUAL(GreaterThanOrEqualOperator.ID),
        /**
         * {@link DBOperators#LIKE}.
         */
        LIKE("LIKE"),
        /**
         * {@link DBOperators#NOT_LIKE}.
         */
        NOT_LIKE("NOT_LIKE"),
        /**
         * {@link DBOperators#RLIKE}.
         */
        RLIKE("RLIKE"),
        /**
         * {@link DBOperators#BETWEEN}.
         */
        BETWEEN("BETWEEN");

    private final String m_id;

    FilterOperators(final String id) {
        m_id = id;
    }

    /**
     * Unique identifier for the operator in the parameters.
     * @return the unique identifier
     */
    public String id() {
        return m_id;
    }
}
