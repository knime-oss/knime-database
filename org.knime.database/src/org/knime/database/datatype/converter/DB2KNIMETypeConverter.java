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
 *   16.04.2017 (koetter): created
 */
package org.knime.database.datatype.converter;

import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataType;
import org.knime.core.data.MissingCell;

/**
 * Interface that reads a value from a database and converts it into a KNIME {@link DataCell} of specific
 * {@link DataType}.
 * 
 * @noextend Pending API.
 * @noimplement Pending API.
 * @author Tobias Koetter, KNIME.com
 */
public interface DB2KNIMETypeConverter {

    /**
     * @return the {@link DataType} this converter returns when converting a database value
     */
    public DataType getKNIMEType();

    /**
     * @param rs the {@link ResultSet} to read from
     * @param idx the index of the value in the {@link ResultSet} starting at <b>1</b> e.g. the first column is 1, the
     *            second is 2, ...
     * @return the value as {@link DataCell}. Might be a {@link MissingCell}. The {@link DataType} of the returned cell
     *         is specified by the {@link #getKNIMEType()} method.
     *
     * @throws SQLException if an exception occurs while reading the value from the db
     * @throws IOException if an exception occurs while reading the value from the db
     */
    public DataCell readValue(ResultSet rs, int idx) throws SQLException, IOException;
}
