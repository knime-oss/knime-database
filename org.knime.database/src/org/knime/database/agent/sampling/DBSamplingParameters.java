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
 *   May 07, 2018 (Mor Kalla): created
 */
package org.knime.database.agent.sampling;

import org.knime.database.SQLQuery;

/**
 * This class contains the parameters for creation of sampling statement.
 *
 * @author Mor Kalla
 */
public class DBSamplingParameters {

    private final SQLQuery m_query;

    private final boolean m_absolute;

    private final int m_absoluteCount;

    private final double m_relativeFraction;

    private final boolean m_useRandom;

    private final String m_classColumnName;

    private final boolean m_useSeed;

    private final long m_seedNumber;

    private final boolean m_isStratified;

    /**
     * Constructor for {@link DBSamplingParameters}.
     *
     * @param query the query from the input port
     * @param absolute {@code true} if this is an absolute counting
     * @param absoluteCount the absolute count value from the UI
     * @param relativeFraction the relative fraction value from the UI
     * @param isStratified {@code true} if the query is stratified
     * @param classColumnName the class column name value from UI
     * @param useSeed {@code true} if seeding is available
     * @param seedNumber the value for seeding
     */
    public DBSamplingParameters(final SQLQuery query, final boolean absolute, final int absoluteCount,
        final double relativeFraction, final boolean isStratified, final String classColumnName, final boolean useSeed,
        final long seedNumber) {
        this(query, absolute, absoluteCount, relativeFraction, isStratified, classColumnName, useSeed, seedNumber,
            false);
    }

    /**
     * Constructor for {@link DBSamplingParameters}.
     *
     * @param query the query from the input port
     * @param absolute {@code true} if this is an absolute counting
     * @param absoluteCount the absolute count value from the UI
     * @param relativeFraction the relative fraction value from the UI
     * @param isStratified {@code true} if the query is stratified
     * @param classColumnName the class column name value from UI
     * @param useSeed {@code true} if seeding is available
     * @param seedNumber the value for seeding
     * @param useRandom {@code true} if random sampling should be used
     */
    public DBSamplingParameters(final SQLQuery query, final boolean absolute, final int absoluteCount,
        final double relativeFraction, final boolean isStratified, final String classColumnName, final boolean useSeed,
        final long seedNumber, final boolean useRandom) {
        m_query = query;
        m_absolute = absolute;
        m_absoluteCount = absoluteCount;
        m_relativeFraction = relativeFraction;
        m_classColumnName = classColumnName;
        m_isStratified = isStratified;
        m_useSeed = useSeed;
        m_seedNumber = seedNumber;
        m_useRandom = useRandom;
    }

    /**
     * Gets the query.
     *
     * @return the {@link SQLQuery} object
     */
    public SQLQuery getQuery() {
        return m_query;
    }

    /**
     * Gets {@code true} if sampling count is absolute.
     *
     * @return {@code true} if sampling is absolute
     */
    public boolean isAbsolute() {
        return m_absolute;
    }

    /**
     * Gets the absolute count.
     *
     * @return the absolute count value from UI
     */
    public int getAbsoluteCount() {
        return m_absoluteCount;
    }

    /**
     * Gets the relative fraction.
     *
     * @return the relative fraction value from UI
     */
    public double getRelativeFraction() {
        return m_relativeFraction;
    }

    /**
     * Gets true if query <em>is stratified</em> query.
     *
     * @return the <em>is stratified</em> value from UI
     */
    public boolean isStratified() {
        return m_isStratified;
    }

    /**
     * Gets the class column name for stratified sampling.
     *
     * @return the selected class column name from UI
     */
    public String getClassColumnName() {
        return m_classColumnName;
    }

    /**
     * Gets the use random option for normal queries.
     *
     * @return the use random value from UI
     */
    public boolean isRandom() {
        return m_useRandom;
    }

    /**
     * Gets {@code true} if seeding is available.
     *
     * @return {@code true} if the seeding is available
     */
    public boolean isSeed() {
        return m_useSeed;
    }

    /**
     * Gets the seeding number.
     *
     * @return the seeding value
     */
    public long getSeedNumber() {
        return m_seedNumber;
    }

}
