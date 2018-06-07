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
 *   Dec 12, 2017 (Viktor_Buria): created
 */
package org.knime.database.node.component.typeconverter.domain;

import java.sql.SQLType;
import java.util.Optional;

import javax.swing.Icon;

import org.knime.database.node.component.typeconverter.TypeUI;

/**
 * Implementation of TypeUI interface for the SQL type
 *
 * @author Viktor Buria, KNIME
 */
public class SQLTypeUI implements TypeUI<SQLType> {

    private final SQLType m_sqlType;

    /**
     * Constructor
     *
     * @param sqlType the SQL type
     */
    public SQLTypeUI(final SQLType sqlType) {
        m_sqlType = sqlType;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return m_sqlType.getName();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Icon> getIcon() {
        return Optional.empty();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLType getRawValue() {
        return m_sqlType;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((m_sqlType == null) ? 0 : m_sqlType.hashCode());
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
        final SQLTypeUI other = (SQLTypeUI)obj;
        if (m_sqlType == null) {
            if (other.m_sqlType != null) {
                return false;
            }
        } else if (!m_sqlType.equals(other.m_sqlType)) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return getName();
    }

}
