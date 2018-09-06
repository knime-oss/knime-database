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
 *   Oct 6, 2017 (Viktor_Buria): created
 */
package org.knime.database.agent.ddl;

import java.util.Objects;

import org.knime.database.model.impl.DefaultDBTable;

/**
 * Input parameters for the DROP database table operation.
 *
 * @author Viktor Buria
 */
public class DropTableParameters {

    private final DefaultDBTable m_table;

    private final boolean m_cascade;

    private final boolean m_failIfNotExists;

    /**
     * Constructs a {@link DropTableParameters} object.
     *
     * @param table table to drop
     * @param cascade <code>true</code> if the CASCADE option should be used to DROP table, otherwise <code>false</code>
     */
    public DropTableParameters(final DefaultDBTable table, final boolean cascade) {
        this(table, cascade, false);
    }

    /**
     * Constructs a {@link DropTableParameters} object with the {@code failIfNotExists} option.
     *
     * @param table the table definition to apply DROP operation
     * @param cascade {@code true} if the CASCADE option should be used to drop table, otherwise {@code false}
     * @param failIfNotExists {@code true} if operation should {@code FAIL} when the required table does not exists,
     *            otherwise {@code false}
     */
    public DropTableParameters(final DefaultDBTable table, final boolean cascade, final boolean failIfNotExists) {
        Objects.requireNonNull(table);
        m_table = table;
        m_cascade = cascade;
        m_failIfNotExists = failIfNotExists;
    }

    /**
     * Gets the database table.
     *
     * @return the {@link DefaultDBTable} object
     */
    public DefaultDBTable getTable() {
        return m_table;
    }

    /**
     * Gets {@code true} if the CASCADE option should be used to DROP table, otherwise {@code true}.
     *
     * @return a boolean flag for the <em>CASCADE</em> option
     */
    public boolean isCascade() {
        return m_cascade;
    }

    /**
     * Gets {@code true} if operation should FAIL when the required table does not exists, otherwise {@code false}.
     *
     * @return a boolean flag for the <em>fail if not exists</em> option
     */
    public boolean isFailIfNotExists() {
        return m_failIfNotExists;
    }

}
