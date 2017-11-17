/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Sep 21, 2017 (Tobias): created
 */
package org.knime.database.api;

import org.apache.commons.lang3.Validate;

/**
 * Type of database e.g. Oracle, MySQL, etc.
 * @author Tobias Koetter, KNIME
 */
public class DBType {

    public static final DBType DEFAULT = new DBType("default", "Any database");
    public static final DBType H2 = new DBType("h2", "H2 Database");
    public static final DBType POSTGRES = new DBType("postgres", "Postgres Database");
    public static final DBType ORACLE = new DBType("oracle", "Oracle Database");
    public static final DBType MS_SQL_SERVER = new DBType("mssqlserver", "MS SQL Database");
    public static final DBType MY_SQL = new DBType("mysql", "My SQL Database");
    public static final DBType SQL_LITE = new DBType("sqllite", "SQL Lite Database");
    public static final DBType IBM_DB2 = new DBType("db2", "IBM DB2 Database");

    private final String m_name;
    private final String m_description;

    /**
     * @param name unique name that is used for registration and lookup
     */
    public DBType(final String name) {
        this(name, name);
    }

    /**
     * @param name unique type name that is used for registration and lookup
     * @param description label shown to the user
     *
     */
    public DBType(final String name, final String description) {
        Validate.notEmpty(name);
        Validate.notEmpty(description);

        m_name = name;
        m_description = description;
    }

    /**
     * @return the unique type name
     */
    public String getName() {
        return m_name;
    }

    /**
     * @return the name that should be used when the type is displayed to the user
     */
    public String getDescription() {
        return m_description;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((m_name == null) ? 0 : m_name.hashCode());
        return result;
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        DBType other = (DBType)obj;
        if (m_name == null) {
            if (other.m_name != null) {
                return false;
            }
        } else if (!m_name.equals(other.m_name)) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "DBType [m_name=" + m_name + ", m_description=" + m_description + "]";
    }

}
