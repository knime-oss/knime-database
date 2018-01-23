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
 *   17.04.2017 (koetter): created
 */
package org.knime.database.datatype.converter.registry;

import java.sql.SQLType;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.database.DBTableSpec;
import org.knime.database.agent.metadata.model.DBColumnContainer;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;

/**
 *
 * @noextend Pending API.
 * @noimplement Pending API.
 * @author Tobias Koetter, KNIME.com
 */
public interface DBTypeConverterRegistry {

    /**
     * @param factories the {@link KNIME2DBTypeConverterFactory} to add to the registry
     */
    void add(KNIME2DBTypeConverterFactory... factories);

    /**
     * @param factories the {@link DB2KNIMETypeConverterFactory} to add to the registry
     */
    void add(DB2KNIMETypeConverterFactory... factories);

    /**
     * Returns all converters that are compatible with the given {@link SQLType} and that are not deprecated.
     *
     * @param type the {@link SQLType} to get the converter for
     * @return the {@link DB2KNIMETypeConverterFactory} array of supported types
     */
    DB2KNIMETypeConverterFactory[] getConverters(SQLType type);

    /**
     * @param type the {@link SQLType} to get the converter for
     * @return the {@link DB2KNIMETypeConverterFactory} array of supported types
     */
    DB2KNIMETypeConverterFactory getDB2KnimeDefaultConverter(SQLType type);

    /**
     * @param dbTableSpec the {@link DBColumnContainer} to get the converter for
     * @return the {@link DB2KNIMETypeConverterFactory} array for the given {@link DataTableSpec}
     */
    DB2KNIMETypeConverterFactory[] getConverters(DBTableSpec dbTableSpec);

    /**
     * @param knimeType the KNIME {@link DataType} to get the converter for
     * @return the {@link KNIME2DBTypeConverterFactory} array of supported types
     */
    KNIME2DBTypeConverterFactory getKnime2DBDefaultConverter(DataType knimeType);

    /**
     * Returns all converters that are compatible with the given {@link DataType} and that are not deprecated.
     *
     * @param knimeType the KNIME {@link DataType} to get the converter for
     * @return the {@link KNIME2DBTypeConverterFactory} array of supported types
     */
    KNIME2DBTypeConverterFactory[] getConverters(DataType knimeType);

    /**
     * @param dataTableSpec {@link DataTableSpec} to get the converter for
     * @return {@link KNIME2DBTypeConverterFactory} array for the given {@link DataTableSpec}
     */
    KNIME2DBTypeConverterFactory[] getConverters(DataTableSpec dataTableSpec);

    /**
     * @return all the supported sql types based on converter factories
     */
    List<SQLType> getSqlTypes();

    /**
     * @return all the supported sql types based on converter factories
     */
    Map<DataType, List<SQLType>> getSqlTypesMap();

    /**
     * @return all the supported knime types based on converter factories
     */
    List<DataType> getKnimeTypes();

    /**
     * @param id the unique ID of the {@link KNIME2DBTypeConverterFactory} to retrieve
     * @return the {@link KNIME2DBTypeConverterFactory} with the given ID
     * @throws IllegalStateException if no factory was found
     */
    Optional<KNIME2DBTypeConverterFactory> getKNIME2DBConverter(String id);

    /**
     * @param id the unique ID of the {@link DB2KNIMETypeConverterFactory} to retrieve
     * @return the {@link DB2KNIMETypeConverterFactory} with the given ID
     * @throws IllegalStateException if no factory was found
     */
    Optional<DB2KNIMETypeConverterFactory> getDB2KNIMEConverter(String id);

    /**
     * @param spec of datatable
     * @return the {@link List} of {@link DataType}s the user can choose from
     */
    List<DataType> getKNIMETypeList(DataTableSpec spec);

    /**
     * @return @{Map<SQLType, DataType>} for every supported @{SQLType} with a default @{DataType}
     */
    Map<SQLType, DataType> getSQLTypesMapWithDefaultDataTypes();

    /**
     * @param sqlTypes array of {@link SQLType}
     * @return available converters that fits all given {@link SQLType}
     */
    List<DB2KNIMETypeConverterFactory> getAvailableConverterFactories(SQLType[] sqlTypes);

    /**
     * @param dataTypes array of {@link DataType}
     * @return available converters that fits all given {@link DataType}
     */
    List<KNIME2DBTypeConverterFactory> getAvailableConverterFactories(DataType[] dataTypes);

}
