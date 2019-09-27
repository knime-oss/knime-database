/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.agent.writer;

import static java.util.Arrays.asList;
import static java.util.Collections.emptyList;
import static java.util.Collections.unmodifiableList;

import java.sql.SQLType;
import java.util.List;
import java.util.Objects;

import org.knime.core.node.streamable.RowInput;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Main container for all information to write and manipulate data in a DB.
 *
 * @author Mor Kalla
 */
public class WriterParameters {

    private final UIParameters m_uiParameters;

    private final InputData m_inputData;

    private final List<DMLStatusListener> m_listeners;

    private final DataTypeMappingConfiguration<SQLType> m_knimeToExternal;

    /**
     * Constructs a {@link WriterParameters} object.
     *
     * @param uiParameters the {@link UIParameters} object
     * @param inputData the {@link InputData} object
     * @param knimeToExternal the configuration that contains the data type mapping rules
     * @param listeners {@link DMLStatusListener} that provides status information on a data manipulation operation
     */
    public WriterParameters(final UIParameters uiParameters, final InputData inputData,
        final DataTypeMappingConfiguration<SQLType> knimeToExternal, final DMLStatusListener... listeners) {
        m_uiParameters = uiParameters;
        m_inputData = inputData;
        m_knimeToExternal = Objects.requireNonNull(knimeToExternal, "knimeToExternal");
        m_listeners = listeners == null || listeners.length == 0 ? emptyList() : unmodifiableList(asList(listeners));
    }

    /**
     * Gets the UI parameters.
     *
     * @return the UI parameters
     */
    public UIParameters getUIParameters() {
        return m_uiParameters;
    }

    /**
     * Gets the input data.
     *
     * @return the {@link InputData} with the {@link RowInput} and the size of the input
     */
    public InputData getInputData() {
        return m_inputData;
    }

    /**
     * Gets the dml status listeners.
     *
     * @return the list of {@link DMLStatusListener}
     */
    public List<DMLStatusListener> getListeners() {
        return m_listeners;
    }

    /**
     * Gets the configuration that contains the data type mapping rules.
     *
     * @return the configuration that contains the data type mapping rules.
     */
    public DataTypeMappingConfiguration<SQLType> getDataTypeMappingConfiguration() {
        return m_knimeToExternal;
    }

}
