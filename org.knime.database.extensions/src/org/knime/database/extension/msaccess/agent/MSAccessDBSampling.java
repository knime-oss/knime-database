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

package org.knime.database.extension.msaccess.agent;

import org.knime.database.SQLPart;
import org.knime.database.SQLQuery;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.session.DBSessionReference;

/**
 * {@link DBSampling} implementation for MSAccess.
 *
 * @author Gal Rubinstein
 */
public class MSAccessDBSampling extends DefaultDBSampling {

    /**
     * Constructor for {@link MSAccessDBSampling}.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public MSAccessDBSampling(final DBSessionReference sessionReference) {
        super(sessionReference);
    }

    @Override
    protected SQLQuery getRandomQuery(final SQLQuery query, final long count) {
        //we need to use 1 as the seed to generate a new random number every time see
        //https://support.office.com/en-us/article/rnd-function-503cd2e4-3949-413f-980a-ed8fb35c1d80
        return createRandomSeedQuery(query, count, 1);
    }

    @Override
    protected SQLQuery getRandomQueryWithSeed(final SQLQuery query, final long count, final long seed) {
        //seed needs to be negative otherwise it will not use the same seed every time see
        //https://support.office.com/en-us/article/rnd-function-503cd2e4-3949-413f-980a-ed8fb35c1d80
        final long negativeSeed;
        if (seed > 0) {
            negativeSeed = Math.negateExact(seed);
        } else if (seed == 0) {
            negativeSeed = -1;
        } else {
            negativeSeed = seed;
        }
        return createRandomSeedQuery(query, count, negativeSeed);
    }

    private SQLQuery createRandomSeedQuery(final SQLQuery query, final long count, final long seed) {
        final SQLPart selectPart = getDialect().dataManipulation().selectAll();
        return new SQLQuery(getDialect().asTable(selectPart.getPart()
            + " FROM (" + query.getQuery() + "\n)", getTempTableName())
            + " ORDER BY RND(" + seed + ") LIMIT " + count);
    }

}
