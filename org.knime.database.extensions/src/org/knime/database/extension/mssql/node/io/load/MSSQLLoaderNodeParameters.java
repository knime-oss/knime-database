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
package org.knime.database.extension.mssql.node.io.load;

import java.util.Optional;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.database.node.io.load.parameters.DBLoaderParametersBase;
import org.knime.node.parameters.Advanced;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.migration.LoadDefaultsForAbsentFields;
import org.knime.node.parameters.persistence.NodeParametersPersistor;
import org.knime.node.parameters.persistence.Persist;
import org.knime.node.parameters.persistence.Persistor;
import org.knime.node.parameters.widget.OptionalWidget;
import org.knime.node.parameters.widget.number.NumberInputWidget;
import org.knime.node.parameters.widget.number.NumberInputWidgetValidation.MinValidation.IsNonNegativeValidation;
import org.knime.node.parameters.widget.number.NumberInputWidgetValidation.MinValidation.IsPositiveIntegerValidation;

/**
 * Web UI parameters for the MS SQL Server Loader node.
 *
 * @author Paul Baernreuther
 */
@LoadDefaultsForAbsentFields
class MSSQLLoaderNodeParameters extends DBLoaderParametersBase {

    MSSQLLoaderParameters m_mssqlLoader = new MSSQLLoaderParameters();

    @LoadDefaultsForAbsentFields
    static final class MSSQLLoaderParameters implements NodeParameters {

        @Widget(title = "Check constraints", description = "Check constraints while data is being inserted.")
        @Persist(configKey = "checkConstraints")
        @Advanced
        boolean m_checkConstraints;

        @Widget(title = "Fire triggers",
            description = "Cause the server to fire the insert triggers for the rows being inserted into the database.")
        @Persist(configKey = "fireTriggers")
        @Advanced
        boolean m_fireTriggers;

        @Widget(title = "Keep identity values",
            description = "Preserve source identity values. False - identity values are assigned by the destination.")
        @Persist(configKey = "keepIdentity")
        @Advanced
        boolean m_keepIdentity;

        @Widget(title = "Keep nulls",
            description = "Preserve null values in the destination table regardless of the settings for default "
                + "values.")
        @Persist(configKey = "keepNulls")
        @Advanced
        boolean m_keepNulls;

        @Widget(title = "Use table lock",
            description = "Obtain a bulk update lock for the operation. Otherwise row locks are used.")
        @Persist(configKey = "tableLock")
        @Advanced
        boolean m_tableLock = true;

        //@Widget(title = "Allow encrypted value modifications",
        //    description = "Enables bulk copying of encrypted data between tables or databases, "
        //        + "without decrypting the data. "
        //        + "Note: This feature was not enabled in the old dialog due to potential column validation issues.")
        //@Advanced
        // NOT TESTED AND MIGHT NOT WORK BECAUSE OF COLUMN VALIDATION (see {@link MSSQLLoaderDialogComponent})
        @Persist(configKey = "allowEncryptedValueModifications")
        boolean m_allowEncryptedValueModifications;

        @Widget(title = "Batch Size",
            description = "Number of rows in each batch that is sent to the server. 0 indicates a single batch.")
        @NumberInputWidget(minValidation = IsNonNegativeValidation.class)
        @Persist(configKey = "batchSize")
        @Advanced
        int m_batchSize;

        @Widget(title = "Bulk Copy Timeout",
            description = "Number of seconds for the operation to complete before it times out. "
                + "If not set, the bulk copy will wait indefinitely.")
        @NumberInputWidget(minValidation = IsPositiveIntegerValidation.class)
        @Advanced
        @Persistor(PersistEmptyOptionalAsZeroPersistor.class)
        @OptionalWidget(defaultProvider = Provide60AsDefault.class)
        Optional<Integer> m_bulkCopyTimeout = Optional.of(60);

        static final class PersistEmptyOptionalAsZeroPersistor implements NodeParametersPersistor<Optional<Integer>> {

            private static final String BULK_COPY_TIMEOUT_CFG_KEY = "bulkCopyTimeout";

            @Override
            public Optional<Integer> load(final NodeSettingsRO settings) throws InvalidSettingsException {
                int value = settings.getInt(BULK_COPY_TIMEOUT_CFG_KEY, 0);
                if (value == 0) {
                    return Optional.empty();
                }
                return Optional.of(value);
            }

            @Override
            public void save(final Optional<Integer> param, final NodeSettingsWO settings) {
                settings.addInt(BULK_COPY_TIMEOUT_CFG_KEY, param.orElse(0));

            }

            @Override
            public String[][] getConfigPaths() {
                return new String[][]{{BULK_COPY_TIMEOUT_CFG_KEY}};
            }

        }

        static final class Provide60AsDefault implements OptionalWidget.DefaultValueProvider<Integer> {

            private static final int DEFAULT_BULK_COPY_TIMEOUT = 60;

            @Override
            public Integer computeState(final NodeParametersInput parametersInput)
                throws StateComputationFailureException {
                return DEFAULT_BULK_COPY_TIMEOUT;
            }

        }
    }

}
