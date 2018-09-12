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

package org.knime.database.node.utility.tableselector;

import java.sql.Timestamp;

import org.hamcrest.CoreMatchers;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.knime.database.node.component.dbrowser.FetchTimeCalculator;

@SuppressWarnings("javadoc")
public class FetchTimeCalculatorTest {

    private long m_currentTime;

    private static final long SECOND = 1000;

    private static final long MINUTE = SECOND * 60;

    private static final long HOUR = MINUTE * 60;

    private static final long DAY = HOUR * 24;

    @Before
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
