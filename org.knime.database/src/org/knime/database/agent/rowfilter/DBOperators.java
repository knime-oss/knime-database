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
 */

package org.knime.database.agent.rowfilter;

import org.knime.base.data.filter.row.dialog.model.Operator;

/**
 * Defines and registers default set of database operators and panels.
 *
 * @author Viktor Buria
 */
public final class DBOperators {

    /**
     * The {@code is null} operator.
     */
    public static final Operator IS_NULL = new Operator("isNull", "IS NULL");

    /**
     * The {@code is not null} operator.
     */
    public static final Operator IS_NOT_NULL = new Operator("isNull", "IS NOT NULL");

    /**
     * The {@code equal} operator.
     */
    public static final Operator EQUAL = new Operator("equal", "=");

    /**
     * The {@code not equal} operator.
     */
    public static final Operator NOT_EQUAL = new Operator("notEqual", "!=");

    /**
     * The {@code like} operator.
     */
    public static final Operator LIKE = new Operator("like", "LIKE");

    /**
     * The {@code not like} operator.
     * @since 4.6
     */
    public static final Operator NOT_LIKE = new Operator("notLike", "NOT LIKE");

    /**
     * The {@code rlike} operator (like with regex).
     */
    public static final Operator RLIKE = new Operator("rlike", "RLIKE");

    /**
     * The {@code greater} operator.
     */
    public static final Operator GREATER = new Operator("greater", ">");

    /**
     * The {@code greater or equal} operator.
     */
    public static final Operator GREATER_OR_EQUAL = new Operator("greaterOrEqual", ">=");

    /**
     * The {@code less} operator.
     */
    public static final Operator LESS = new Operator("less", "<");

    /**
     * The {@code less or equal} operator.
     */
    public static final Operator LESS_OR_EQUAL = new Operator("lessOrEqual", "<=");

    /**
     * The {@code between} operator.
     */
    public static final Operator BETWEEN = new Operator("between", "BETWEEN");

    /**
     * The {@code in} operator.
     */
    public static final Operator IN = new Operator("in", "IN");

    private DBOperators() {
        throw new UnsupportedOperationException();
    }
}
