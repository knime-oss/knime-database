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
 *   Oct 21, 2025 (Paul Baernreuther): created
 */
package org.knime.database.node.io.load.node;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.defaultdialog.NodeParametersUtil;
import org.knime.core.webui.node.dialog.defaultdialog.dataservice.dbtablechooser.DBTableChooserDataService.DBTableAdapterProvider;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.ClassIdStrategy;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.DefaultClassIdStrategy;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.DynamicParameters;
import org.knime.core.webui.node.dialog.defaultdialog.internal.widget.PersistWithin.PersistEmbedded;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.node.io.load.DBLoaderNode2;
import org.knime.database.node.io.load.DBLoaderNode2Factory;
import org.knime.database.node.io.load.DBLoaderNodeRegistry2;
import org.knime.database.node.io.load.DBLoaderParameters;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.node.util.PortObjectSpecHelper;
import org.knime.database.node.webui.dbbrowser.AbstractDBTableAdapter;
import org.knime.database.port.AbstractDBPortObject;
import org.knime.database.port.DBPortObject;
import org.knime.database.session.DBSessionSummary;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.migration.ConfigMigration;
import org.knime.node.parameters.migration.Migrate;
import org.knime.node.parameters.migration.Migration;
import org.knime.node.parameters.migration.NodeParametersMigration;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.StateProvider.StateProviderInitializer;
import org.knime.node.parameters.updates.ValueProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.message.TextMessage;
import org.knime.node.parameters.widget.message.TextMessage.Message;
import org.knime.node.parameters.widget.message.TextMessage.MessageType;

/**
 * Top-level wrapper parameters that load the dialog via the DBLoaderRegistry2.
 *
 * @author Paul Baernreuther
 */
@SuppressWarnings({"restriction", "rawtypes"})
@DBTableAdapterProvider(value = DBLoaderNodeParameters.DBLoaderDBTableAdapter.class, allowViews = false)
public class DBLoaderNodeParameters implements NodeParameters {

    static final DBLoaderNodeRegistry2 REGISTRY = DBLoaderNodeRegistry2.getInstance();

    static DBLoaderNode2 toLoaderNode2(final DBLoaderNode2Factory<?, ?> factory) {
        return factory.get();
    }

    @ValueProvider(DBTypeProvider.class)
    @Migrate(loadDefaultIfAbsent = true)
    String m_dbType;

    private static final class DBTypeProvider implements StateProvider<String> {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeAfterOpenDialog();
        }

