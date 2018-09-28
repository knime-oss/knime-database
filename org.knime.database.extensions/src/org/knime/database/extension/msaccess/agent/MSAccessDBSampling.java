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
package org.knime.database.extension.msaccess.agent;

import org.knime.database.SQLPart;
import org.knime.database.SQLQuery;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.session.DBSession;

/**
 * {@link DBSampling} implementation for MSAccess.
 *
 * @author Gal Rubinstein
 */
public class MSAccessDBSampling extends DefaultDBSampling {

    /**
     * Constructor for {@link MSAccessDBSampling}.
     *
     * @param session the {@link DBSession} object.
     */
    public MSAccessDBSampling(final DBSession session) {
        super(session);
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
        return new SQLQuery(selectPart.getPart() + " FROM (" + query.getQuery() + "\n) " + getTempTableName()
        + " ORDER BY RND(" + seed + ") LIMIT " + count);
    }

}
