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

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import org.knime.base.data.aggregation.dialogutil.type.DataTypeNameSorter;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.DataTypeRegistry;
import org.knime.core.data.collection.ListCell;
import org.knime.core.data.collection.SetCell;
import org.knime.database.DBType;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeParameters.DBTypeProvider;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeParameters.RegexOrWildcard;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.array.ArrayWidget;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.choices.ChoicesProvider;
import org.knime.node.parameters.widget.choices.DataTypeChoicesProvider;
import org.knime.node.parameters.widget.choices.ValueSwitchWidget;

/**
 * The parameters for the "Dynamic type" settings used in the {@link DBTableCreate3NodeParameters}.
 *
 * @author Robin Gerling
 */
public class DynamicTypeParameters implements NodeParameters {

    static final class NameBasedMappingParameters implements NodeParameters {

        NameBasedMappingParameters() {
        }

        NameBasedMappingParameters(final String namePattern, final RegexOrWildcard filterType, final String sqlType,
            final boolean notNull) {
            m_namePattern = namePattern;
            m_filterType = filterType;
            m_sqlType = sqlType;
            m_notNull = notNull;
        }

        @Widget(title = "Name pattern", description = "The name pattern of the columns.")
        String m_namePattern = ".*";

        @Widget(title = "Pattern type", description = "Choose how the match columns.")
        @ValueSwitchWidget
        RegexOrWildcard m_filterType = RegexOrWildcard.REGEX;

        @Widget(title = "SQL type", description = "The SQL type that should be mapped to the columns.")
        // TODO: UIEXT-2992: Enable sql type suggestions.
        //@ChoicesProvider(SQLTypeChoicesProvider.class)
        String m_sqlType = "varchar(255)";

        @Widget(title = "Not null", description = "If checked, the column cannot be null.")
        boolean m_notNull = true;

    }

    static final class TypeBasedMappingParameters implements NodeParameters {

        TypeBasedMappingParameters() {
        }

        TypeBasedMappingParameters(final DataType knimeType, final String sqlType, final boolean notNull) {
            m_knimeType = knimeType;
            m_sqlType = sqlType;
            m_notNull = notNull;
        }

        @Widget(title = "KNIME type", description = "KNIME type the columns should be mapped from.")
        @ChoicesProvider(KnimeTypeProvider.class)
        @ValueReference(KnimeTypeRef.class)
        DataType m_knimeType;

        @Widget(title = "SQL type", description = "The SQL type that should be mapped to the columns.")
        // TODO: UIEXT-2992: Enable sql type suggestions.
        // @ChoicesProvider(KnimeSQLTypeProvider.class)
        String m_sqlType = "varchar(255)";

        @Widget(title = "Not null", description = "If checked, the column cannot be null.")
        boolean m_notNull = true;

        interface KnimeTypeRef extends ParameterReference<DataType> {
        }

        static final class KnimeTypeProvider implements DataTypeChoicesProvider {

            private Supplier<Optional<DBType>> m_dbTypeSupplier;

            @Override
            public void init(final StateProviderInitializer initializer) {
                DataTypeChoicesProvider.super.init(initializer);
                m_dbTypeSupplier = initializer.computeFromProvidedState(DBTypeProvider.class);
            }

            @Override
            public List<DataType> choices(final NodeParametersInput context) {
                final var dbType = Optional.ofNullable(m_dbTypeSupplier).map(Supplier::get).orElse(Optional.empty());

                Collection<DataType> basicTypes = dbType
                    .map(t -> DBTypeMappingRegistry.getInstance().getDBTypeMappingService(t).getKnimeSourceTypes())
                    .orElseGet(() -> DataTypeRegistry.getInstance().availableDataTypes());

                Set<DataType> types = new HashSet<>();
                for (DataType type : basicTypes) {
                    addWithCollections(types, type);
                }

                // also add the types from the input spec if available
                Optional<DataTableSpec> spec = context.getInPortSpecs().length == 2
                    ? context.getInPortSpec(0).filter(DataTableSpec.class::isInstance).map(DataTableSpec.class::cast)
                    : Optional.empty();

                spec.ifPresent(s -> {
                    for (DataColumnSpec colSpec : s) {
                        addWithCollections(types, colSpec.getType());
                    }
                });

                List<DataType> typeList = new ArrayList<>(types);
                typeList.sort(DataTypeNameSorter.getInstance());
                return typeList;
            }

            private void addWithCollections(final Set<DataType> target, final DataType type) {
                target.add(type);
                if (!type.isCollectionType()) {
                    target.add(ListCell.getCollectionType(type));
                    target.add(SetCell.getCollectionType(type));
                }
            }
        }

        // TODO: UIEXT-2992: Enable sql type suggestions.
        //        static final class KnimeSQLTypeProvider extends AbstractTypeChoicesProvider {
        //
        //            private Supplier<DataType> m_knimeType;
        //
        //            @Override
        //            public void init(final StateProviderInitializer initializer) {
        //                m_knimeType = initializer.computeFromValueSupplier(KnimeTypeRef.class);
        //                super.init(initializer);
        //            }
        //
        //            @Override
        //            protected Stream<SQLType> getSQLTypeChoices(final DBTypeMappingService<?, ?> mapping) {
        //                return mapping.getSQLTypes(m_knimeType.get()).stream();
        //            }
        //
        //        }

    }

    static final String NAME_BASED_TITLE = "Name-based SQL type mapping";

    static final String NAME_BASED_DESCRIPTION = """
            <p>
                In the Name-Based SQL Type Mapping, a user can define the default SQL type mapping for a set of \
                columns based on the column names. Use the "Add" button to add a new row containing the name \
                pattern of the columns that should be mapped. The name pattern can either be a string with \
                wildcard or a regular expression. The mappings defined in the <b>Name-Based SQL Type Mapping</b> \
                have a <b>higher priority</b> than the mappings defined in the KNIME-Based SQL Type Mapping.
            </p>
            """;

    static final String TYPE_BASED_TITLE = "KNIME-Based SQL type mapping";

    static final String TYPE_BASED_DESCRIPTION = """
            <p>
                In the KNIME-Based SQL Type Mapping, a user can define the default SQL type mapping based on KNIME \
                data type. The mappings defined in the <b>KNIME-Based SQL Type Mapping</b> have a \
                <b>lower priority</b> than the mappings defined in the Name-Based SQL Type Mapping.
            </p>
            """;

    @Section(title = NAME_BASED_TITLE, description = NAME_BASED_DESCRIPTION)
    interface NameSection {
    }

    @Section(title = TYPE_BASED_TITLE, description = TYPE_BASED_DESCRIPTION)
    @After(NameSection.class)
    interface TypeSection {
    }

    @Widget(title = NAME_BASED_TITLE, description = NAME_BASED_DESCRIPTION)
    @ArrayWidget
    @Layout(NameSection.class)
    NameBasedMappingParameters[] m_nameBasedMapping = new NameBasedMappingParameters[0];

    @Widget(title = TYPE_BASED_TITLE, description = TYPE_BASED_DESCRIPTION)
    @ArrayWidget
    @Layout(TypeSection.class)
    TypeBasedMappingParameters[] m_knimeBasedMapping = new TypeBasedMappingParameters[0];

    interface DynamicTypeParametersRef extends ParameterReference<DynamicTypeParameters> {
    }

}
