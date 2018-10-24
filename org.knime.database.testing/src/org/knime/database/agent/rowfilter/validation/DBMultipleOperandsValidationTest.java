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
import org.knime.core.node.rowfilter.validation.MultipleOperandsValidation;
import org.mockito.Mock;

@SuppressWarnings("javadoc")
public class DBMultipleOperandsValidationTest extends AbstractMultipleOperandsValidationTest {

    @Mock
    private Operator m_operator;

    public DBMultipleOperandsValidationTest() {
        super(new MultipleOperandsValidation());
    }

    @Test
    public void shouldFail_whenNoValuesProvided() {
        // given
        final MultipleOperandsValidation validation = new MultipleOperandsValidation();
        
        final ColumnSpec columnSpec = new ColumnSpec("string", StringCell.TYPE);

        // when values array has a value
        ValidationResult result =
            validation.apply(new OperatorParameters(columnSpec, m_operator, new String[]{"abc"}));

        // then
        Assert.assertFalse("has errors", result.hasErrors());

        // when values array is NULL 
        result = validation.apply(new OperatorParameters(columnSpec, m_operator, null));

        // then
        Assert.assertTrue("no errors", result.hasErrors());
        Assert.assertThat(result.getErrors(), Matchers.hasSize(1));
        Assert.assertThat(result.getErrors().get(0).getError(), Matchers.containsString("one value"));
    }

}
