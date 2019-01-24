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

package org.knime.database.agent.impl;

import org.knime.database.agent.AbstractDBAgentFactory;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.binning.DBBinner;
import org.knime.database.agent.binning.impl.CaseSupportedDBBinner;
import org.knime.database.agent.binning.impl.DefaultDBBinner;
import org.knime.database.agent.columnfilter.DBColumnFilter;
import org.knime.database.agent.columnfilter.impl.DefaultDBColumnFilter;
import org.knime.database.agent.columnrename.DBColumnRename;
import org.knime.database.agent.columnrename.impl.DefaultDBColumnRename;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.impl.DefaultDBStructureManipulator;
import org.knime.database.agent.joiner.DBJoiner;
import org.knime.database.agent.joiner.impl.DefaultDBJoiner;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.agent.operation.DBSetOperation;
import org.knime.database.agent.operation.impl.DefaultDBSetOperation;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.impl.DefaultDBReader;
import org.knime.database.agent.rowfilter.DBRowFilter;
import org.knime.database.agent.rowfilter.impl.DefaultDBRowFilter;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.agent.sorter.DBSorter;
import org.knime.database.agent.sorter.impl.DefaultDBSorter;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.impl.DefaultDBWriter;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.session.DBSession;

/**
 * Default {@link DBAgentFactory} implementation that can produce the default implementation of several agent
 * interfaces.
 *
 * @author Noemi Balassa
 */
public class DefaultDBAgentFactory extends AbstractDBAgentFactory {
    /**
     * Constructs a {@link DefaultDBAgentFactory}.
     */
    public DefaultDBAgentFactory() {
        putCreator(DBJoiner.class, parameters -> new DefaultDBJoiner(parameters.getSession()));
        putCreator(DBMetadataReader.class, parameters -> {
            final DBSession session = parameters.getSession();
            return new DefaultDBMetadataReader(session.getConnectionProvider(), session.getDialect());
        });
        putCreator(DBReader.class, parameters -> {
            final DBSession session = parameters.getSession();
            return new DefaultDBReader(session.getConnectionProvider(), session.getDialect());
        });
        putCreator(DBSorter.class, parameters -> new DefaultDBSorter(parameters.getSession()));
        putAttributes(DBSampling.class, DefaultDBSampling.ATTRIBUTES);
        putCreator(DBSampling.class, parameters -> new DefaultDBSampling(parameters.getSession()));
        putCreator(DBStructureManipulator.class, parameters -> {
            final DBSession session = parameters.getSession();
            return new DefaultDBStructureManipulator(session.getAttributeValues(), session.getConnectionProvider(),
                session.getDialect());
        });
        putAttributes(DBWriter.class, DefaultDBWriter.ATTRIBUTES);
        putCreator(DBWriter.class, parameters -> {
            final DBSession session = parameters.getSession();
            return new DefaultDBWriter(session.getConnectionProvider(), session.getAttributeValues(),
                session.getDialect());
        });
        putCreator(DBColumnFilter.class, parameters -> new DefaultDBColumnFilter(parameters.getSession()));
        putCreator(DBRowFilter.class, parameters -> new DefaultDBRowFilter(parameters.getSession()));
        putCreator(DBBinner.class, parameters -> {
            final DBSession session = parameters.getSession();
            return session.getAttributeValues().get(SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_EXPRESSION_CASE)
                ? new CaseSupportedDBBinner(session) : new DefaultDBBinner(session);
        });
        putCreator(DBColumnRename.class, parameters -> new DefaultDBColumnRename(parameters.getSession()));
        putCreator(DBSetOperation.class, parameters -> new DefaultDBSetOperation(parameters.getSession()));
    }
}
