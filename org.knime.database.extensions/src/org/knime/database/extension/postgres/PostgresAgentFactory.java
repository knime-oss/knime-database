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

package org.knime.database.extension.postgres;

import org.knime.database.agent.AbstractDBAgentFactory;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.impl.DefaultDBStructureManipulator;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.impl.DefaultDBWriter;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.extension.postgres.agent.ddl.PostgresDBCreateTableTypeMapping;
import org.knime.database.extension.postgres.agent.sampling.PostgresDBSampling;
import org.knime.database.session.DBSession;

/**
 * PostgreSQL database-specific {@link DBAgentFactory} implementation.
 *
 * @author Noemi Balassa
 */
public class PostgresAgentFactory extends AbstractDBAgentFactory {
    private static final AttributeCollection WRITER_ATTRIBUTES;

    private static final AttributeCollection SAMPLING_ATTRIBUTES;

    static {
        AttributeCollection.Builder builder = AttributeCollection.builder();
        builder.add(Accessibility.HIDDEN, DefaultDBWriter.ATTRIBUTE_COMMIT_EACH_IF_NOT_TO_FAIL_ON_ERROR, true);
        WRITER_ATTRIBUTES = builder.build();

        builder = AttributeCollection.builder(DefaultDBSampling.ATTRIBUTES);
        builder.add(Accessibility.READ_ONLY, DefaultDBSampling.ATTRIBUTE_CAPABILITY_RANDOM, true);
        SAMPLING_ATTRIBUTES = builder.build();
    }

    /**
     * Constructs a {@link PostgresAgentFactory}.
     */
    public PostgresAgentFactory() {
        putAttributes(DBSampling.class, SAMPLING_ATTRIBUTES);
        putCreator(DBSampling.class, parameters -> new PostgresDBSampling(parameters.getSession()));
        putAttributes(DBWriter.class, WRITER_ATTRIBUTES);
        putCreator(DBWriter.class, parameters -> {
            final DBSession session = parameters.getSession();
            return new DefaultDBWriter(session.getConnectionProvider(), session.getAttributeValues(),
                session.getDialect());
        });
        putCreator(DBStructureManipulator.class, parameters -> {
            final DBSession session = parameters.getSession();
            return new DefaultDBStructureManipulator(session.getAttributeValues(), session.getConnectionProvider(),
                session.getDialect(), new PostgresDBCreateTableTypeMapping());
        });
    }
}
