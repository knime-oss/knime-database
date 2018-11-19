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
 *   Jun 12, 2018 (Noemi_Balassa): created
 */
package org.knime.database.extension.oracle;

import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.LinkedHashMap;
import java.util.Map;

import org.knime.core.data.DataType;
import org.knime.core.data.def.BooleanCell;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.database.datatype.mapping.AbstractDBDataTypeMappingService;

/**
 * Database type mapping service.
 *
 * @author Noemi Balassa
 */
public final class OracleTypeMappingService extends AbstractDBDataTypeMappingService<OracleSource, OracleDestination> {

    private static final OracleTypeMappingService INSTANCE = new OracleTypeMappingService();

    /**
     * Gets the singleton {@link OracleTypeMappingService} instance.
     *
     * @return the only {@link OracleTypeMappingService} instance.
     */
    public static OracleTypeMappingService getInstance() {
        return INSTANCE;
    }

    private OracleTypeMappingService() {
        super(OracleSource.class, OracleDestination.class);

        // Default consumption paths
        final Map<DataType, SQLType> defaultConsumptionMap = new LinkedHashMap<>();
        defaultConsumptionMap.put(StringCell.TYPE, JDBCType.VARCHAR);
        defaultConsumptionMap.put(BooleanCell.TYPE, JDBCType.BIT);
        defaultConsumptionMap.put(IntCell.TYPE, JDBCType.INTEGER);
        defaultConsumptionMap.put(LongCell.TYPE, JDBCType.BIGINT);
        defaultConsumptionMap.put(DoubleCell.TYPE, JDBCType.DOUBLE);
        defaultConsumptionMap.put(LocalDateCellFactory.TYPE, JDBCType.DATE);
        defaultConsumptionMap.put(LocalTimeCellFactory.TYPE, JDBCType.TIME);
        defaultConsumptionMap.put(LocalDateTimeCellFactory.TYPE, JDBCType.TIMESTAMP);
        setDefaultConsumptionPathsFrom(defaultConsumptionMap);

        // Default production paths
        final Map<SQLType, DataType> defaultProductionMap = new LinkedHashMap<>();
        defaultProductionMap.put(JDBCType.VARCHAR, StringCell.TYPE);
        //        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.BOOLEAN, BooleanCell.TYPE);
        defaultProductionMap.put(JDBCType.BIT, BooleanCell.TYPE);
        //        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.INTEGER, IntCell.TYPE);
        //        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.DOUBLE, DoubleCell.TYPE);
        defaultProductionMap.put(JDBCType.NUMERIC, DoubleCell.TYPE);
        //        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.BIGINT, LongCell.TYPE);
        //        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.DECIMAL, DoubleCell.TYPE);
        defaultProductionMap.put(JDBCType.DATE, LocalDateCellFactory.TYPE);
        defaultProductionMap.put(JDBCType.TIME, LocalTimeCellFactory.TYPE);
        defaultProductionMap.put(JDBCType.TIMESTAMP, LocalDateTimeCellFactory.TYPE);
        setDefaultProductionPathsFrom(defaultProductionMap);

        addColumnType(JDBCType.BIT, "number(1)");
        addColumnType(JDBCType.DOUBLE, "double precision");
        addColumnType(JDBCType.TIME, "timestamp");
        addColumnType(JDBCType.BIGINT, "number(18)");
    }

}
