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
 *   19 Sept 2025 (Robin Gerling): created
 */
package org.knime.database.node.utility.tablecreator3;

import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.node.utility.tablecreator3.BaseColumnsParameters.ColumnsParameters.AddSQLTypeChoicesProviderModifier;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeParameters.AlwaysPredicate;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.updates.Effect;
import org.knime.node.parameters.updates.Effect.EffectType;

/**
 * The parameters for the "Columns" settings used in the {@link DBTableCreate3NodeParameters}.
 */
@SuppressWarnings("restriction")
abstract class BaseColumnsParameters implements NodeParameters {

    BaseColumnsParameters() {
    }

    BaseColumnsParameters(final String name, final String type, final boolean notNull) {
        m_columnName = name;
        m_columnType = type;
        m_notNull = notNull;
    }

    @Widget(title = "Column name", description = "The name of the column.")
    String m_columnName;

    @Widget(title = "Column type", description = "The type of the column.")
    // TODO: UIEXT-2992: Enable sql type suggestions.
    //    @Modification.WidgetReference(ColumnTypeRef.class)
    String m_columnType;

    @Widget(title = "Not null", description = "If checked, the column cannot be null.")
    boolean m_notNull;

    // TODO: UIEXT-2992: Enable sql type suggestions.
    //    interface ColumnTypeRef extends Modification.Reference {
    //    }

    @Modification(AddSQLTypeChoicesProviderModifier.class)
    static final class ColumnsParameters extends BaseColumnsParameters {
        ColumnsParameters() {
        }

        ColumnsParameters(final String name, final String type, final boolean notNull) {
            super(name, type, notNull);
        }

        static final class AddSQLTypeChoicesProviderModifier implements Modification.Modifier {
            @Override
            public void modify(final Modification.WidgetGroupModifier group) {
                // TODO: UIEXT-2992: Enable sql type suggestions.
                //                group.find(ColumnTypeRef.class).addAnnotation(ChoicesProvider.class)
                //                    .withValue(SQLTypeChoicesProvider.class).modify();
            }
        }
    }

    @Effect(type = EffectType.DISABLE, predicate = AlwaysPredicate.class)
    static final class DisabledColumnsParameters extends BaseColumnsParameters {
        DisabledColumnsParameters() {
        }

        DisabledColumnsParameters(final String name, final String type, final boolean notNull) {
            super(name, type, notNull);
        }

    }
}
