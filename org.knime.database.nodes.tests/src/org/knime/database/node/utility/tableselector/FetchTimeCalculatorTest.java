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

package org.knime.database.node.utility.tableselector;

import java.sql.Timestamp;

import org.hamcrest.CoreMatchers;
import org.junit.Assert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.knime.database.node.component.dbrowser.FetchTimeCalculator;

@SuppressWarnings("javadoc")
public class FetchTimeCalculatorTest {

    private long m_currentTime;

    private static final long SECOND = 1000;

    private static final long MINUTE = SECOND * 60;

    private static final long HOUR = MINUTE * 60;

    private static final long DAY = HOUR * 24;

    @BeforeEach
    public void setUp() {
        m_currentTime = System.currentTimeMillis();
    }

    @Test
    public void returnOneMinute_whenLessThanOneMinute() {
        //given
        final long closeToCurrent = m_currentTime - 5;

        //when
        final String fetchTimeLabel = FetchTimeCalculator.getFetchTimeLabelText(new Timestamp(closeToCurrent));

        //then
        Assert.assertThat(fetchTimeLabel, CoreMatchers.is("Fetched 1 minute ago"));
    }

    @Test
    public void returnTheRightMinutesValue_whenNotFullMinuteRoundDown() {
        //given
        final long shiftedWithRoundDown = m_currentTime - 24 * MINUTE - 25 * SECOND;

        //when
        final String fetchTimeLabel = FetchTimeCalculator.getFetchTimeLabelText(new Timestamp(shiftedWithRoundDown));

        //then
        Assert.assertThat(fetchTimeLabel, CoreMatchers.is("Fetched 24 minutes ago"));
    }

    @Test
    public void returnTheRightMinutesValue_whenNotFullMinuteRoundUp() {
        //given
        final long shiftedWithRoundUp = m_currentTime - 24 * MINUTE - 35 * SECOND;

        //when
        final String fetchTimeLabel = FetchTimeCalculator.getFetchTimeLabelText(new Timestamp(shiftedWithRoundUp));

        //then
        Assert.assertThat(fetchTimeLabel, CoreMatchers.is("Fetched 25 minutes ago"));
    }

    @Test
    public void returnTheRightMinutesValue() {
        //given
        final long shiftedWith59Minutes = m_currentTime - 59 * MINUTE;

        //when
        final String fetchTimeLabel = FetchTimeCalculator.getFetchTimeLabelText(new Timestamp(shiftedWith59Minutes));

        //then
        Assert.assertThat(fetchTimeLabel, CoreMatchers.is("Fetched 59 minutes ago"));
    }

    @Test
    public void returnTheRightHourValue_when60Minutes() {
        //given
        final long shiftedWith60Minutes = m_currentTime - 60 * MINUTE;

        //when
        final String fetchTimeLabel = FetchTimeCalculator.getFetchTimeLabelText(new Timestamp(shiftedWith60Minutes));

        //then
        Assert.assertThat(fetchTimeLabel, CoreMatchers.is("Fetched 1 hour ago"));
    }

    @Test
    public void returnTheRightHourValue_whenCloseToOneDay() {
        //given
        final long shiftedWith23Hours45Minutes = m_currentTime - 23 * HOUR - 45 * MINUTE;

        //when
        final String fetchTimeLabel =
            FetchTimeCalculator.getFetchTimeLabelText(new Timestamp(shiftedWith23Hours45Minutes));

        //then
        Assert.assertThat(fetchTimeLabel, CoreMatchers.is("Fetched 1 day ago"));
    }

    @Test
    public void returnTheRightHourValue_whenCloserToTwoDays() {
        //given
        final long shiftedWith1Day8Hours = m_currentTime - 1 * DAY - 15 * HOUR;

        //when
        final String fetchTimeLabel = FetchTimeCalculator.getFetchTimeLabelText(new Timestamp(shiftedWith1Day8Hours));

        //then
        Assert.assertThat(fetchTimeLabel, CoreMatchers.is("Fetched 2 days ago"));
    }

}
