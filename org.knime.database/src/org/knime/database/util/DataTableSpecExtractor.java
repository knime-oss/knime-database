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
 *   15 Jan 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.util;

import java.util.Optional;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.port.PortObjectSpec;

/**
 * Extractor for KNIME Table specs from generic {@link PortObjectSpec}s used in the
 * {@link DataTableSpecExtractorService}.
 *
 * This interface can be implemented for port object specs that conceptually wrap KNIME tables, i.e. which can provide
 * a {@link DataTableSpec} that describes the structure of the table data they represent.
 *
 * For example, it can be used to probe an input port spec for the data table spec without knowing the concrete
 * implementation of the input spec.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 * @since 5.11
 */
public interface DataTableSpecExtractor {

    /**
     * Returns the concrete {@link PortObjectSpec} subclass that this extractor can handle, i.e. which can be passed
     * to {@link #getDataTableSpec(PortObjectSpec)} without throwing an exception. Implementations must
     * return the exact class object of the handled spec type, i.e. not a supertype or interface.
     *
     * @return port object spec subclass that this extractor can handle
     */
    Class<? extends PortObjectSpec> getHandledSpecType();

    /**
     * Extracts a {@link DataTableSpec} from the given {@link PortObjectSpec} if possible.
     *
     * @param spec the non-{@code null} spec to extract from
     * @return the extracted {@link DataTableSpec}, or an empty {@link Optional} if extraction is not possible, e.g.
     *           because the given spec object does not represent a table
     */
    Optional<DataTableSpec> getDataTableSpec(PortObjectSpec spec);
}
