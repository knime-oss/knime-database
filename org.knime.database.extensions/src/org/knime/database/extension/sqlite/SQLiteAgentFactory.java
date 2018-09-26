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

package org.knime.database.extension.sqlite;

import org.knime.database.agent.AbstractDBAgentFactory;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.operation.DBSetOperation;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.impl.DefaultDBWriter;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.extension.sqlite.agent.metadata.SQLiteDBMetadataReader;
import org.knime.database.extension.sqlite.agent.operation.SQLiteDBSetOperation;
import org.knime.database.extension.sqlite.agent.sampling.SQLiteDBSampling;
import org.knime.database.extension.sqlite.agent.writer.SQLiteDBWriter;
import org.knime.database.session.DBSession;

/**
 * {@linkplain DBAgentFactory Agent factory} for the SQLite database.
 *
 * @author Noemi Balassa
 */
public class SQLiteAgentFactory extends AbstractDBAgentFactory {

    private static final AttributeCollection SAMPLING_ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder(DefaultDBSampling.ATTRIBUTES);
        builder.add(Accessibility.READ_ONLY, DefaultDBSampling.ATTRIBUTE_CAPABILITY_RANDOM, true);
        SAMPLING_ATTRIBUTES = builder.build();
    }

    /**
     * Constructs a {@link SQLiteAgentFactory}.
     */
    public SQLiteAgentFactory() {
        putAttributes(DBSampling.class, SAMPLING_ATTRIBUTES);
        putCreator(DBSampling.class, parameters -> new SQLiteDBSampling(parameters.getSession()));
        putCreator(DBSetOperation.class, parameters -> new SQLiteDBSetOperation(parameters.getSession()));
        putCreator(DBMetadataReader.class, parameters -> {
            final DBSession session = parameters.getSession();
            return new SQLiteDBMetadataReader(session.getConnectionProvider(), session.getDialect());
        });
        putAttributes(DBWriter.class, DefaultDBWriter.ATTRIBUTES);
        putCreator(DBWriter.class, parameters -> new SQLiteDBWriter(parameters.getSession()));
    }
}
