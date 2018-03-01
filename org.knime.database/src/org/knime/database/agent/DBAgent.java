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
 *   Sep 21, 2017 (Tobias): created
 */
package org.knime.database.agent;

import org.knime.database.agent.metadata.DBMetaDataReader;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.structuremanipulator.DBStructureManipulator;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.function.aggregation.DBAggregationFunctionSet;

/**
 * Interface that bundles methods to work with a DB such as reading and writing data.
 *
 * @author Tobias Koetter, KNIME
 */
public interface DBAgent extends DBAgentID {
    /**
     * @return the {@link DBMetaDataReader} that provides methods to retrieve database and query meta data from the DB
     */
    DBMetaDataReader getDBMetaDataReader();

    /**
     * @return the {@link DBMetadataProvider} that provides meta data information for table creator node
     */
    DBMetadataProvider getDBMetadataProvider();

    /**
     * @return the {@link DBReader} that provides methods to execute queries and to read the result from the database
     */
    DBReader getDBReader();

    /**
     * @return the {@link DBStructureManipulator} that provides methods to execute DDL statements e.g . create or drop
     *         tables
     */
    DBStructureManipulator getDBStructureManipulator();

    /**
     * @return the {@link DBWriter} that provides methods to insert, update and delete data in the DB
     */
    DBWriter getDBWriter();

    /**
     * @return the {@link DBSQLDialect} that provides low-level methods for creating SQL statements and fragments e.g. a
     *         select statement or delimiting identifiers.
     */
    DBSQLDialect getDialect();

    /**
     * @return the {@link DBSQLDialectParameters} that contains the session-specific parameters for the
     *         {@link #getDialect() dialect used}.
     */
    DBSQLDialectParameters getDialectParameters();

    /**
     * @return the {@link DBAggregationFunctionSet} for the database.
     */
    DBAggregationFunctionSet getAggregationFunctions();

    /**
     * Gets the settings {@linkplain Attribute attribute} {@linkplain AttributeValueRepository values}.
     *
     * @return a {@linkplain AttributeValueRepository repository} of {@linkplain Attribute attribute} values.
     */
    AttributeValueRepository getAttributeValues();
}
