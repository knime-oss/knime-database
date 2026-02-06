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
 *   13 Jan 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.function.aggregation.parameters;

import java.util.Objects;

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.Modifier;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.Reference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.WidgetGroupModifier;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.WidgetReference;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.persistence.Persist;
import org.knime.node.parameters.widget.choices.ChoicesProvider;
import org.knime.node.parameters.widget.choices.StringChoicesProvider;

/**
 * Parameters class to select a parameter (although most of the classes associated with this concept contain the
 * word "Function" instead of "Parameter").
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 * @since 5.10
 */
@SuppressWarnings("restriction") // webui
public final class ParameterSelectionDBFunctionParameters implements AggregationOperatorParameters {

    @Persist(configKey = "parameterSelection")
    @WidgetReference(ParameterRef.class)
    String m_parameter;

    /**
     * Default constructor for frameworks.
     */
    public ParameterSelectionDBFunctionParameters() {
        // framework (de-)serialization
    }

    /**
     * Constructor with default value.
     *
     * @param defaultParameter the default parameter value
     */
    public ParameterSelectionDBFunctionParameters(final String defaultParameter) {
        m_parameter = defaultParameter;
    }

    /**
     * Reference to be used for modifying the parameter selection widget via {@link ParameterModifier}.
     */
    public interface ParameterRef extends Reference {
    }

    /**
     * Use this modifier to set the title, description and choices of the parameter selection widget referenced
     * by {@link ParameterRef}.
     */
    public static class ParameterModifier implements Modifier {

        String m_title;

        String m_description;

        Class<? extends StringChoicesProvider> m_choices;

        /**
         * Constructor.
         *
         * @param title non-{@code null} widget title
         * @param description non-{@code null} widget description
         * @param choices choices for widget
         */
        public ParameterModifier(final String title, final String description,
            final Class<? extends StringChoicesProvider> choices) {
            m_title = Objects.requireNonNull(title);
            m_description = Objects.requireNonNull(description);
            m_choices = choices;
        }

        @Override
        public void modify(final WidgetGroupModifier group) {
            group.find(ParameterRef.class) //
                .addAnnotation(Widget.class) //
                .withProperty("title", m_title) //
                .withProperty("description", m_description) //
                .modify();
            if (m_choices != null) {
                group.find(ParameterRef.class) //
                    .addAnnotation(ChoicesProvider.class) //
                    .withProperty("value", m_choices) //
                    .modify();
            }
        }
    }
}
