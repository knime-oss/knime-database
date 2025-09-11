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

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

import org.knime.core.webui.node.dialog.defaultdialog.persistence.booleanhelpers.DoNotPersistBoolean;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.node.utility.tablecreator3.BaseColumnsParameters.ColumnsParameters;
import org.knime.database.node.utility.tablecreator3.BaseColumnsParameters.DisabledColumnsParameters;
import org.knime.database.node.utility.tablecreator3.BaseKeysParameters.DisabledKeysParameters.DisabledKeysParametersModifier;
import org.knime.database.node.utility.tablecreator3.BaseKeysParameters.KeysParameters.KeysParametersModifier;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeParameters.AlwaysPredicate;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeParameters.ColumnsRef;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeParameters.DisabledColumnsProvider;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.persistence.Persistor;
import org.knime.node.parameters.updates.Effect;
import org.knime.node.parameters.updates.Effect.EffectType;
import org.knime.node.parameters.updates.EffectPredicate;
import org.knime.node.parameters.updates.EffectPredicateProvider;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.choices.ChoicesProvider;
import org.knime.node.parameters.widget.choices.StringChoicesProvider;

/**
 * The parameters for the "*Keys*" settings used in the {@link DBTableCreate3NodeParameters}.
 */
@SuppressWarnings("restriction")
abstract class BaseKeysParameters implements NodeParameters {

    BaseKeysParameters() {
    }

    BaseKeysParameters(final String name, final String[] column, final boolean primary) {
        m_keyName = name;
        m_keyColumn = column;
        m_primaryKey = primary;
    }

    @Widget(title = "Key name", description = "The name of the key.")
    String m_keyName = "";

    @Widget(title = "Key column", description = "The columns used to define the key.")
    @Modification.WidgetReference(KeyColumnRef.class)
    String[] m_keyColumn = new String[0];

    @Widget(title = "Primary key", description = "If checked, the key is a primary key. Otherwise, it is a unique key.")
    @Modification.WidgetReference(PrimaryKeyRef.class)
    boolean m_primaryKey;

    interface KeyColumnRef extends Modification.Reference {
    }

    interface PrimaryKeyRef extends Modification.Reference {
    }

    @Modification(KeysParametersModifier.class)
    static final class KeysParameters extends BaseKeysParameters {

        KeysParameters() {
        }

        KeysParameters(final String name, final String[] column, final boolean primary) {
            super(name, column, primary);
        }

        static final class KeysParametersModifier implements Modification.Modifier {
            @Override
            public void modify(final Modification.WidgetGroupModifier group) {
                group.find(KeyColumnRef.class) //
                    .addAnnotation(ChoicesProvider.class) //
                    .withValue(KeyColumnsProvider.class) //
                    .modify();
                group.find(PrimaryKeyRef.class) //
                    .addAnnotation(ValueReference.class) //
                    .withValue(IsPrimaryKeyValueReference.class) //
                    .modify();
                group.find(PrimaryKeyRef.class) //
                    .addAnnotation(Effect.class) //
                    .withProperty("type", EffectType.DISABLE) //
                    .withProperty("predicate", DisablePrimaryKeyField.class) //
                    .modify();
            }
        }

        @Persistor(DoNotPersistBoolean.class)
        @ValueProvider(HasPrimaryKeyValueProvider.class)
        @ValueReference(HasPrimaryKeyValueReference.class)
        boolean m_hasPrimaryKey;

        private static final class IsPrimaryKeyValueReference implements ParameterReference<Boolean> {
        }

        private static final class HasPrimaryKeyValueReference implements ParameterReference<Boolean> {
        }

        private static final class DisablePrimaryKeyField implements EffectPredicateProvider {
            @Override
            public EffectPredicate init(final PredicateInitializer i) {
                return i.getBoolean(HasPrimaryKeyValueReference.class).isTrue()
                    .and(i.getBoolean(IsPrimaryKeyValueReference.class).isFalse());
            }
        }

        private static final class KeyColumnsProvider implements StringChoicesProvider {

            private Supplier<ColumnsParameters[]> m_columns;

            @Override
            public void init(final StateProviderInitializer initializer) {
                m_columns = initializer.computeFromValueSupplier(ColumnsRef.class);
                StringChoicesProvider.super.init(initializer);
            }

            @Override
            public List<String> choices(final NodeParametersInput context) {
                return Arrays.stream(m_columns.get()).map(s -> s.m_columnName).toList();
            }
        }

        private static final class HasPrimaryKeyValueProvider implements StateProvider<Boolean> {

            private Supplier<KeysParameters[]> m_keysParametersSupplier;

            private Supplier<Boolean> m_hasPrimaryKeySupplier;

            @Override
            public void init(final StateProviderInitializer initializer) {
                initializer.computeBeforeOpenDialog();
                m_keysParametersSupplier = initializer.computeFromValueSupplier(KeysRef.class);
                m_hasPrimaryKeySupplier = initializer.getValueSupplier(HasPrimaryKeyValueReference.class);

            }

            @Override
            public Boolean computeState(final NodeParametersInput parametersInput)
                throws StateComputationFailureException {
                final var newHasPrimaryKey =
                    Arrays.stream(m_keysParametersSupplier.get()).anyMatch(keysSetting -> keysSetting.m_primaryKey);
                if (m_hasPrimaryKeySupplier.get() == newHasPrimaryKey) {
                    throw new StateComputationFailureException();
                }
                return newHasPrimaryKey;
            }

        }

        interface KeysRef extends ParameterReference<KeysParameters[]> {
        }
    }

    @Modification(DisabledKeysParametersModifier.class)
    @Effect(type = EffectType.DISABLE, predicate = AlwaysPredicate.class)
    static final class DisabledKeysParameters extends BaseKeysParameters {

        DisabledKeysParameters() {
        }

        DisabledKeysParameters(final String name, final String[] column, final boolean primary) {
            super(name, column, primary);
        }

        static final class DisabledKeysParametersModifier implements Modification.Modifier {
            @Override
            public void modify(final Modification.WidgetGroupModifier group) {
                group.find(KeyColumnRef.class) //
                    .addAnnotation(ChoicesProvider.class) //
                    .withValue(DisabledKeyColumnsProvider.class) //
                    .modify();
            }
        }

        private static final class DisabledKeyColumnsProvider implements StringChoicesProvider {

            private Supplier<DisabledColumnsParameters[]> m_disabledColumns;

            @Override
            public void init(final StateProviderInitializer initializer) {
                m_disabledColumns = initializer.computeFromProvidedState(DisabledColumnsProvider.class);
                StringChoicesProvider.super.init(initializer);
            }

            @Override
            public List<String> choices(final NodeParametersInput context) {
                return Arrays.stream(m_disabledColumns.get()).map(s -> s.m_columnName).toList();
            }
        }
    }
}
