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
package org.knime.database.extension.h2.node.io.load;

import java.util.List;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.model.DBTable;
import org.knime.database.node.component.format.file.SettingsModelCsvFileFormat;
import org.knime.database.node.io.load.DBLoaderNode2;
import org.knime.database.node.io.load.DBLoaderNode2Factory;
import org.knime.database.node.io.load.DBLoaderParameters;
import org.knime.database.node.io.load.ExecutionParameters;
import org.knime.database.node.io.load.impl.unconnected.UnconnectedCsvLoaderNode2;
import org.knime.database.node.io.load.impl.unconnected.UnconnectedCsvLoaderNodeComponents2;
import org.knime.database.node.io.load.impl.unconnected.UnconnectedCsvLoaderNodeSettings2;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;

/**
 * Implementation of the loader node for the H2 database.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class H2LoaderNode2 extends UnconnectedCsvLoaderNode2
    implements DBLoaderNode2Factory<UnconnectedCsvLoaderNodeComponents2, UnconnectedCsvLoaderNodeSettings2> {

    @Override
    public DBLoaderNode2<UnconnectedCsvLoaderNodeComponents2, UnconnectedCsvLoaderNodeSettings2> get() {
        return new H2LoaderNode2();
    }

    private static SettingsModelCsvFileFormat setDefaults(final SettingsModelCsvFileFormat settingsModel) {
        settingsModel.getFileWriterSettings().setWriteColumnHeader(true);
        return settingsModel;
    }

    @Override
    public DBDataPortObjectSpec configureModel(final PortObjectSpec[] inSpecs, final List<SettingsModel> settingsModels,
        final UnconnectedCsvLoaderNodeSettings2 customSettings) throws InvalidSettingsException {
        final DBPortObject dbPortObject = getDBSpec(inSpecs);
        validateColumns(false, createModelConfigurationExecutionMonitor(dbPortObject.getDBSession()),
            getDataSpec(inSpecs), dbPortObject, customSettings.getTableNameModel().toDBTable());
        return super.configureModel(inSpecs, settingsModels, customSettings);
    }

    @Override
    public UnconnectedCsvLoaderNodeComponents2 createCustomDialogComponents(final DialogDelegate dialogDelegate) {
        return new UnconnectedCsvLoaderNodeComponents2(dialogDelegate) {
            @Override
            protected SettingsModelCsvFileFormat createFileFormatModel() {
                return setDefaults(super.createFileFormatModel());
            }
        };
    }

    @Override
    public UnconnectedCsvLoaderNodeSettings2 createCustomModelSettings(final ModelDelegate modelDelegate) {
        return new UnconnectedCsvLoaderNodeSettings2(modelDelegate) {
            @Override
            protected SettingsModelCsvFileFormat createFileFormatModel() {
                return setDefaults(super.createFileFormatModel());
            }
        };
    }

    @Override
    public DBTable load(final ExecutionParameters<UnconnectedCsvLoaderNodeSettings2> parameters) throws Exception {
        validateColumns(false, parameters.getExecutionMonitor(), parameters.getRowInput().getDataTableSpec(),
            parameters.getDBPortObject(), parameters.getCustomSettings().getTableNameModel().toDBTable());
        return super.load(parameters);
    }

    @Override
    public Class<? extends DBLoaderParameters> getParametersClass() {
        return H2LoaderNodeParameters.class;
    }

}
