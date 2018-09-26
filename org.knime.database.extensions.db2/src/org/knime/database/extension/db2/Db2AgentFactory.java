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

package org.knime.database.extension.db2;

import org.knime.database.agent.AbstractDBAgentFactory;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.impl.DefaultDBStructureManipulator;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.extension.db2.agent.ddl.Db2DBCreateTableTypeMapping;
import org.knime.database.extension.db2.agent.sampling.Db2DBSampling;
import org.knime.database.session.DBSession;

/**
 * {@linkplain DBAgentFactory Agent factory} for the IMB Db2 database.
 *
 * @author Mor Kalla
 */
public class Db2AgentFactory extends AbstractDBAgentFactory {

    private static final AttributeCollection SAMPLING_ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder(DefaultDBSampling.ATTRIBUTES);
        builder.add(Accessibility.READ_ONLY, DefaultDBSampling.ATTRIBUTE_CAPABILITY_RANDOM, true);
        builder.add(Accessibility.READ_ONLY, DefaultDBSampling.ATTRIBUTE_CAPABILITY_RANDOM_SEED, true);
        SAMPLING_ATTRIBUTES = builder.build();
    }

    /**
     * Constructor for class Db2AgentFactory.
     */
    public Db2AgentFactory() {
        putAttributes(DBSampling.class, SAMPLING_ATTRIBUTES);
        putCreator(DBSampling.class, parameters -> new Db2DBSampling(parameters.getSession()));
        putCreator(DBStructureManipulator.class, parameters -> {
            final DBSession session = parameters.getSession();
            return new DefaultDBStructureManipulator(session.getAttributeValues(), session.getConnectionProvider(),
                session.getDialect(), new Db2DBCreateTableTypeMapping());
        });
    }

}
