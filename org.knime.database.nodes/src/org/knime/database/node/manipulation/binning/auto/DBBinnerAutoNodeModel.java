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

package org.knime.database.node.manipulation.binning.auto;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.pmml.PMMLPortObject;
import org.knime.core.util.Pair;
import org.knime.core.util.binning.auto.AutoBinnerLearnSettings;
import org.knime.core.util.binning.auto.AutoBinnerUtility;
import org.knime.core.util.binning.auto.BinningMethod;
import org.knime.core.util.binning.auto.EqualityMethod;
import org.knime.core.util.binning.auto.pmml.PMMLPreprocDiscretize;
import org.knime.database.DBDataObject;
import org.knime.database.agent.binning.DBBinner;
import org.knime.database.connection.impl.DBConnectionManagerAttributes;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.manipulation.binning.AbstractDBBinnerNodeModel;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Node model class for database auto-binner node.
 *
 * @author Mor Kalla
 */
public final class DBBinnerAutoNodeModel extends AbstractDBBinnerNodeModel {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBBinnerAutoNodeModel.class);

    private final AutoBinnerLearnSettings m_settings;

    private PMMLPortObject m_pmmlObject;
    private DBDataPortObjectSpec m_dataSpec;

    /**
     * Constructs a {@link DBBinnerAutoNodeModel} object.
     */
    DBBinnerAutoNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE, PMMLPortObject.TYPE});
        m_settings = new AutoBinnerLearnSettings();
        //ensure that the fixed number method is selected since this is the only supported method
        m_settings.setMethod(BinningMethod.FIXED_NUMBER);
        m_settings.setEqualityMethod(EqualityMethod.WIDTH);
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        final DBDataPortObjectSpec dbPortSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[0]);
        final DBDataObject data = dbPortSpec.getData();
        final DBSession session = dbPortSpec.getDBSession();
        if (!session.getAttributeValues().get(DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED)) {
            return new PortObjectSpec[] {null, null};
        }
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        final DataTypeMappingConfiguration<SQLType> externalToKnime = dbPortSpec.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME);

        final String[] includeColumns =
                m_settings.getFilterConfiguration().applyTo(data.getKNIMETableSpec()).getIncludes();
        final boolean multipleColumns =
            includeColumns.length > 1;
        validateSupportsCase(session, multipleColumns);
        checkLongBinColumns(data.getKNIMETableSpec(), Arrays.asList(includeColumns));

        final ConfigureExecutionMonitor exec = new ConfigureExecutionMonitor(session);
        try {
            m_pmmlObject = createPMMLPortObject(exec, session, data, externalToKnime);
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
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec)
        throws CanceledExecutionException, Exception {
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

        final PMMLPortObject pmmlPortObject = createPMMLPortObject(exec, session, data, externalToKnime);
        final DBDataObject newData = createDBDataObject(exec, session, data, pmmlPortObject, externalToKnime);

        return new PortObject[]{new DBDataPortObject(dbSpec, newData), pmmlPortObject};
    }

    @Override
    protected void resetInternal() {
        m_pmmlObject = null;
        m_dataSpec = null;
    }

    private PMMLPortObject createPMMLPortObject(final ExecutionMonitor exec, final DBSession session,
        final DBDataObject data, final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws InvalidSettingsException, CanceledExecutionException, IOException {

        try {
            final DataTableSpec dataTableSpec = data.getKNIMETableSpec();
            final String[] includeCols = m_settings.getFilterConfiguration().applyTo(dataTableSpec).getIncludes();
            if (m_settings.getFilterConfiguration().applyTo(dataTableSpec).getIncludes().length == 0) {
                setWarningMessage("No binning columns selected. Return input query.");
            }
            final Map<String, Pair<Double, Double>> maxAndMin = includeCols.length == 0 ? new HashMap<>() : session
                .getAgent(DBBinner.class).createBinnerMaxMinMap(exec, data.getQuery(), includeCols, externalToKnime);

            final PMMLPreprocDiscretize pMMLPrepocDiscretize =
                AutoBinnerUtility.createPMMLPrepocDiscretize(m_settings, exec, maxAndMin, includeCols);

            return AutoBinnerUtility.translate(pMMLPrepocDiscretize, dataTableSpec);
        } catch (SQLException e) {
            throw new InvalidSettingsException(
                "Could not retrieve boundaries from database. Exception: " + e.getMessage(), e);
        }
    }

    @Override
    protected String[] getIncludeColumns(final DataTableSpec dataTableSpec, final PMMLPortObject pmmlPortObject)
        throws InvalidSettingsException {
        return m_settings.getFilterConfiguration().applyTo(dataTableSpec).getIncludes();
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_settings.saveSettings(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        final AutoBinnerLearnSettings s = new AutoBinnerLearnSettings();
        s.loadSettings(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_settings.loadSettings(settings);
    }

}
