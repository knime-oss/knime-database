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
 *   Nov 3, 2025 (Paul Baernreuther): created
 */
package org.knime.database.node.manipulation.binner;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.apache.commons.lang3.concurrent.ConcurrentException;
import org.apache.commons.lang3.concurrent.LazyInitializer;
import org.dmg.pmml.DerivedFieldDocument.DerivedField;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataTableSpecCreator;
import org.knime.core.data.def.StringCell.StringCellFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.pmml.PMMLPortObject;
import org.knime.core.node.port.pmml.preproc.DerivedFieldMapper;
import org.knime.core.util.Pair;
import org.knime.core.util.binning.BinningPMMLApplyUtil;
import org.knime.core.util.binning.BinningSettings.BinBoundary;
import org.knime.core.util.binning.BinningSettings.BinNamingScheme;
import org.knime.core.util.binning.BinningSettings.BinNamingUtils;
import org.knime.core.util.binning.BinningSettings.BinNamingUtils.BinNamingNumberFormatter;
import org.knime.core.util.binning.BinningSettings.BinningMethod;
import org.knime.core.util.binning.BinningUtil;
import org.knime.core.util.binning.numeric.Bin;
import org.knime.core.util.binning.numeric.NumericBin;
import org.knime.core.util.binning.numeric.PMMLBinningTranslator;
import org.knime.database.DBDataObject;
import org.knime.database.agent.binning.DBBinner;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.manipulation.binning.AbstractWebUIDBBinnerNodeModel;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.parameters.widget.choices.util.ColumnSelectionUtil;

class DBBinnerNodeModel extends AbstractWebUIDBBinnerNodeModel<DBBinnerNodeParameters> {

    DBBinnerNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE, PMMLPortObject.TYPE},
            DBBinnerNodeParameters.class);
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBBinnerNodeModel.class);

    private PMMLPortObject m_pmmlObject;

    private DBDataPortObjectSpec m_dataSpec;

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs, final DBBinnerNodeParameters params)
        throws InvalidSettingsException {
        final DBDataPortObjectSpec dbPortSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[0]);
        final DBDataObject data = dbPortSpec.getData();
        final DBSession session = dbPortSpec.getDBSession();
        if (!session.getAttributeValues().get(DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED)) {
            return new PortObjectSpec[]{null, null};
        }
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        final DataTypeMappingConfiguration<SQLType> externalToKnime = dbPortSpec.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME);

        final var inSpec = data.getKNIMETableSpec();
        final var possibleColumns = ColumnSelectionUtil.getDoubleColumns(inSpec);
        final String[] missingIncludeColumns = params.m_selectedColumns.getMissingSelected(possibleColumns);
        final String[] includeColumns = params.m_selectedColumns.filter(possibleColumns);
        final boolean multipleColumns = includeColumns.length > 1;
        checkLongBinColumns(inSpec, Arrays.asList(missingIncludeColumns));
        validateSupportsCase(session, multipleColumns);
        checkLongBinColumns(inSpec, Arrays.asList(includeColumns));

        final ConfigureExecutionMonitor exec = new ConfigureExecutionMonitor(session);
        try {
            m_pmmlObject = createPMMLPortObject(exec, session, data, externalToKnime, params);
            m_dataSpec = DBDataPortObjectSpec.create(exec, dbPortSpec,
                () -> createDBDataObject(exec, session, data, m_pmmlObject, externalToKnime));
            return new PortObjectSpec[]{m_dataSpec, m_pmmlObject.getSpec()};
        } catch (CanceledExecutionException e) {
            //Call to configure() should not fail but simply should behave like don't fetch metadata in configure.
            LOGGER.warn(e.getMessage());
            return new PortObjectSpec[]{null, null};
        } catch (IOException e) {
            throw new InvalidSettingsException(e);
        }
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec,
        final DBBinnerNodeParameters params) throws Exception {
        final DBDataPortObject dbSpec = (DBDataPortObject)inData[0];
        if (m_dataSpec != null && m_pmmlObject != null) {
            return new PortObject[]{new DBDataPortObject(dbSpec, m_dataSpec.getData()), m_pmmlObject};
        }

        exec.setMessage("Retrieving metadata from database");
        final DBSession session = dbSpec.getDBSession();
        final DBDataObject data = dbSpec.getData();
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        final DataTypeMappingConfiguration<SQLType> externalToKnime =
            dbSpec.getExternalToKnimeTypeMapping().resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME);

        final PMMLPortObject pmmlPortObject = createPMMLPortObject(exec, session, data, externalToKnime, params);
        final DBDataObject newData = createDBDataObject(exec, session, data, pmmlPortObject, externalToKnime);

        return new PortObject[]{new DBDataPortObject(dbSpec, newData), pmmlPortObject};
    }

    @Override
    protected String[] getIncludeColumns(final DataTableSpec dataTableSpec, final PMMLPortObject pmmlPortObject,
        final DBBinnerNodeParameters params) throws InvalidSettingsException {
        return getIncludeColumns(dataTableSpec, params);
    }

    private PMMLPortObject createPMMLPortObject(final ExecutionMonitor exec, final DBSession session,
        final DBDataObject data, final DataTypeMappingConfiguration<SQLType> externalToKnime,
        final DBBinnerNodeParameters params) throws InvalidSettingsException, CanceledExecutionException, IOException {
        final var inSpec = data.getKNIMETableSpec();
        final var includeCols = getIncludeColumns(inSpec, params);
        if (includeCols.length == 0) {
            setWarningMessage("No binning columns selected. Return input query.");
        }
        final LazyInitializer<Map<String, Pair<Double, Double>>> maxAndMin =
            getMinMaxMap(exec, session, data, externalToKnime, includeCols);

        final var outputColumns = getOutputColumns(params, includeCols);
        final var inSpecWithAppendedCols = createInputSpecWithAppendedColumns(inSpec, outputColumns);

        final var outPMMLSpec =
            BinningPMMLApplyUtil.createPMMLOutSpec(inSpecWithAppendedCols, Arrays.asList(includeCols));
        final var outPMMLPortObject = new PMMLPortObject(outPMMLSpec, null, inSpec);

        final var translator = createTranslator(inSpec, params, includeCols, outputColumns, maxAndMin);
        outPMMLPortObject.addGlobalTransformations(translator.exportToTransDict());
        return outPMMLPortObject;

    }

    private static String[] getIncludeColumns(final DataTableSpec dataTableSpec,
        final DBBinnerNodeParameters params) {
        final var possibleColumns = ColumnSelectionUtil.getDoubleColumns(dataTableSpec);
        return params.m_selectedColumns.filter(possibleColumns);
    }

    private static LazyInitializer<Map<String, Pair<Double, Double>>> getMinMaxMap(final ExecutionMonitor exec,
        final DBSession session, final DBDataObject data, final DataTypeMappingConfiguration<SQLType> externalToKnime,
        final String[] includeCols) {
        final LazyInitializer<Map<String, Pair<Double, Double>>> maxAndMin = new LazyInitializer<>() {

            @Override
            protected Map<String, Pair<Double, Double>> initialize() throws ConcurrentException {
                try {
                    return includeCols.length == 0 ? new HashMap<>() : session.getAgent(DBBinner.class)
                        .createBinnerMaxMinMap(exec, data.getQuery(), includeCols, externalToKnime);
                } catch (SQLException | CanceledExecutionException | InvalidSettingsException | IOException e) {
                    throw new ConcurrentException( // TODO better exception handling
                        "Could not retrieve boundaries from database. Exception: " + e.getMessage(), e);
                }
            }

        };
        return maxAndMin;
    }

    private static DataTableSpec createInputSpecWithAppendedColumns(final DataTableSpec inSpec,
        final List<String> outputColumns) {
        var specCreator = new DataTableSpecCreator(inSpec);
        for (String outputColumn : outputColumns) {
            if (!inSpec.containsName(outputColumn)) {
                specCreator.addColumns( //
                    new DataColumnSpecCreator(outputColumn, StringCellFactory.TYPE).createSpec() //
                );
            }
        }
        return specCreator.createSpec();
    }

    private static List<String> getOutputColumns(final DBBinnerNodeParameters modelSettings,
        final String[] selectedColumns) {
        return Arrays.stream(selectedColumns) //
            .map(inputColName -> modelSettings.m_replaceOrAppend == DBBinnerNodeParameters.ReplaceOrAppend.REPLACE //
                ? inputColName //
                : (inputColName + modelSettings.m_suffix)) //
            .toList();
    }

    private static PMMLBinningTranslator createTranslator(final DataTableSpec inSpec, //
        final DBBinnerNodeParameters modelSettings, //
        final String[] selectedColumns, //
        final List<String> outputColumns, //
        final LazyInitializer<Map<String, Pair<Double, Double>>> maxAndMin)
        throws CanceledExecutionException, InvalidSettingsException {
        final var binningMethod = getBinningMethod(modelSettings);

        Map<String, String> inColToOutCol = new HashMap<>();
        Map<String, Bin[]> binsByColumnName = new HashMap<>();

        for (int i = 0; i < selectedColumns.length; i++) {
            final var inputColName = selectedColumns[i];
            final var binNamingScheme = createBinNamingScheme(modelSettings);

            List<NumericBin> bins = null;
            try {
                bins = createBins(//
                    binningMethod, //
                    binNamingScheme, //
                    () -> {
                        // may throw IllegalArgumentException
                        final var minMax = retrieveMinMax(maxAndMin, inputColName);
                        return new MinMax(minMax.getFirst(), minMax.getSecond());
                    });

            } catch (IllegalArgumentException ex) {
                throw new InvalidSettingsException(
                    String.format("Error while computing bins for column %s: %s", inputColName, ex.getMessage()), ex);
            }

            inColToOutCol.put(inputColName,
                modelSettings.m_replaceOrAppend == DBBinnerNodeParameters.ReplaceOrAppend.REPLACE ? null
                    : outputColumns.get(i));
            binsByColumnName.put(inputColName, bins.stream().toArray(Bin[]::new));

        }

        return new PMMLBinningTranslator( //
            binsByColumnName, //
            inColToOutCol, //
            new DerivedFieldMapper((DerivedField[])null) //
        );
    }

    private static Pair<Double, Double>
        retrieveMinMax(final LazyInitializer<Map<String, Pair<Double, Double>>> maxAndMin, final String inputColName) {
        Pair<Double, Double> minMax;
        try {
            minMax = maxAndMin.get().get(inputColName);
        } catch (ConcurrentException e) {
            throw new IllegalArgumentException("Could not retrieve min/max: " + e.getMessage(), e);
        }
        if (minMax == null) {
            throw new IllegalArgumentException("Could not retrieve min/max.");
        }
        return minMax;
    }

    private record MinMax(double min, double max) {
    }

    private static List<NumericBin> createBins(final BinningMethod binningMethod, final BinNamingScheme binNamingScheme,
        final Supplier<MinMax> getMinMax) {
        List<BinBoundary> edges = createEdges(binningMethod, getMinMax);
        return BinningUtil.createBins(edges, binNamingScheme);
    }

    private static List<BinBoundary> createEdges(final BinningMethod binningMethod, final Supplier<MinMax> getMinMax) {
        if (binningMethod instanceof BinningMethod.EqualWidth ew) {
            final var minMax = getMinMax.get();
            return BinningUtil.createEdgesForEqualWidth(minMax.min, minMax.max, ew.integerBounds(), ew.numBins());
        }
        if (binningMethod instanceof BinningMethod.FixedBoundaries fb) {
            return Arrays.asList(fb.boundaries());
        }
        throw new IllegalArgumentException("Unsupported binning method: " + binningMethod.getClass().getSimpleName());
    }

    private static BinningMethod getBinningMethod(final DBBinnerNodeParameters params) {
        return switch (params.m_binningType) {
            case CUSTOM_CUTOFFS -> new BinningMethod.FixedBoundaries( //
                Arrays.stream(params.m_customCutoffs) //
                    .map(c -> new BinBoundary(c.m_cutoff, c.m_matchType.m_baseValue)) //
                    .toArray(BinBoundary[]::new) //
                );
            case EQUAL_WIDTH -> new BinningMethod.EqualWidth(params.m_numberOfBins, params.m_enforceIntegerCutoffs);
        };
    }

    private static BinNamingScheme createBinNamingScheme(final DBBinnerNodeParameters params)
        throws InvalidSettingsException {
        var binNaming = switch (params.m_binNames) {
            case NUMBERED -> BinNamingUtils.getNumberedBinNaming(params.m_prefix);
            case BORDERS -> BinNamingUtils.getBordersBinNaming(getNumberFormatting(params));
            case MIDPOINTS -> BinNamingUtils.getMidpointsBinNaming(getNumberFormatting(params));
        };
        return new BinNamingScheme(binNaming, params.m_lowerOutlierValue, params.m_upperOutlierValue);
    }

    private static BinNamingNumberFormatter getNumberFormatting(final DBBinnerNodeParameters params)
        throws InvalidSettingsException {
        if (params.m_numberFormattingMode == DBBinnerNodeParameters.NumberFormattingMode.DEFAULT) {
            return BinNamingUtils.BinNamingNumberFormatterUtils.defaultFormatHandler;
        }
        return params.m_numberFormatParameters.toNumberFormatter()::format;
    }
}
