/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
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
import org.knime.database.agent.ddl.DefaultDBCreateTableTypeMapping;
import org.knime.database.agent.ddl.impl.DefaultDBStructureManipulator;
import org.knime.database.agent.joiner.DBJoiner;
import org.knime.database.agent.joiner.impl.DefaultDBJoiner;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.metadata.impl.DefaultDBMetadata;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataProvider;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.agent.operation.DBSetOperation;
import org.knime.database.agent.operation.impl.DefaultDBSetOperation;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.impl.DefaultDBReader;
import org.knime.database.agent.reader.parametrized.ParametrizedReader;
import org.knime.database.agent.reader.parametrized.impl.DefaultParametrizedReader;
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
        putCreator(DBMetadataProvider.class, parameters -> {
            final DBSession session = parameters.getSession();
            return new DefaultDBMetadataProvider(
                executionMonitor -> new DefaultDBMetadata(executionMonitor, session.getAgent(DBMetadataReader.class)));
        });
        putCreator(DBMetadataReader.class, parameters -> {
            final DBSession session = parameters.getSession();
            return new DefaultDBMetadataReader(session.getConnectionProvider(), session.getDialect());
        });
        putCreator(ParametrizedReader.class, parameters -> new DefaultParametrizedReader(parameters.getSession()));
        putCreator(DBReader.class, parameters -> {
            final DBSession session = parameters.getSession();
            return new DefaultDBReader(session.getConnectionProvider(), session.getAttributeValues());
        });
        putCreator(DBSorter.class, parameters -> new DefaultDBSorter(parameters.getSession()));
        putAttributes(DBSampling.class, DefaultDBSampling.ATTRIBUTES);
        putCreator(DBSampling.class, parameters -> new DefaultDBSampling(parameters.getSession()));
        putCreator(DBStructureManipulator.class, parameters -> {
            final DBSession session = parameters.getSession();
            return new DefaultDBStructureManipulator(session.getAttributeValues(), session.getConnectionProvider(),
                session.getDialect(), new DefaultDBCreateTableTypeMapping());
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
