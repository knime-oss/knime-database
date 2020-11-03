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
package org.knime.database.node.io.load;

import java.util.List;

import org.knime.core.node.ExecutionContext;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.port.DBPortObject;

/**
 * Container of the execution-time arguments for methods called from the executing node model.
 *
 * @param <M> the type of the non-standard model settings object. May be {@link Void} if not used.
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.3
 */
public class ExecutionParameters<M> {

    private final M m_customSettings;

    private final ExecutionContext m_executionContext;

    private final RowInput m_rowInput;

    private final DBPortObject m_dbPortObject;

    private final List<SettingsModel> m_settingsModels;

    /**
     * Constructs an {@link ExecutionParameters} object.
     *
     * @param rowInput the streamable data to insert into the database. May be a {@link DataTableRowInput} if the
     *            data source is a complete table.
     * @param dbPortObject a port object that contains an active database session.
     * @param settingsModels the standard {@link SettingsModel} objects storing the model settings of the node being
     *            executed.
     * @param customSettings the non-standard object storing the model settings of the node being executed.
     * @param executionContext the {@link ExecutionContext} for propagating progress information, detecting
     *            cancellation, and accessing context information.
     */
    public ExecutionParameters(final RowInput rowInput, final DBPortObject dbPortObject,
        final List<SettingsModel> settingsModels, final M customSettings, final ExecutionContext executionContext) {
        m_rowInput = rowInput;
        m_dbPortObject = dbPortObject;
        m_settingsModels = settingsModels;
        m_customSettings = customSettings;
        m_executionContext = executionContext;
    }

    /**
     * Gets the optional non-standard object storing the model settings of the node being executed.
     *
     * @return an object of type {@code M}, or {@code null}.
     */
    public M getCustomSettings() {
        return m_customSettings;
    }

    /**
     * Gets the {@link ExecutionContext} for propagating progress information, detecting cancellation, and accessing
     * context information.
     *
     * @return an {@link ExecutionContext} object.
     */
    public ExecutionContext getExecutionContext() {
        return m_executionContext;
    }

    /**
     * Gets the streamable data to insert into the database.
     *
     * @return a {@link RowInput} object. May be a {@link DataTableRowInput} if the data source is a complete table.
     */
    public RowInput getRowInput() {
        return m_rowInput;
    }

    /**
     * Gets the port object that contains an active database session.
     *
     * @return a {@link DBPortObject} instance.
     */
    public DBPortObject getDBPortObject() {
        return m_dbPortObject;
    }

    /**
     * Gets the standard {@link SettingsModel} objects storing the model settings of the node being executed.
     *
     * @return an unmodifiable list of {@link SettingsModel} objects.
     */
    public List<SettingsModel> getSettingsModels() {
        return m_settingsModels;
    }
}
