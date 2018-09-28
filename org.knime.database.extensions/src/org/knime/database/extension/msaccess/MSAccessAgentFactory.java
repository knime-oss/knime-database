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

package org.knime.database.extension.msaccess;

import org.knime.database.agent.AbstractDBAgentFactory;
import org.knime.database.agent.binning.DBBinner;
import org.knime.database.agent.binning.impl.CaseSupportedDBBinner;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.extension.msaccess.agent.MSAccessDBMetadataReader;
import org.knime.database.extension.msaccess.agent.MSAccessDBSampling;

/**
 * Agent factory specific for Microsoft Access.
 *
 * @author Gal Rubinstein
 *
 */
public class MSAccessAgentFactory extends AbstractDBAgentFactory {

    private static final AttributeCollection SAMPLING_ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder(DefaultDBSampling.ATTRIBUTES);
        builder.add(Accessibility.READ_ONLY, DefaultDBSampling.ATTRIBUTE_CAPABILITY_RANDOM, true);
        builder.add(Accessibility.READ_ONLY, DefaultDBSampling.ATTRIBUTE_CAPABILITY_RANDOM_SEED, true);
        SAMPLING_ATTRIBUTES = builder.build();
    }

    /**
     * Constructor for {@link MSAccessAgentFactory}.
     */
    public MSAccessAgentFactory() {
        putAttributes(DBSampling.class, SAMPLING_ATTRIBUTES);
        putCreator(DBBinner.class, parameters -> {
            return new CaseSupportedDBBinner(parameters.getSession(), true);
        });
        putCreator(DBMetadataReader.class,
            parameters -> new MSAccessDBMetadataReader(parameters.getSession().getConnectionProvider(),
                parameters.getSession().getDialect()));
        putCreator(DBSampling.class, parameters -> new MSAccessDBSampling(parameters.getSession()));
    }

}
