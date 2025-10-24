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
package org.knime.database.extension.mysql.node.io.load;

import static java.util.Arrays.asList;
import static java.util.Collections.unmodifiableSet;
import static org.knime.database.agent.loader.DBLoaderMode.LOCAL_TEMPORARY_FILE;
import static org.knime.database.agent.loader.DBLoaderMode.MEMORY_STREAM;
import static org.knime.database.agent.loader.DBLoaderMode.REMOTE_TEMPORARY_FILE;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.agent.loader.DBLoaderMode;
import org.knime.database.model.DBTable;
import org.knime.database.node.component.format.file.SettingsModelCsvFileFormat;
import org.knime.database.node.io.load.DBLoaderNode2;
import org.knime.database.node.io.load.DBLoaderNode2Factory;
import org.knime.database.node.io.load.DBLoaderParameters;
import org.knime.database.node.io.load.ExecutionParameters;
import org.knime.database.node.io.load.impl.fs.ConnectableCsvLoaderNode2;
import org.knime.database.node.io.load.impl.fs.ConnectableCsvLoaderNodeComponents2;
import org.knime.database.node.io.load.impl.fs.ConnectableCsvLoaderNodeSettings2;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;

/**
 * Implementation of the loader node for the MySQL database.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class MySQLLoaderNode2 extends ConnectableCsvLoaderNode2
    implements DBLoaderNode2Factory<ConnectableCsvLoaderNodeComponents2, ConnectableCsvLoaderNodeSettings2> {
    private static final Set<DBLoaderMode> MODES =
        unmodifiableSet(new LinkedHashSet<>(asList(MEMORY_STREAM, LOCAL_TEMPORARY_FILE, REMOTE_TEMPORARY_FILE)));

    private static SettingsModelCsvFileFormat setDefaults(final SettingsModelCsvFileFormat settingsModel) {
        settingsModel.getFileWriterSettings().setMissValuePattern("\\N");
        return settingsModel;
    }

    @Override
    public DBLoaderNode2<ConnectableCsvLoaderNodeComponents2, ConnectableCsvLoaderNodeSettings2> get() {
        return new MySQLLoaderNode2();
    }

    /**
     * Constructs a {@link MySQLLoaderNode2} object.
     */
    public MySQLLoaderNode2() {
        super(MODES);
    }

    @Override
    public DBDataPortObjectSpec configureModel(final PortObjectSpec[] inSpecs,
        final List<SettingsModel> settingsModels, final ConnectableCsvLoaderNodeSettings2 customSettings)
        throws InvalidSettingsException {
        final DBPortObject dbPortObject = getDBSpec(inSpecs);
        validateColumns(false, createModelConfigurationExecutionMonitor(dbPortObject.getDBSession()),
            getDataSpec(inSpecs), dbPortObject, customSettings.getTableNameModel().toDBTable());
        return super.configureModel(inSpecs, settingsModels, customSettings);
    }

    @Override
    public ConnectableCsvLoaderNodeComponents2 createCustomDialogComponents(final DialogDelegate dialogDelegate) {
        return new ConnectableCsvLoaderNodeComponents2(dialogDelegate, getModes()) {
            @Override
            protected SettingsModelCsvFileFormat createFileFormatModel() {
                return setDefaults(super.createFileFormatModel());
            }
        };
    }

    @Override
    public ConnectableCsvLoaderNodeSettings2 createCustomModelSettings(final ModelDelegate modelDelegate) {
        return new ConnectableCsvLoaderNodeSettings2(modelDelegate) {
            @Override
            protected SettingsModelCsvFileFormat createFileFormatModel() {
                return setDefaults(super.createFileFormatModel());
            }
        };
    }

    @Override
    public DBTable load(final ExecutionParameters<ConnectableCsvLoaderNodeSettings2> parameters)
        throws Exception {
        validateColumns(false, parameters.getExecutionMonitor(), parameters.getRowInput().getDataTableSpec(),
            parameters.getDBPortObject(), parameters.getCustomSettings().getTableNameModel().toDBTable());
        return super.load(parameters);
    }

    @Override
    public Class<? extends DBLoaderParameters> getParametersClass() {
        return MySQLLoaderNodeParameters.class;
    }
}
