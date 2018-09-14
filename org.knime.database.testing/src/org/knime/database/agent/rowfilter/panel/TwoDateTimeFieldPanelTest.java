/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.agent.rowfilter.panel;

import static org.junit.Assert.assertThat;
import static org.mockito.Mockito.when;

import java.time.LocalDate;

import org.hamcrest.Matchers;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.core.node.rowfilter.model.ColumnSpec;
import org.knime.core.node.rowfilter.panel.TwoDateTimeFieldsPanel;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

@SuppressWarnings("javadoc")
public class TwoDateTimeFieldPanelTest {

    private TwoDateTimeFieldsPanel m_panel;

    @Mock
    private DBOperatorPanelParameters m_parameters;

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Before
    public void setUp() {
        m_panel = new TwoDateTimeFieldsPanel();
    }

    @Test
    public void canSetCurrentDate_whenInitPanel_andNoValue() {
        // given
        when(m_parameters.getColumnSpec()).thenReturn(new ColumnSpec("date", LocalDateCellFactory.TYPE));
        when(m_parameters.getValues()).thenReturn(new String[0]);

        // when
        m_panel.init(m_parameters);

        // then
        final String[] result = m_panel.getValues();
        assertThat(result, Matchers.arrayWithSize(2));
        assertThat(result[0], Matchers.equalTo(LocalDate.now().toString()));
        assertThat(result[1], Matchers.equalTo(LocalDate.now().toString()));
    }

    @Test
    public void canSetDate_whenInitPanel() {
        // given
        when(m_parameters.getColumnSpec()).thenReturn(new ColumnSpec("date", LocalDateCellFactory.TYPE));
        when(m_parameters.getValues()).thenReturn(new String[]{"2016-05-23", "2017-01-01"});

        // when
        m_panel.init(m_parameters);

        // then
        final String[] result = m_panel.getValues();
        assertThat(result, Matchers.arrayWithSize(2));
        assertThat(result[0], Matchers.equalTo("2016-05-23"));
        assertThat(result[1], Matchers.equalTo("2017-01-01"));
    }

    @Test
    public void canSetDateTime_whenInitPanel() {
        // given
        when(m_parameters.getColumnSpec()).thenReturn(new ColumnSpec("date_time", LocalDateTimeCellFactory.TYPE));
        when(m_parameters.getValues()).thenReturn(new String[]{"2016-05-23T06:30:00", "2018-02-13T15:12:20"});

        // when
        m_panel.init(m_parameters);

        // then
        final String[] result = m_panel.getValues();
        assertThat(result, Matchers.arrayWithSize(2));
        assertThat(result[0], Matchers.equalTo("2016-05-23T06:30"));
        assertThat(result[1], Matchers.equalTo("2018-02-13T15:12:20"));
    }

    @Test
    public void canSetTime_whenInitPanel() {
        // given
        when(m_parameters.getColumnSpec()).thenReturn(new ColumnSpec("time", LocalTimeCellFactory.TYPE));
        when(m_parameters.getValues()).thenReturn(new String[]{"04:10:00", "12:15:05"});

        // when
        m_panel.init(m_parameters);

        // then
        final String[] result = m_panel.getValues();
        assertThat(result, Matchers.arrayWithSize(2));
        assertThat(result[0], Matchers.equalTo("04:10"));
        assertThat(result[1], Matchers.equalTo("12:15:05"));
    }
}
