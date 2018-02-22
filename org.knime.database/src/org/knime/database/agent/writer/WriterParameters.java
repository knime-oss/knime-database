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
 *   Sep 21, 2017 (Tobias): created
 */
package org.knime.database.agent.writer;

import java.util.Arrays;
import java.util.List;

import org.knime.core.node.streamable.RowInput;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;

/**
 * Main container for all information to write and manipulate data in a DB.
 *
 * @author Tobias Koetter, KNIME
 */
public class WriterParameters {

    private final int m_batchSize;

    private final boolean m_failOnError;

    private final RowInput m_rowInput;

    private final List<DMLStatusListener> m_listeners;

    private final KNIME2DBTypeConverterFactory[] m_converterFactories;

    /**
     * Constructor for class WriterParameters.
     *
     * @param batchSize
     * @param failOnError
     * @param rowInput
     * @param converterFactories
     * @param listeners {@link DMLStatusListener} that provides status information on a data manipulation operation
     */
    public WriterParameters(final int batchSize, final boolean failOnError, final RowInput rowInput,
        final KNIME2DBTypeConverterFactory[] converterFactories, final DMLStatusListener... listeners) {
        m_batchSize = batchSize;
        m_failOnError = failOnError;
        m_rowInput = rowInput;
        m_converterFactories = converterFactories;
        m_listeners = Arrays.asList(listeners);
    }

    /**
     * @return the batch size to use when write to the DB or 1 if batching sholdn't be used
     */
    public int batchSize() {
        return m_batchSize;
    }

    /**
     * @return true if the DB operation should fail if an error occurs otherwise the operation will continue and try to
     *         update as many rows as possible
     */
    public boolean failOnError() {
        return m_failOnError;
    }

    /**
     * @return the {@link RowInput} with the rows that contain the information which rows to manipulate
     */
    public RowInput getRowInput() {
        return m_rowInput;
    }

    /**
     * @return the list of {@link DMLStatusListener}
     */
    public List<DMLStatusListener> getListeners() {
        return m_listeners;
    }

    /**
     * @return the array of {@link KNIME2DBTypeConverterFactory}
     */
    public KNIME2DBTypeConverterFactory[] getConverterFactories() {
        return m_converterFactories;
    }

}
