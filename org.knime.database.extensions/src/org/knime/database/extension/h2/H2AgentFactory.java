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
 */

package org.knime.database.extension.h2;

import org.knime.database.agent.AbstractDBAgentFactory;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.impl.DefaultDBStructureManipulator;
import org.knime.database.agent.joiner.DBJoiner;
import org.knime.database.agent.joiner.impl.DBUnionFullJoiner;
import org.knime.database.agent.loader.DBLoader;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.extension.h2.agent.H2DBLoader;
import org.knime.database.extension.h2.agent.H2DBMetadataReader;
import org.knime.database.extension.h2.agent.H2DBSampling;

/**
 * {@linkplain DBAgentFactory Agent factory} for the H2 database.
 *
 * @author Gal Rubinstein
 */
public class H2AgentFactory extends AbstractDBAgentFactory {

    private static final AttributeCollection METADATA_ATTRIBUTES;
    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder(DefaultDBMetadataReader.ATTRIBUTES);
        builder.add(Accessibility.HIDDEN, DefaultDBMetadataReader.ATTRIBUTE_CAPABILITY_MULTI_DBS, false);
        METADATA_ATTRIBUTES = builder.build();
    }

    private static final AttributeCollection SAMPLING_ATTRIBUTES;
    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder(DefaultDBSampling.ATTRIBUTES);
        builder.add(Accessibility.READ_ONLY, DefaultDBSampling.ATTRIBUTE_CAPABILITY_RANDOM, true);
        SAMPLING_ATTRIBUTES = builder.build();
    }

    private static final AttributeCollection STRUCTURE_MANIPULATION_ATTRIBUTES;
    static {
        final AttributeCollection.Builder builder =
            AttributeCollection.builder(DefaultDBStructureManipulator.ATTRIBUTES);
        builder.add(Accessibility.HIDDEN, DefaultDBStructureManipulator.ATTRIBUTE_CAPABILITY_FETCH_STATEMENT_RESULT,
            false);
        STRUCTURE_MANIPULATION_ATTRIBUTES = builder.build();
    }

    /**
     * Constructs an {@link H2AgentFactory}.
     */
    public H2AgentFactory() {

//      DON'T FORGET TO REGISTER NEW AGENTS ALSO IN PLUGIN.XML!

        putAttributes(DBMetadataReader.class, METADATA_ATTRIBUTES);
        putCreator(DBMetadataReader.class, parameters -> new H2DBMetadataReader(parameters.getSessionReference()));

        putAttributes(DBSampling.class, SAMPLING_ATTRIBUTES);
        putCreator(DBSampling.class, parameters -> new H2DBSampling(parameters.getSessionReference()));

        putCreator(DBJoiner.class, parameters -> new DBUnionFullJoiner(parameters.getSessionReference()));

        putCreator(DBLoader.class, parameters -> new H2DBLoader(parameters.getSessionReference()));

        putAttributes(DBStructureManipulator.class, STRUCTURE_MANIPULATION_ATTRIBUTES);
        putCreator(DBStructureManipulator.class,
            parameters -> new DefaultDBStructureManipulator(parameters.getSessionReference()));
    }

}
