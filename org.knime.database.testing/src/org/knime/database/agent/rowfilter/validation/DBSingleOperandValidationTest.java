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

package org.knime.database.agent.rowfilter.validation;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.core.node.rowfilter.OperatorParameters;
import org.knime.core.node.rowfilter.ValidationResult;
import org.knime.core.node.rowfilter.model.ColumnSpec;
import org.knime.core.node.rowfilter.model.Operator;
import org.knime.core.node.rowfilter.validation.SingleOperandValidation;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

@SuppressWarnings("javadoc")
public class DBSingleOperandValidationTest {

    private SingleOperandValidation m_validation;

    @Mock
    private Operator m_operator;

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Before
    public void setUp() {
        m_validation = new SingleOperandValidation();
    }

    @Test
    public void shouldAllowOneValueOnly() {
        // given        
        final ColumnSpec columnSpec = new ColumnSpec("string", StringCell.TYPE);

        // when values array has one value only
        ValidationResult result =
            m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"abc"}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when values array is NULL 
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, null));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("one value"));

        // when values array is empty
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[0]));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("one value"));

        // when values array has two values
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"abc", "def"}));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("one value"));
    }

    @Test
    public void canCheckStringValue() {
        // given        
        final ColumnSpec columnSpec = new ColumnSpec("string", StringCell.TYPE);

        // when values array has a value
        ValidationResult result =
            m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"abc"}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when string value is NULL
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{null}));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("empty"));

        // when string value is blank
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{" \t \n "}));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("empty"));
    }

    @Test
    public void canCheckIntegerValue() {
        // given        
        final ColumnSpec columnSpec = new ColumnSpec("integer", IntCell.TYPE);

        // when integer value is OK
        ValidationResult result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"1"}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when integer value is OK bat has spaces
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{" 1 "}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when couldn't parse integer value
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"1.5"}));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("convert to integer"));
    }

    @Test
    public void canCheckLongValue() {
        // given        
        final ColumnSpec columnSpec = new ColumnSpec("long", LongCell.TYPE);

        // when long value is OK
        ValidationResult result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"1"}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when long value is OK but has spaces
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{" 1 "}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when couldn't parse long value
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"1.5"}));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("convert to long"));
    }

    @Test
    public void canCheckDoubleValue() {
        // given        
        final ColumnSpec columnSpec = new ColumnSpec("double", DoubleCell.TYPE);

        // when double value is OK
        ValidationResult result =
            m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"1.876"}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when double value is OK but has spaces
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{" 10 "}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when couldn't parse double value
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"abc"}));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("convert to double"));
    }

    @Test
    public void canCheckDateValue() {
        // given        
        final ColumnSpec columnSpec = new ColumnSpec("date", LocalDateCellFactory.TYPE);

        // when date value is OK
        ValidationResult result =
            m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"2017-05-23"}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when date value is OK but has spaces
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{" 2017-05-23 "}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when couldn't parse date value
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"2017-99-99"}));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("convert to local date"));
    }

    @Test
    public void canCheckDateTimeValue() {
        // given        
        final ColumnSpec columnSpec = new ColumnSpec("date_time", LocalDateTimeCellFactory.TYPE);

        // when date&time value is OK
        ValidationResult result =
            m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"2017-05-23T06:25:13"}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when date&time value is OK without seconds
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"2017-05-23T06:25"}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when date&time with milliseconds is OK
        result =
            m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"2017-05-23T06:25:13.450"}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when date&time value is OK but has spaces
        result =
            m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{" 2017-05-23T06:25:13 "}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when couldn't parse date & time value
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"06:25:13"}));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(),
            Matchers.containsString("convert to local date & time"));
    }

    @Test
    public void canCheckTimeValue() {
        // given        
        final ColumnSpec columnSpec = new ColumnSpec("time", LocalTimeCellFactory.TYPE);

        // when time value is OK
        ValidationResult result =
            m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"06:25:13"}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when time value is OK without seconds
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"06:25"}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when time value is OK but has spaces
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{" 06:25:13 "}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when couldn't parse time value
        result = m_validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"abc"}));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("convert to local time"));
    }

}
