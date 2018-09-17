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
 *   Sep 04, 2018 (Viktor Buria): created
 */
package org.knime.core.node.rowfilter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.knime.core.node.rowfilter.model.AbstractElement;
import org.knime.core.node.rowfilter.model.ColumnSpec;
import org.knime.core.node.rowfilter.model.Condition;
import org.knime.core.node.rowfilter.model.Node;
import org.knime.core.node.rowfilter.model.Operation;
import org.knime.core.node.rowfilter.model.Operator;
import org.knime.core.node.rowfilter.registry.OperatorKey;
import org.knime.core.node.rowfilter.registry.OperatorRegistry;

/**
 * Helper class for a condition validation.
 *
 * @author Viktor Buria
 */
public final class ValidationHelper {

    /**
     * Error message when condition column specification is not defined.
     */
    public static final String ERROR_COLUMN_NOT_DEFINED = "Column is not defined";

    /**
     * Error message when condition operator is not defined.
     */
    public static final String ERROR_OPERATOR_NOT_DEFINED = "Operator is not defined";

    /**
     * Static factory method for a singular error result.
     *
     * @param message the error message
     * @return {@link ValidationResult}
     */
    public static ValidationResult createSingleErrorResult(final String message) {
        return new ValidationResult(ValidationResult.COMMON_ERROR_ID, message);
    }

    /**
     * Validates a {@link Node} object.
     *
     * @param node the {@link Node}
     * @param operatorRegistry the {@link OperatorRegistry}
     * @return the mapping between a {@link Node} and a {@link ValidationResult}
     */
    public static Map<Condition, ValidationResult> validateNode(final Node node,
        final OperatorRegistry<?> operatorRegistry) {
        final Map<Condition, ValidationResult> result = new LinkedHashMap<>();

        validateNode(result, Objects.requireNonNull(node, "node"),
            Objects.requireNonNull(operatorRegistry, "operatorRegistry"));

        return result;
    }

    private static void validateNode(final Map<Condition, ValidationResult> results, final Node node,
        final OperatorRegistry<?> operatorRegistry) {

        final AbstractElement value = node.getElement();

        if (value instanceof Condition) {
            final Condition condition = (Condition)value;

            results.put(condition, validateCondition(condition, operatorRegistry));
        } else {
            node.getChildren().forEach(child -> validateNode(results, child, operatorRegistry));
        }
    }

    /**
     * Validates a {@link Condition} object.
     *
     * @param condition the {@link Condition}
     * @param operatorRegistry the {@link OperatorRegistry}
     * @return the {@link ValidationResult}
     */
    public static ValidationResult validateCondition(final Condition condition,
        final OperatorRegistry<?> operatorRegistry) {
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(operatorRegistry, "operatorRegistry");

        final ColumnSpec columnSpec = condition.getColumnSpec();
        final Operation operation = condition.getOperation();
        if (operation != null) {
            final Operator operator = operation.getOperator();

            if (columnSpec == null) {
                return createSingleErrorResult(ERROR_COLUMN_NOT_DEFINED);

            } else if (operator == null) {
                return createSingleErrorResult(ERROR_OPERATOR_NOT_DEFINED);

            } else {
                final OperatorKey key = OperatorKey.key(columnSpec.getType(), operator);
                final Optional<OperatorValidation> validation = operatorRegistry.findValidation(key);
                if (validation.isPresent()) {
                    final OperatorParameters parameters =
                        new OperatorParameters(columnSpec, operator, operation.getValues());

                    return validation.get().apply(parameters);
                }
            }
        }
        return new ValidationResult();
    }

    private ValidationHelper() {
        throw new UnsupportedOperationException();
    }

}