        @Override
        public String computeState(final NodeParametersInput parametersInput) throws StateComputationFailureException {
            return getDBTypeOrPass(parametersInput).getId();
        }

    }

    @DynamicParameters(DBLoaderParametersProvider.class)
    @PersistEmbedded
    @ValueReference(LoaderParametersSelfReference.class)
    @Migration(LoadFromBeforeWebUIMigration.class)
    DBLoaderParameters m_dbLoaderParameters;

    private static final class LoadFromBeforeWebUIMigration implements NodeParametersMigration<DBLoaderParameters> {

        @Override
        public List<ConfigMigration<DBLoaderParameters>> getConfigMigrations() {
            return List.of(ConfigMigration.builder(LoadFromBeforeWebUIMigration::migrate)
                .withMatcher(LoadFromBeforeWebUIMigration::match).build());
        }

        private static DBLoaderParameters migrate(final NodeSettingsRO settings) throws InvalidSettingsException {
            if (!settings.containsKey("dbType")) {
                return null;
            }
            final var dbTypeId = settings.getString("dbType");
            final var dbType = DBTypeRegistry.getInstance().getRegisteredDBType(dbTypeId)
                .orElseThrow(() -> new InvalidSettingsException("No DBType is registered for id: " + dbTypeId));
            final var loaderNode = REGISTRY.getImplementation(dbType);
            if (loaderNode == null) {
                throw new InvalidSettingsException(
                    "Loading data from the selected database type (" + dbType.getName() + ") is not supported.");
            }
            final var parameterClass = loaderNode.getParametersClass();
            if (parameterClass == null) {
                return null;
            }
            return NodeParametersUtil.loadSettings(settings, parameterClass);
        }

        private static boolean match(final NodeSettingsRO settings) {
            return !settings.containsKey("@class");
        }

    }

    interface LoaderParametersSelfReference extends ParameterReference<DBLoaderParameters> {
    }

    @SuppressWarnings("unchecked")
    private static final class DBLoaderParametersProvider
        implements DynamicParameters.DynamicParametersProvider<DBLoaderParameters> {

        static final List<Class<? extends DBLoaderParameters>> PARAMETER_CLASSES = new ArrayList<>();

        private Supplier<DBLoaderParameters> m_currentValue;
        static {
            final var loaderNodes =
                REGISTRY.getImplementations().values().stream().map(DBLoaderNodeParameters::toLoaderNode2).toList();
            for (final DBLoaderNode2 loaderNode : loaderNodes) {
                final var clazz = loaderNode.getParametersClass();
                if (clazz != null) {
                    PARAMETER_CLASSES.add(clazz);
                }
            }
        }

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeAfterOpenDialog();
            m_currentValue = initializer.getValueSupplier(LoaderParametersSelfReference.class);
        }

        @Override
        public ClassIdStrategy<DBLoaderParameters> getClassIdStrategy() {
            return new DefaultClassIdStrategy<>(PARAMETER_CLASSES);
        }

        @Override
        public DBLoaderParameters computeParameters(final NodeParametersInput parametersInput)
            throws StateComputationFailureException {
            final var parameterClass = getLoaderParametersClassOrPass(parametersInput);
            final var currentValue = m_currentValue.get();
            if (currentValue != null && parameterClass.isInstance(currentValue)) {
                return currentValue;
            }
            return NodeParametersUtil.createSettings(parameterClass, parametersInput);
        }

    }

    /**
     * Load the last port spec as {@link AbstractDBPortObject}.
     */
    public static final class DBLoaderDBTableAdapter extends AbstractDBTableAdapter {

        DBLoaderDBTableAdapter(final Supplier<PortObjectSpec[]> specsSupplier) {
            super(specsSupplier);
        }

        @Override
        protected Optional<AbstractDBPortObject> getInPortSpec(final PortObjectSpec[] specs) {
            if (specs.length == 0) {
                return Optional.empty();
            }
            return Optional.ofNullable((AbstractDBPortObject)getDBSpec(specs));
        }
    }

    @TextMessage(ConnectionErrorMessageProvider.class)
    Void m_messageErrorConnection;

    private static final class ConnectionErrorMessageProvider extends InitialErrorMessageProvider {

        ConnectionErrorMessageProvider() {
            super(DBLoaderNodeParameters::getSessionSummary, "Error connecting to database.");
        }

    }

    @TextMessage(DBNotSupportedMessageProvider.class)
    Void m_messageDatabaseNotSupported;

    private static final class DBNotSupportedMessageProvider extends InitialErrorMessageProvider {

        DBNotSupportedMessageProvider() {
            super(DBLoaderNodeParameters::getLoaderNode, "Database not supported.");
        }

    }

    @TextMessage(ModernLoaderParametersNotSupported.class)
    Void m_modernLoaderParametersNotSupported;

    private static final class ModernLoaderParametersNotSupported extends InitialErrorMessageProvider {
        ModernLoaderParametersNotSupported() {
            super(DBLoaderNodeParameters::getLoaderParametersClass, "Loader parameters not supported.");
        }

    }

    interface FallibleInputConsumer {
        void accept(NodeParametersInput input)
            throws InvalidSettingsException, NotConfigurableException, StateComputationFailureException;
    }

    private abstract static class InitialErrorMessageProvider implements StateProvider<Optional<TextMessage.Message>> {

        private final FallibleInputConsumer m_action;

        private final String m_messageTitle;

        InitialErrorMessageProvider(final FallibleInputConsumer action, final String messageTitle) {
            m_action = action;
            m_messageTitle = messageTitle;
        }

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeAfterOpenDialog();
        }

        @Override
        public Optional<Message> computeState(final NodeParametersInput parametersInput)
            throws StateComputationFailureException {
            try {
                m_action.accept(parametersInput);
                return Optional.empty();
            } catch (InvalidSettingsException | NotConfigurableException ex) {
                final var message = new Message(m_messageTitle, ex.getMessage(), MessageType.ERROR);
                return Optional.of(message);
            }
        }

    }

    private static Class<? extends DBLoaderParameters>
        getLoaderParametersClassOrPass(final NodeParametersInput paramsInput) throws StateComputationFailureException {
        try {
            return getLoaderParametersClass(paramsInput);
        } catch (InvalidSettingsException ex) {
            throw new StateComputationFailureException();
        }
    }

    private static Class<? extends DBLoaderParameters> getLoaderParametersClass(final NodeParametersInput paramsInput)
        throws InvalidSettingsException, StateComputationFailureException {
        final var loaderNode = getLoaderNodeOrPass(paramsInput);
        final var parameterClass = loaderNode.getParametersClass();
        if (parameterClass == null) {
            final var dbType = getDBTypeOrPass(paramsInput);
            throw new InvalidSettingsException(String.format(
                "The loader implementation of the selected database type (%s) does not support any modern parameters.",
                dbType.getName()));
        }
        return parameterClass;
    }

    private static DBLoaderNode2<?, ?> getLoaderNodeOrPass(final NodeParametersInput paramsInput)
        throws StateComputationFailureException {
        try {
            return getLoaderNode(paramsInput);
        } catch (InvalidSettingsException ex) {
            throw new StateComputationFailureException();
        }
    }

    private static DBLoaderNode2<?, ?> getLoaderNode(final NodeParametersInput paramsInput)
        throws InvalidSettingsException, StateComputationFailureException {
        final DBType dbType = getDBTypeOrPass(paramsInput);
        final var loaderNode =
            REGISTRY.getImplementations().containsKey(dbType) ? REGISTRY.getImplementation(dbType) : null;
        if (loaderNode == null) {
            throw new InvalidSettingsException(
                "Loading data from the selected database type (" + dbType.getName() + ") is not supported.");
        }
        return loaderNode;
    }

    private static DBType getDBTypeOrPass(final NodeParametersInput paramsInput)
        throws StateComputationFailureException {
        try {
            return getDBType(paramsInput);
        } catch (InvalidSettingsException ex) {
            throw new StateComputationFailureException();
        }
    }

    private static DBType getDBType(final NodeParametersInput paramsInput)
        throws InvalidSettingsException, StateComputationFailureException {
        return getSessionSummaryOrPass(paramsInput).getDBType();
    }

    private static DBSessionSummary getSessionSummaryOrPass(final NodeParametersInput paramsInput)
        throws StateComputationFailureException {
        try {
            return getSessionSummary(paramsInput);
        } catch (InvalidSettingsException | NotConfigurableException ex) {
            throw new StateComputationFailureException();
        }
    }

    private static DBSessionSummary getSessionSummary(final NodeParametersInput paramsInput)
        throws NotConfigurableException, InvalidSettingsException {
        return DBNodeDialogHelper.getDBSessionSummary(getDBSpec(paramsInput), true);
    }

    private static DBPortObject getDBSpec(final NodeParametersInput paramsInput) throws InvalidSettingsException {
        final var inSpecs = paramsInput.getInPortSpecs();
        return PortObjectSpecHelper.asDBPortObject(getDBSpec(inSpecs), true, false);
    }

    private static PortObjectSpec getDBSpec(final PortObjectSpec[] inSpecs) {
        final var index = DBLoaderNodeModel2.getDBIdx(inSpecs.length);
        return inSpecs[index];
    }

}
