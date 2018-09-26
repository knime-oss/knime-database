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
 *   May 29, 2018 (mor_kalla): created
 */
package org.knime.database.extension.db2.agent.sampling;

import org.knime.database.SQLQuery;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.session.DBSession;

/**
 * Db2 specific implementation of {@link DBSampling}.
 *
 * @author Mor Kalla
 */
public class Db2DBSampling extends DefaultDBSampling {

    /**
     * Constructs a {@link Db2DBSampling} object.
     *
     * @param session the {@link DBSession} object
     */
    public Db2DBSampling(final DBSession session) {
        super(session);
    }

    @Override
    public SQLQuery getLimitQuery(final SQLQuery query, final long count) {
        final String queryString = appendBracketsForLimitedQuery(query.getQuery());
        return new SQLQuery(queryString + " FETCH FIRST " + count + " ROWS ONLY");
    }

    @Override
    public SQLQuery getRandomQuery(final SQLQuery query, final long count) {
        final String queryString = appendBracketsForLimitedQuery(query.getQuery());
        return new SQLQuery(queryString + " ORDER BY rand() FETCH FIRST " + count + " ROWS ONLY");
    }

    @Override
    public SQLQuery getRandomQueryWithSeed(final SQLQuery query, final long count, final long seed) {
        final String queryString = appendBracketsForLimitedQuery(query.getQuery());
        return new SQLQuery(queryString + " ORDER BY rand(" + seed + ") FETCH FIRST " + count + " ROWS ONLY");
    }

    private static String appendBracketsForLimitedQuery(final String query) {
        return useBrackets(query) ? "(" + query + ")" : query;
    }

    private static boolean useBrackets(final String query) {
        return isLimitedQuery(query);
    }

    private static boolean isLimitedQuery(final String query) {
        return query.contains("FETCH FIRST");
    }

}
