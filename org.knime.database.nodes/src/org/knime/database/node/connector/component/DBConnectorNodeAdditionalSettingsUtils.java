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
 *   Jun 30, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector.component;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.NodeLogger;
import org.knime.core.util.Pair;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.DotToDashMapKeyConverter;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.DynamicSettingsWidget;
import org.knime.core.webui.node.dialog.defaultdialog.jsonforms.renderers.CheckboxRendererSpec;
import org.knime.core.webui.node.dialog.defaultdialog.jsonforms.renderers.DialogElementRendererSpec;
import org.knime.core.webui.node.dialog.defaultdialog.jsonforms.renderers.IntegerRendererSpec;
import org.knime.core.webui.node.dialog.defaultdialog.jsonforms.renderers.NumberRendererSpec;
import org.knime.core.webui.node.dialog.defaultdialog.jsonforms.renderers.SectionRendererSpec;
import org.knime.core.webui.node.dialog.defaultdialog.jsonforms.renderers.TextRendererSpec;
import org.knime.core.webui.node.dialog.defaultdialog.jsonforms.renderers.VerticalLayoutRendererSpec;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.WidgetGroupModifier;
import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeGroup;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.updates.StateProvider;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.6
 */
@SuppressWarnings({"restriction", "javadoc"})
public final class DBConnectorNodeAdditionalSettingsUtils {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBConnectorNodeAdditionalSettingsUtils.class);

    public abstract static class AbstractDBConnectorAdditionalSettingsValueProvider
        implements StateProvider<AdditionalSettings> {

        @Override
        public AdditionalSettings computeState(final NodeParametersInput context)
            throws StateComputationFailureException {
            return new AdditionalSettings(
                getAttributes().stream().collect(Collectors.toMap(Attribute::getId, Attribute::getDefaultValue)));
        }

        protected abstract List<Attribute<? extends Serializable>> getAttributes();

    }

    public abstract static class AbstractAttributesProvider
        implements StateProvider<List<Attribute<? extends Serializable>>> {

        protected abstract Optional<DBType> getDBType();

        protected abstract String getDialect();

        protected abstract String getDriver();

        protected abstract boolean getUseLatestDriver();

        @Override
        public List<Attribute<? extends Serializable>> computeState(final NodeParametersInput context)
            throws StateComputationFailureException {
            final var dbType = getDBType();
            return dbType.isPresent() ? DBConnectorNodeSettingsUtils.loadAttributes(dbType.get(), getDialect(),
                getDriver(), getUseLatestDriver()) : List.of();
        }
    }

    /**
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public abstract static class AbstractDBConnectorDynamicAdditionalSettingsDialogProvider
        implements DynamicSettingsWidget.ImperativeDialogProvider {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
        }

        protected abstract List<Attribute<? extends Serializable>> getAttributes();

        @Override
        public Pair<Map<String, Object>, DialogElementRendererSpec<?>>
            computeSettingsAndDialog(final NodeParametersInput context) throws StateComputationFailureException {
            final List<Attribute<? extends Serializable>> attributes = getAttributes();
            final var groupedAttributes = groupAndSortAttributes(attributes);
            final var elements = new ArrayList<DialogElementRendererSpec>(groupedAttributes.size());
            for (Map.Entry<AttributeGroup, Collection<Attribute<?>>> entry : groupedAttributes.entrySet()) {
                final var values = entry.getValue();
                final var groupElements = new ArrayList<DialogElementRendererSpec>(values.size());
                for (var attr : values) {
                    if (attr.isEditable()) {
                        groupElements.add(getRendererSpec(attr).at(attr.getId().replace('.', '-')));
                    }
                }
                final var group = new SectionRendererSpec() {

                    @Override
                    public Collection<DialogElementRendererSpec> getElements() {
                        return groupElements;
                    }

                    @Override
                    public String getTitle() {
                        return StringUtils.isBlank(entry.getKey().getTitle()) ? "Other" : entry.getKey().getTitle();
                    }
                };
                elements.add(group);
            }

            final var layout = new VerticalLayoutRendererSpec() {

                @Override
                public Collection<DialogElementRendererSpec> getElements() {
                    return elements;
                }
            };
            return new Pair<>(null, layout);

        }

    }

    private static DialogElementRendererSpec getRendererSpec(final Attribute<?> attr)
        throws StateComputationFailureException {
        if (attr.getValueType() == Integer.class) {
            return new IntegerRendererSpec() {

                @Override
                public String getTitle() {
                    return attr.getLabel();
                }

                @Override
                public Optional<String> getDescription() {
                    return attr.getDescription();
                }
            };
        } else if (attr.getValueType() == Boolean.class) {
            return new CheckboxRendererSpec() {

                @Override
                public String getTitle() {
                    return attr.getLabel();
                }

                @Override
                public Optional<String> getDescription() {
                    return attr.getDescription();
                }
            };
        } else if (attr.getValueType() == Double.class) {
            return new NumberRendererSpec() {

                @Override
                public String getTitle() {
                    return attr.getLabel();
                }

                @Override
                public Optional<String> getDescription() {
                    return attr.getDescription();
                }
            };
        } else if (attr.getValueType() == String.class) {
            return new TextRendererSpec() {

                @Override
                public String getTitle() {
                    return attr.getLabel();
                }

                @Override
                public Optional<String> getDescription() {
                    return attr.getDescription();
                }
            };
        } else {
            LOGGER.error("Unsupported attribute type: " + attr.getValueType());
            throw new StateComputationFailureException();
        }
    }

    private static Map<AttributeGroup, Collection<Attribute<?>>>

        groupAndSortAttributes(final Collection<Attribute<?>> attributes) {
        return attributes.stream()
            .collect(Collectors.groupingBy(Attribute::getGroup,
                () -> new TreeMap<>(
                    Comparator.comparing(AttributeGroup::getTitle, Comparator.nullsLast(Comparator.naturalOrder()))),
                Collectors.mapping(Function.identity(),
                    Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(Attribute::getLabel))))));
    }

    /**
     * Wrapper class needed for the additional settings, so that it can be reset correctly.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public static final class AdditionalSettings implements NodeParameters {

        /**
         * Default constructor.
         */
        public AdditionalSettings() {
            this.m_attributes = new HashMap<>();
        }

        /**
         * @param attributes default values
         */
        public AdditionalSettings(final Map<String, Object> attributes) {
            this.m_attributes = attributes;
        }

        interface AttributesRef extends Modification.Reference {

        }

        /**
         * Attribute values.
         */
        @Widget(title = "Additional settings", description = """
                This tab allows you to define KNIME framework properties such as connection handling, advanced SQL \
                dialect settings or logging options. The available properties depend on the selected database type \
                and driver.
                For more information about the supported parameters see the <a href="https://docs.knime.com/latest/\
                db_extension_guide/index.html#advanced_tab">KNIME Database Extension Guide.</a>
                """)
        @DotToDashMapKeyConverter
        @Modification.WidgetReference(AttributesRef.class)
        public Map<String, Object> m_attributes;

        /**
         * Modification to add the correct {@link DynamicSettingsWidget} to the attributes.
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        public abstract static class AdditionalSettingsModification implements Modification.Modifier {

            @Override
            public void modify(final WidgetGroupModifier group) {
                group.find(AttributesRef.class).addAnnotation(DynamicSettingsWidget.class)
                    .withValue(getDialogProvider()).modify();
            }

            /**
             * @return the dialog provider class.
             */
            protected abstract Class<? extends DynamicSettingsWidget.ImperativeDialogProvider> getDialogProvider();
        }
    }
}
