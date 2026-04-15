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
 *   May 16, 2025 (david): created
 */
package org.knime.database.node.hiddentestnode;

import java.util.Arrays;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeModel;
import org.knime.database.node.DBDataNodeModel;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;

/**
 * Abstract base class for node models that use only a {@link DBSessionPortObject}(s) as input (output can be any array
 * of port objects).
 *
 * @author David Hickey, TNG Technology Consulting GmbH
 * @param <S> the type of the node settings
 */
public abstract class DBSessionWebUiNodeModel<S extends NodeParameters> extends WebUINodeModel<S> {

    protected DBSessionWebUiNodeModel(final WebUINodeConfiguration configuration, final Class<S> modelSettingsClass) {
        super(configuration, modelSettingsClass);
    }

    @Override
    protected final DataTableSpec[] configure(final DataTableSpec[] inSpecs, final S modelSettings)
        throws InvalidSettingsException {
        // should never be called
        throw new UnsupportedOperationException("Not supported.");
    }

    @Override
    protected final BufferedDataTable[] execute(final BufferedDataTable[] inData, final ExecutionContext exec,
        final S modelSettings) throws Exception {
        // should never be called
        throw new UnsupportedOperationException("Not supported.");
    }

    @Override
    protected final BufferedDataTable[] execute(final BufferedDataTable[] inObjects, final ExecutionContext exec)
        throws Exception {
        // should never be called
        throw new UnsupportedOperationException("Not supported.");
    }

    @Override
    protected final PortObjectSpec[] configure(final PortObjectSpec[] inSpecs, final S modelSettings)
        throws InvalidSettingsException {
        // defer to the DBDataPortObject version of configure
        DBSessionPortObjectSpec[] dbSpecs = new DBSessionPortObjectSpec[inSpecs.length];
        for (int i = 0; i < inSpecs.length; i++) {
            dbSpecs[i] = DBNodeModelHelper.asDBSessionPortObjectSpec(inSpecs[i]);
        }

        return configure(dbSpecs, modelSettings);
    }

    @Override
    protected final PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec,
        final S modelSettings) throws Exception {
        // defer to the DBDataPortObject version of execute
        var castInObjects = Arrays.stream(inObjects) //
            .map(DBSessionPortObject.class::cast) //
            .toArray(DBSessionPortObject[]::new);

        return execute(castInObjects, modelSettings, exec);
    }

    /**
     * Execute the node model. See {@link DBDataNodeModel#execute(PortObject[], ExecutionContext)} for more details.
     * Note that while child classes may override this method, in most cases it should not be necessary.
     *
     * @param inData the input data to process
     * @param settings the settings for the node
     * @param exec the execution context
     * @return the output
     * @throws Exception
     */
    public abstract PortObject[] execute(DBSessionPortObject[] inData, S settings, ExecutionContext exec)
        throws Exception;

    /**
     * Configure the node model. See {@link DBDataNodeModel#configure(PortObjectSpec[], NodeParameters)} for more
     * details. Note that while child classes may override this method, in most cases it should not be necessary.
     *
     * @param inSpecs the input specs
     * @param settings the settings for the node
     * @return the output specs
     * @throws InvalidSettingsException
     */
    public abstract PortObjectSpec[] configure(DBSessionPortObjectSpec[] inSpecs, S settings)
        throws InvalidSettingsException;
}
