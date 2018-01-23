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
 *   Oct 17, 2017 (Tobias): created
 */
package org.knime.database.node.io.writer;

import static org.knime.database.node.util.PortSpecHelper.isClassNotEqual;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.database.agent.metadata.impl.model.DBTableName;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.component.typeconverter.TypeConverterTableRow;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 *
 * @author Tobias Koetter, KNIME
 */
public class DBWriterNodeModel extends DBNodeModel {

    private final DBWriterConfig m_config = new DBWriterConfig();

    /**
     * Default Constructor.
     */
    protected DBWriterNodeModel() {
        super(new PortType[]{BufferedDataTable.TYPE, DBSessionPortObject.TYPE}, new PortType[]{});
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        // checking type of  input ports
        if (isClassNotEqual(inSpecs[0], DataTableSpec.class)
            || isClassNotEqual(inSpecs[1], DBSessionPortObjectSpec.class)) {
            throw new IllegalArgumentException("Wrong input port specifications");
        }

        // DB Session should be present
        final DBSessionPortObjectSpec sessionSpec = (DBSessionPortObjectSpec)inSpecs[1];
        if (!sessionSpec.isSessionExists()) {
            throw new InvalidSettingsException("No valid database session provided via second input port");
        }

        // check output table name
        final String table = m_config.getTableSelector().getTable();
        if (StringUtils.isBlank(table)) {
            throw new InvalidSettingsException("Configure node and enter a valid table name.");
        }

        return null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        final BufferedDataTable dataTable = (BufferedDataTable)inObjects[0];
        final DBSessionPortObject sessionPort = (DBSessionPortObject)inObjects[1];

        final DBSession dbSession = sessionPort.getDBSession();
        final DBTableName tableName =
            new DBTableName(m_config.getTableSelector().getTable(), m_config.getTableSelector().getSchema());
        final int batchSize = m_config.getBatchSize().getIntValue();
        final boolean failOnError = m_config.getFailOnError().getBooleanValue();

        final DataTableRowInput rowInput = new DataTableRowInput(dataTable);

        final KNIME2DBTypeConverterFactory[] converters = getConverters(dbSession.getTypeConverterRegistry());
        final InsertParameters insertParameters = new InsertParameters(batchSize, failOnError, rowInput, converters);

        exec.setMessage("Writing data...");
        final DMLResult result = dbSession.getDBWriter().insert(exec, tableName, insertParameters);
        if (result.hasWarnings()) {
            //TODO: Could be more then one warning. How to show it?
            super.setWarningMessage(result.getWarnings()[0]);
        }

        //TODO: What should be returned (new BufferedDataTable[0] or null)?
        return null;
    }

    private KNIME2DBTypeConverterFactory[] getConverters(final DBTypeConverterRegistry dbTypeConverterRegistry)
        throws InvalidSettingsException {

        final List<KNIME2DBTypeConverterFactory> converters = new ArrayList<>();

        final List<TypeConverterTableRow<DataType>> rows = m_config.getTypeConverter().getRows();
        for (TypeConverterTableRow<DataType> row : rows) {
            String converterId = row.getTypeConverterId();

            Optional<KNIME2DBTypeConverterFactory> converter =
                dbTypeConverterRegistry.getKNIME2DBConverter(converterId);

            if (!converter.isPresent()) {
                throw new InvalidSettingsException(String.format("Converter [%s] doesn't exists", converterId));
            } else {
                converters.add(converter.get());
            }
        }

        return converters.toArray(new KNIME2DBTypeConverterFactory[converters.size()]);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_config.saveSettingsTo(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadSettingsForModel(settings);
    }

}
