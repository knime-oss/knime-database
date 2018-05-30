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
 *   May 11, 2018 (viktor): created
 */
package org.knime.database.node.connector.file;

import org.knime.core.node.ExecutionContext;
import org.knime.core.node.port.PortObject;
import org.knime.database.connection.DBConnectionParameters;
import org.knime.database.node.connector.AbstractDBConnectorNodeModel;
import org.knime.database.node.connector.DBLocationType;

/**
 * An abstract node model to change the <em>file-based database connector node</em> {@linkplain FileDBConnectorSettings
 * settings}.
 *
 * @param <S> the type of file-based database {@linkplain FileDBConnectorSettings connector settings}
 * @author Viktor Buria
 */
public abstract class FileDBConnectorNodeModel<S extends FileDBConnectorSettings>
    extends AbstractDBConnectorNodeModel<S> {

    private static final String MESSAGE_DATA_IS_IN_MEMORY_DATABASE =
        "Data is stored only in memory and will become unavailable when the connector node is reset"
            + " or the application is closed.";

    /**
     * Constructs a {@link FileDBConnectorNodeModel} object.
     *
     * @param settings the file-based connector's {@linkplain FileDBConnectorSettings settings}
     */
    protected FileDBConnectorNodeModel(final S settings) {
        super(settings);
    }

    @Override
    protected DBConnectionParameters createConnectionParameters(final S settings) {
        return new DBConnectionParameters(settings.getDBUrl(), null, null);
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        if (getSettings().getLocation() == DBLocationType.IN_MEMORY) {
            setWarningMessage(MESSAGE_DATA_IS_IN_MEMORY_DATABASE);
        }

        return super.execute(inObjects, exec);
    }
}
