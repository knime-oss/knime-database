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
 *   Oct 23, 2025 (Paul Baernreuther): created
 */
package org.knime.database.extension.mysql.node.io.load;

import java.util.function.Supplier;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.agent.loader.DBLoaderMode;
import org.knime.database.node.io.load.impl.fs.ConnectedLoaderParametersBase;
import org.knime.database.node.io.load.impl.fs.ConnectedLoaderParametersWithEnabledField;
import org.knime.database.node.io.load.parameters.CSVFormatSettings;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.migration.LoadDefaultsForAbsentFields;
import org.knime.node.parameters.persistence.NodeParametersPersistor;
import org.knime.node.parameters.persistence.Persistor;
import org.knime.node.parameters.updates.EffectPredicate;
import org.knime.node.parameters.updates.EffectPredicateProvider;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.choices.Label;

/**
 * Web UI parameters for the MySQL Loader node.
 *
 * @author Paul Baernreuther
 */
@SuppressWarnings("restriction")
@LoadDefaultsForAbsentFields
@Modification(MySQLLoaderNodeParameters.TargetFolderModifier.class)
class MySQLLoaderNodeParameters extends ConnectedLoaderParametersWithEnabledField {

    /**
     * Loader modes supported by MySQL.
     */
    enum LoaderMode {
            /**
             * Memory stream mode. See {@link DBLoaderMode#MEMORY_STREAM}.
             */
            @Label(value = "Memory stream", description = "Load the data by streaming from memory.")
            MEMORY_STREAM,
            /**
             * Local file mode. See {@link DBLoaderMode#LOCAL_TEMPORARY_FILE}.
             */
            @Label(value = "Local file", description = "Load the file from the KNIME server/machine.")
            LOCAL_TEMPORARY_FILE,
            /**
             * Remote file mode. See {@link DBLoaderMode#REMOTE_TEMPORARY_FILE}.
             */
            @Label(value = "Remote file", description = "Load the file from the database server/machine.")
            REMOTE_TEMPORARY_FILE
    }

    @Widget(title = "Loader Mode", description = "The method for loading data into MySQL.")
    @Persistor(LoaderModePersistor.class)
    @ValueReference(LoaderModeRef.class)
    @Layout(BeforeTargetFolder.class)
    LoaderMode m_loaderMode = LoaderMode.MEMORY_STREAM;

    static final class TargetFolderEnablePredicate implements EffectPredicateProvider {

        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.getEnum(LoaderModeRef.class).isOneOf(LoaderMode.REMOTE_TEMPORARY_FILE);
        }
    }

    static final class TargetFolderEnableStateProvider implements StateProvider<Boolean> {

        private Supplier<LoaderMode> m_loaderModeSupplier;

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            m_loaderModeSupplier = initializer.computeFromValueSupplier(LoaderModeRef.class);
        }

        @Override
        public Boolean computeState(final NodeParametersInput parametersInput) {
            return m_loaderModeSupplier.get() == LoaderMode.REMOTE_TEMPORARY_FILE;
        }

    }

    static final class TargetFolderModifier extends ConnectedLoaderParametersBase.TargetFolderModifier {

        @Override
        protected Class<? extends EffectPredicateProvider> getEnableTargetFolderClass() {
            return TargetFolderEnablePredicate.class;
        }

        @Override
        protected Class<? extends StateProvider<Boolean>> getEnableTargetFolderStateProviderClass() {
            return TargetFolderEnableStateProvider.class;
        }
    }

    static final class LoaderModeRef implements ParameterReference<LoaderMode> {
    }

    static final class LoaderModeIsRemoteFile implements EffectPredicateProvider {

        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.getEnum(LoaderModeRef.class).isOneOf(LoaderMode.REMOTE_TEMPORARY_FILE);
        }
    }

    static final class LoaderModePersistor implements NodeParametersPersistor<LoaderMode> {

        static final String LOADER_MODE_CONFIG_KEY = "loaderMode";

        @Override
        public LoaderMode load(final NodeSettingsRO settings) throws InvalidSettingsException {
            String modeStr = settings.getString(LOADER_MODE_CONFIG_KEY, DBLoaderMode.MEMORY_STREAM.getId());
            if (DBLoaderMode.MEMORY_STREAM.getId().equals(modeStr)) {
                return LoaderMode.MEMORY_STREAM;
            } else if (DBLoaderMode.REMOTE_TEMPORARY_FILE.getId().equals(modeStr)) {
                return LoaderMode.REMOTE_TEMPORARY_FILE;
            } else if (DBLoaderMode.LOCAL_TEMPORARY_FILE.getId().equals(modeStr)) {
                return LoaderMode.LOCAL_TEMPORARY_FILE;
            } else {
                throw new InvalidSettingsException(String.format("Unknown loader mode '%s'. Possible values: %s",
                    modeStr, DBLoaderMode.MEMORY_STREAM.getId() + ", " + DBLoaderMode.LOCAL_TEMPORARY_FILE.getId()
                        + ", " + DBLoaderMode.REMOTE_TEMPORARY_FILE.getId()));
            }
        }

        @Override
        public void save(final LoaderMode param, final NodeSettingsWO settings) {
            settings.addString(LOADER_MODE_CONFIG_KEY, toLegacyString(param));

        }

        private static String toLegacyString(final LoaderMode param) {
            switch (param) {
                case MEMORY_STREAM:
                    return DBLoaderMode.MEMORY_STREAM.getId();
                case REMOTE_TEMPORARY_FILE:
                    return DBLoaderMode.REMOTE_TEMPORARY_FILE.getId();
                case LOCAL_TEMPORARY_FILE:
                    return DBLoaderMode.LOCAL_TEMPORARY_FILE.getId();
                default:
                    throw new IllegalStateException("Unknown loader mode: " + param);
            }
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{{LOADER_MODE_CONFIG_KEY}};
        }

    }

    @Layout(AfterTargetFolder.class)
    CSVFormatSettings m_fileFormat = new CSVFormatSettings("\\N");

}
