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
 *   2017. nov. 23. (Mor_Kalla): created
 */
package org.knime.database.node.io.reader.util;

import java.util.Optional;

import javax.swing.table.DefaultTableCellRenderer;

import org.knime.core.data.DataType;
import org.knime.database.api.DBSession;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Mor_Kalla
 */
@Deprecated
public class DBReaderKnimeTypeColumnCellRenderer extends DefaultTableCellRenderer {

    private DBTypeConverterRegistry m_dbTypeConverterRegistry;

    private static final long serialVersionUID = 4825319757654841792L;

    /**
     * @param dbTypeConverterRegistry - type converter registry from {@link DBSession}
     */
    public void setDBTypeConverterRegistry(final DBTypeConverterRegistry dbTypeConverterRegistry) {
        this.m_dbTypeConverterRegistry = dbTypeConverterRegistry;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void setValue(final Object value) {
        String converterId = (String)value;
        if (converterId == null) {
            setText("");
        } else {
            Optional<DB2KNIMETypeConverterFactory> converter =
                m_dbTypeConverterRegistry.getDB2KNIMEConverter(converterId);

            if (converter.isPresent()) {
                DataType dataType = converter.get().getKNIMEType();
                setText(dataType.toString());
                setIcon(dataType.getIcon());
            } else {
                throw new IllegalArgumentException(String.format("Converter [%s] doesn't exists", converterId));
            }

        }
    }

}
