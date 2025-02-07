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
 */

package org.knime.database.node.manipulation.binning.numeric;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.pmml.PMMLPortObject;
import org.knime.core.node.port.pmml.PMMLPortObjectSpec;
import org.knime.core.node.port.pmml.PMMLPortObjectSpecCreator;
import org.knime.core.node.port.pmml.preproc.DerivedFieldMapper;
import org.knime.core.util.binning.auto.AutoBinnerUtility;
import org.knime.core.util.binning.numeric.Bin;
import org.knime.core.util.binning.numeric.DBNumericBinnerConfig;
import org.knime.core.util.binning.numeric.PMMLBinningTranslator;
import org.knime.database.DBDataObject;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.manipulation.binning.AbstractDBBinnerNodeModel;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Node model class for database numeric-binner node.
 *
 * @author Mor Kalla
 */
public final class DBBinnerNumericNodeModel extends AbstractDBBinnerNodeModel {

    private final DBNumericBinnerConfig m_config = new DBNumericBinnerConfig();

    private DBDataPortObjectSpec m_dataSpec;

    /**
     * Constructs a {@link DBBinnerNumericNodeModel}.
     */
    DBBinnerNumericNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE, PMMLPortObject.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DBDataPortObjectSpec dbPortSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[0]);

        final DBDataObject data = dbPortSpec.getData();
        final DBSession session = dbPortSpec.getDBSession();

        final Map<String, Bin[]> columnToBins = m_config.getColumnToBins();
        final boolean multipleColumns = columnToBins.size() > 1;
        validateSupportsCase(session, multipleColumns);
        validateBinNames(columnToBins);
        checkLongBinColumns(data.getKNIMETableSpec(), columnToBins.keySet());

        final DataTableSpec outDataTableSpec =
            AutoBinnerUtility.createNewDataTableSpec(data.getKNIMETableSpec(), m_config.getColumnToAppended());
        final PMMLPortObject outPMMLPortObject = createPMMLPortObject(data.getKNIMETableSpec(), outDataTableSpec);

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final ConfigureExecutionMonitor exec = new ConfigureExecutionMonitor(session);

        m_dataSpec = DBDataPortObjectSpec.create(exec, dbPortSpec,
            () -> createDBDataObject(exec, session, data, outPMMLPortObject, dbPortSpec
                .getExternalToKnimeTypeMapping().resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME)));
        return new PortObjectSpec[]{m_dataSpec, outPMMLPortObject.getSpec()};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec)
        throws CanceledExecutionException, Exception {
        exec.setMessage("Retrieving metadata from database");
        validateBinNames(m_config.getColumnToBins());

        final DBDataPortObject dbSpec = (DBDataPortObject)inData[0];
        final DBDataObject data = dbSpec.getData();
        final DBSession session = dbSpec.getDBSession();

        final DataTableSpec outDataTableSpec =
            AutoBinnerUtility.createNewDataTableSpec(data.getKNIMETableSpec(), m_config.getColumnToAppended());
        final PMMLPortObject outPMMLPortObject = createPMMLPortObject(data.getKNIMETableSpec(), outDataTableSpec);
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        final DBDataObject newData = m_dataSpec == null ? createDBDataObject(exec, session, data, outPMMLPortObject,
            dbSpec.getExternalToKnimeTypeMapping().resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME))
            : m_dataSpec.getData();

        return new PortObject[]{new DBDataPortObject(dbSpec, newData), outPMMLPortObject};
    }

    private void validateBinNames(final Map<String, Bin[]> columnToBins) {
        if (columnToBins.isEmpty()) {
            setWarningMessage("No columns selected for binning. Return input query.");
        } else {
            for (Bin[] bins : columnToBins.values()) {
                final Set<String> binNames = new HashSet<>();
                final Optional<Bin> duplicate = Stream.of(bins).filter(b -> !binNames.add(b.getBinName())).findFirst();
                duplicate.ifPresent(
                    bin -> setWarningMessage("Bin name \"" + bin.getBinName() + "\" is used for different intervals."));
            }
        }
    }

    private PMMLPortObject createPMMLPortObject(final DataTableSpec inDataTableSpec,
        final DataTableSpec outDataTableSpec) {
        final PMMLPortObjectSpec initPMMLSpec = new PMMLPortObjectSpecCreator(outDataTableSpec).createSpec();
        final PMMLPortObject initPMMLPortObject = new PMMLPortObject(initPMMLSpec, null, outDataTableSpec);
        final PMMLBinningTranslator pmmlBinningTranslator = new PMMLBinningTranslator(m_config.getColumnToBins(),
            m_config.getColumnToAppended(), new DerivedFieldMapper(initPMMLPortObject));
        final PMMLPortObject outPMMLPortObject = new PMMLPortObject(initPMMLSpec, initPMMLPortObject, inDataTableSpec);
        outPMMLPortObject.addGlobalTransformations(pmmlBinningTranslator.exportToTransDict());
        return outPMMLPortObject;
    }

    @Override
    protected String[] getIncludeColumns(final DataTableSpec dataTableSpec, final PMMLPortObject pmmlPortObject) {
        final Map<String, Bin[]> columnToBins = m_config.getColumnToBins();
        return columnToBins.keySet().toArray(new String[0]);
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_config.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadValidatedSettingsFrom(settings);
    }

    @Override
    protected void resetInternal() {
        m_dataSpec = null;
    }
}
