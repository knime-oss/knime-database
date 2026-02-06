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

package org.knime.database.function.aggregation.impl.functions;

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.core.data.DataType;
import org.knime.core.data.DoubleValue;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.webui.node.dialog.defaultdialog.internal.widget.PersistWithin.PersistEmbedded;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.Modifier;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.WidgetGroupModifier;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.DBAggregationFunctionFactory;
import org.knime.database.function.aggregation.impl.functions.column.AbstractColumnDBAggregationFunction;
import org.knime.database.function.aggregation.parameters.ColumnDBFunctionParameters;
import org.knime.database.function.aggregation.parameters.NumericColumnsProvider.NumericColumnsDefault;

/**
 * Aggregation function.
 *
 * @author Tobias Koetter, KNIME AG, Zurich, Switzerland
 */
public class RegrInterceptDBAggregationFunction extends AbstractColumnDBAggregationFunction {

    private static final String ID = "REGR_INTERCEPT";

    /** Factory for parent class. */
    public static final class Factory implements DBAggregationFunctionFactory {

        @Override
        public String getId() {
            return ID;
        }

        @Override
        public DBAggregationFunction createInstance() {
            return new RegrInterceptDBAggregationFunction();
        }
    }

    /**
     * Constructor.
     */
    public RegrInterceptDBAggregationFunction() {
        super("X column: ", null, DoubleValue.class);
    }

    @SuppressWarnings("restriction") // webui
    static final class ParametersModification implements Modifier {

        @Override
        public void modify(final WidgetGroupModifier group) {
            new ColumnDBFunctionParameters.ColumnNameModifier("X column",
                "Specify the X column for the regression intercept calculation",
                new NumericColumnsDefault()).modify(group);
        }
    }

    @SuppressWarnings("restriction") // webui
    @Modification(ParametersModification.class)
    static final class RegrInterceptParameters implements AggregationOperatorParameters {

        @PersistEmbedded
        ColumnDBFunctionParameters m_column = new ColumnDBFunctionParameters();
    }

    @Override
    public Class<? extends AggregationOperatorParameters> getParametersClass() {
        return RegrInterceptParameters.class;
    }

    @Override
    public DataType getType(final DataType originalType) {
        return DoubleCell.TYPE;
    }

    @Override
    public String getLabel() {
        return getId();
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public boolean isCompatible(final DataType type) {
        return type.isCompatible(DoubleValue.class);
    }

    @Override
    public String getDescription() {
        return "The function regr_intercept(Y, X) returns the y-intercept of the least-squares-fit linear equation "
            + "determined by the (X, Y) pairs.";
    }
}
