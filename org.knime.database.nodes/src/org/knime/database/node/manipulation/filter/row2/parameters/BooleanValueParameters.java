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
 *   26 Feb 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.filter.row2.parameters;

import org.knime.core.data.BooleanValue;
import org.knime.core.data.DataValue;
import org.knime.core.data.def.BooleanCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.persistence.Persistor;
import org.knime.node.parameters.persistence.legacy.EnumBooleanPersistor;
import org.knime.node.parameters.widget.choices.Label;
import org.knime.node.parameters.widget.choices.ValueSwitchWidget;

/**
 * Boolean value parameter for equality operators (=, !=) applied to boolean columns.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 * @since 5.12
 */
public class BooleanValueParameters implements DBFilterValueParameters {

    /**
     * Choice enum for boolean values.
     */
    public enum BooleanChoice {
        /**
         * The {@code true} value.
         */
        @Label("true")
        TRUE, //
        /**
         * The {@code false} value.
         */
        @Label("false")
        FALSE;
    }

    static final class BooleanChoicePersistor extends EnumBooleanPersistor<BooleanChoice> {
        BooleanChoicePersistor() {
            super("value", BooleanChoice.class, BooleanChoice.TRUE);
        }
    }

    @Widget(title = "Value", description = "The boolean value to compare to.")
    @ValueSwitchWidget
    @Persistor(BooleanChoicePersistor.class)
    BooleanChoice m_value = BooleanChoice.TRUE;

    /**
     * Maps a {@link BooleanChoice} to its SQL string representation. Subclasses may override this to provide
     * database-specific literals (e.g. {@code "1"}/{@code "0"} instead of {@code "true"}/{@code "false"}).
     *
     * @param choice the boolean choice
     * @return the SQL literal string for the given choice
     */
    protected String toSqlString(final BooleanChoice choice) {
        return choice == BooleanChoice.TRUE ? "true" : "false";
    }

    @Override
    public String[] toStringValues() throws InvalidSettingsException {
        return new String[]{toSqlString(m_value)};
    }

    @Override
    public DataValue[] stash() {
        return new DataValue[]{m_value == BooleanChoice.TRUE ? BooleanCell.TRUE : BooleanCell.FALSE};
    }

    @Override
    public void applyStash(final DataValue[] stashedValues) {
        if (stashedValues.length < 1) {
            return;
        }
        final var val = stashedValues[0];
        if (val instanceof BooleanValue bv) {
            m_value = bv.getBooleanValue() ? BooleanChoice.TRUE : BooleanChoice.FALSE;
        }
    }
}
