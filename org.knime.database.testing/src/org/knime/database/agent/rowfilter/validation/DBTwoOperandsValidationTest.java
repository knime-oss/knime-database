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
import org.junit.Test;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.rowfilter.OperatorParameters;
import org.knime.core.node.rowfilter.ValidationResult;
import org.knime.core.node.rowfilter.model.ColumnSpec;
import org.knime.core.node.rowfilter.model.Operator;
import org.knime.core.node.rowfilter.validation.TwoOperandsValidation;
import org.mockito.Mock;

@SuppressWarnings("javadoc")
public class DBTwoOperandsValidationTest extends AbstractMultipleOperandsValidationTest {

    @Mock
    private Operator m_operator;

    public DBTwoOperandsValidationTest() {
        super(new TwoOperandsValidation());
    }

    @Test
    public void shouldAllowTwoValuesOnly() {
        // given
        final TwoOperandsValidation validation = new TwoOperandsValidation();

        final ColumnSpec columnSpec = new ColumnSpec("string", StringCell.TYPE);

        // when values array has two values only
        ValidationResult result =
            validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"abc", "def"}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when values array is NULL 
        result = validation.apply(new OperatorParameters(columnSpec, m_operator, null));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("two value"));

        // when values array is empty
        result = validation.apply(new OperatorParameters(columnSpec, m_operator, new String[0]));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("two value"));

        // when values array has one value
        result = validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"abc"}));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("two value"));

        // when values array has three values
        result = validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"abc", "def", "xwz"}));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("two value"));
    }

}
