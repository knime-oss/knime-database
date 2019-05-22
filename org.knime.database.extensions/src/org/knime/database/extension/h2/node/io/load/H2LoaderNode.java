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
package org.knime.database.extension.h2.node.io.load;

import java.util.List;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.database.node.component.format.file.SettingsModelCsvFileFormat;
import org.knime.database.node.io.load.impl.UnconnectedCsvLoaderNode;
import org.knime.database.node.io.load.impl.UnconnectedCsvLoaderNodeComponents;
import org.knime.database.node.io.load.impl.UnconnectedCsvLoaderNodeSettings;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * Implementation of the loader node for the H2 database.
 *
 * @author Noemi Balassa
 */
public class H2LoaderNode extends UnconnectedCsvLoaderNode {
    private static SettingsModelCsvFileFormat setDefaults(final SettingsModelCsvFileFormat settingsModel) {
        settingsModel.getFileWriterSettings().setWriteColumnHeader(true);
        return settingsModel;
    }

    @Override
    protected DBDataPortObjectSpec configureModel(final PortObjectSpec[] inSpecs,
        final List<SettingsModel> settingsModels, final UnconnectedCsvLoaderNodeSettings customSettings)
        throws InvalidSettingsException {
        final DataTableSpec tableSpecification = (DataTableSpec)inSpecs[0];
        final DBSession session = ((DBSessionPortObjectSpec)inSpecs[1]).getDBSession();
        final SettingsModelDBMetadata tableNameModel = customSettings.getTableNameModel();
        validateColumns(createModelConfigurationExecutionMonitor(session), tableSpecification, session,
            tableNameModel.toDBTable());
        return super.configureModel(inSpecs, settingsModels, customSettings);
    }

    @Override
    protected UnconnectedCsvLoaderNodeComponents createCustomDialogComponents(final DialogDelegate dialogDelegate) {
        return new UnconnectedCsvLoaderNodeComponents(dialogDelegate) {
            @Override
            protected SettingsModelCsvFileFormat createFileFormatModel() {
                return setDefaults(super.createFileFormatModel());
            }
        };
    }

    @Override
    protected UnconnectedCsvLoaderNodeSettings createCustomModelSettings(final ModelDelegate modelDelegate) {
        return new UnconnectedCsvLoaderNodeSettings(modelDelegate) {
            @Override
            protected SettingsModelCsvFileFormat createFileFormatModel() {
                return setDefaults(super.createFileFormatModel());
            }
        };
    }

    @Override
    protected DBDataPortObject load(final ExecutionParameters<UnconnectedCsvLoaderNodeSettings> parameters)
        throws Exception {
        validateColumns(parameters.getExecutionContext(), parameters.getRowInput().getDataTableSpec(),
            parameters.getSessionPortObject().getDBSession(),
            parameters.getCustomSettings().getTableNameModel().toDBTable());
        return super.load(parameters);
    }
}
