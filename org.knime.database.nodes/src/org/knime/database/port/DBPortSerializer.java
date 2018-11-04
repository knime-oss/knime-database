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
 *   Oct 17, 2018 (viktor): created
 */
package org.knime.database.port;

import java.io.IOException;
import java.sql.SQLType;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;

import org.knime.core.data.util.NonClosableInputStream;
import org.knime.core.data.util.NonClosableOutputStream;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.ModelContent;
import org.knime.core.node.ModelContentRO;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.port.PortObjectSpecZipInputStream;
import org.knime.core.node.port.PortObjectSpecZipOutputStream;
import org.knime.database.DBType;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * A database port data serializer for {@link DBSessionPortObjectSpec} objects.
 *
 * @author Tobias Koetter, KNIME
 * @noreference This class is not intended to be referenced by clients.
 */
public final class DBPortSerializer {

    private static final String ZIP_DB_SESSION = "DBSessionInfo";

    private static final String ZIP_DATA_TYPE_MAPPING = "DataTypeMapping";

    private static final String CONFIG_KNIME_TO_EXTERNAL_TYPE_MAPPING = "knime_to_external_type_mapping";

    private static final String CONFIG_EXTERNAL_TO_KNIME_TYPE_MAPPING = "external_to_knime_type_mapping";

    /**
     * Functional interface to get database port object by applying a session model and input/output data type mapping
     * configurations.
     *
     * @param <R> the type of the result of the function
     * @author Viktor Buria
     */
    @FunctionalInterface
    public interface DBPortTriFunction<R> {

        /**
         * Applies this function to the given arguments.
         *
         * @param model the {@link ModelContentRO} object
         * @param knimeToExternal configuration that contains the KNIME to external data type mapping rules
         * @param externalToKnime configuration that contains the external to KNIME data type mapping rules
         * @return the function result
         * @throws IOException if cannot create a database port
         */
        R apply(ModelContentRO model, DataTypeMappingConfiguration<SQLType> knimeToExternal,
            DataTypeMappingConfiguration<SQLType> externalToKnime) throws IOException;
    }

    /**
     * Loads database port object from archive.
     *
     * @param <P> type of the database port object
     * @param in the data archive input stream
     * @param portFunction a function to create the database port object
     * @return the restored database port object
     * @throws IOException if cannot restore a database port from archive
     */
    @SuppressWarnings("resource")
    public static <P> P loadPortObject(final PortObjectSpecZipInputStream in, final DBPortTriFunction<P> portFunction)
        throws IOException {
        ModelContentRO model = null;
        DataTypeMappingConfiguration<SQLType> knimeToExternal = null;
        DataTypeMappingConfiguration<SQLType> externalToKnime = null;

        ZipEntry ze;
        while ((ze = in.getNextEntry()) != null) {
            if (ze.getName().equals(ZIP_DB_SESSION)) {
                model = ModelContent.loadFromXML(new NonClosableInputStream.Zip(in));

            } else if (ze.getName().equals(ZIP_DATA_TYPE_MAPPING)) {

                final NodeSettingsRO typeMappingSettings = NodeSettings.loadFromXML(new NonClosableInputStream.Zip(in));

                knimeToExternal =
                    loadTypeMappingConfig(typeMappingSettings, createKnimeToExternalSettingsDataTypeMapping());

                externalToKnime =
                    loadTypeMappingConfig(typeMappingSettings, createExternalToKnimeSettingsDataTypeMapping());
            } else {
                throw new IOException(
                    String.format("Key \"%s\" does not match expected zip entry names", ze.getName()));
            }
        }
        return portFunction.apply(model, knimeToExternal, externalToKnime);
    }

    private static DataTypeMappingConfiguration<SQLType> loadTypeMappingConfig(final NodeSettingsRO settings,
        final SettingsModelDatabaseDataTypeMapping typeMappingModel) throws IOException {
        try {
            typeMappingModel.loadSettingsFrom(settings);
        } catch (InvalidSettingsException e) {
            throw new IOException(e);
        }
        return typeMappingModel.getDataTypeMappingConfiguration();
    }

    /**
     * Saves database port object to archive.
     *
     * @param <P> type of the database port object
     * @param portObject the sub-type of the {@link DBPortObject}
     * @param out the data archive output stream
     * @param modelConsumer the session model consumer
     * @throws IOException if cannot save a database port to archive
     */
    @SuppressWarnings("resource")
    public static <P extends DBPortObject> void savePortObject(final P portObject,
        final PortObjectSpecZipOutputStream out, final Consumer<ModelContent> modelConsumer) throws IOException {

        // DBSession
        final ModelContent model = new ModelContent("DBSession");

        modelConsumer.accept(model);

        out.putNextEntry(new ZipEntry(ZIP_DB_SESSION));
        model.saveToXML(new NonClosableOutputStream.Zip(out));

        // Type Mapping
        final NodeSettings mappingSettings = new NodeSettings(ZIP_DATA_TYPE_MAPPING);

        final SettingsModelDatabaseDataTypeMapping knimeToExternalModel =
            createKnimeToExternalSettingsDataTypeMapping();
        knimeToExternalModel.setDataTypeMappingConfiguration(portObject.getKnimeToExternalTypeMapping());
        final DBType dbType = portObject.getDBSession().getDBType();
        knimeToExternalModel.setDBType(dbType);
        knimeToExternalModel.saveSettingsTo(mappingSettings);

        final SettingsModelDatabaseDataTypeMapping externalToKnimeModel =
            createExternalToKnimeSettingsDataTypeMapping();
        externalToKnimeModel.setDataTypeMappingConfiguration(portObject.getExternalToKnimeTypeMapping());
        externalToKnimeModel.setDBType(dbType);
        externalToKnimeModel.saveSettingsTo(mappingSettings);

        out.putNextEntry(new ZipEntry(ZIP_DATA_TYPE_MAPPING));
        mappingSettings.saveToXML(new NonClosableOutputStream.Zip(out));
    }

    /**
     * Create data type mapping for KNIME to external settings.
     *
     * @return the {@link SettingsModelDatabaseDataTypeMapping} object
     */
    private static SettingsModelDatabaseDataTypeMapping createKnimeToExternalSettingsDataTypeMapping() {
        return new SettingsModelDatabaseDataTypeMapping(CONFIG_KNIME_TO_EXTERNAL_TYPE_MAPPING,
            DataTypeMappingDirection.KNIME_TO_EXTERNAL);
    }

    /**
     * Create data type mapping for external to KNIME settings.
     *
     * @return the {@link SettingsModelDatabaseDataTypeMapping} object
     */
    private static SettingsModelDatabaseDataTypeMapping createExternalToKnimeSettingsDataTypeMapping() {
        return new SettingsModelDatabaseDataTypeMapping(CONFIG_EXTERNAL_TO_KNIME_TYPE_MAPPING,
            DataTypeMappingDirection.EXTERNAL_TO_KNIME);
    }

    private DBPortSerializer() {
        throw new UnsupportedOperationException();
    }

}
