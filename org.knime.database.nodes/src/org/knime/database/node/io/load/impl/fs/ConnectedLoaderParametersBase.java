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
 *   Oct 24, 2025 (Paul Baernreuther): created
 */
package org.knime.database.node.io.load.impl.fs;

import java.util.Optional;

import org.knime.base.node.io.filehandling.webui.FileSystemPortConnectionUtil;
import org.knime.core.webui.node.dialog.defaultdialog.internal.file.FileSelectionWidget;
import org.knime.core.webui.node.dialog.defaultdialog.internal.file.FileSystemOption;
import org.knime.core.webui.node.dialog.defaultdialog.internal.file.SingleFileSelectionMode;
import org.knime.core.webui.node.dialog.defaultdialog.internal.file.WithFileSystem;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.WidgetGroupModifier;
import org.knime.database.node.io.load.impl.fs.ConnectedLoaderParametersWithEnabledField.TargetFolderEnabledRef;
import org.knime.database.node.io.load.parameters.DBLoaderParametersBase;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.Before;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.persistence.legacy.LegacyFileWriterWithCreateMissingFolders;
import org.knime.node.parameters.updates.Effect;
import org.knime.node.parameters.updates.Effect.EffectType;
import org.knime.node.parameters.updates.EffectPredicateProvider;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueProvider;
import org.knime.node.parameters.widget.message.TextMessage;
import org.knime.node.parameters.widget.message.TextMessage.Message;

/**
 * Base class for DB loader parameters that require a file system connection for staging files. Extends
 * {@link DBLoaderParametersBase} with a target folder field.
 *
 * @author Paul Baernreuther
 * @since 5.10
 */
@SuppressWarnings("restriction")
public class ConnectedLoaderParametersBase extends DBLoaderParametersBase {

    /**
     * Marker interface for layout before the target folder field.
     */
    @Before(TargetFolder.class)
    public interface BeforeTargetFolder {
    }

    interface TargetFolder {
    }

    /**
     * Marker interface for layout after the target folder field.
     */
    @After(TargetFolder.class)
    public interface AfterTargetFolder {
    }

    @TextMessage(FileSystemManagedByPortMessage.class)
    @Layout(TargetFolder.class)
    @Modification.WidgetReference(MessageFileSystemManagedByPortRef.class)
    Void m_messageFileSystemManagedByPort;

    interface MessageFileSystemManagedByPortRef extends Modification.Reference {
    }

    static final class FileSystemManagedByPortMessage implements StateProvider<Optional<TextMessage.Message>> {

        private static final String NO_FS_CONNECTION_PORT_TITLE = "No File System Connection Port";

        private static final String NO_FS_CONNECTION_PORT_DESC =
            "Add a file system connection port to choose a target folder.";

        private static final String NO_CONNECTED_FS_TITLE = "No File System Connection";

        private static final String NO_CONNECTED_FS_DESC =
            "No file system connection could be established from the file system input port. "
                + "Execute the upstream node providing the file system connection.";

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeAfterOpenDialog();
        }

        @Override
        public Optional<Message> computeState(final NodeParametersInput parametersInput)
            throws StateComputationFailureException {
            if (!FileSystemPortConnectionUtil.hasFileSystemPort(parametersInput)) {
                return Optional.of(
                    new Message(NO_FS_CONNECTION_PORT_TITLE, NO_FS_CONNECTION_PORT_DESC, TextMessage.MessageType.INFO));
            } else if (FileSystemPortConnectionUtil.hasEmptyFileSystemPort(parametersInput)) {
                return Optional
                    .of(new Message(NO_CONNECTED_FS_TITLE, NO_CONNECTED_FS_DESC, TextMessage.MessageType.INFO));
            }
            return Optional.empty();
        }

    }

    @Layout(TargetFolder.class)
    @Modification(LegacyFileWriterModifier.class)
    @Modification.WidgetReference(TargetFolderRef.class)
    LegacyFileWriterWithCreateMissingFolders m_targetFolder = new LegacyFileWriterWithCreateMissingFolders();

    static final class LegacyFileWriterModifier implements LegacyFileWriterWithCreateMissingFolders.Modifier {

        @Override
        public void modify(final WidgetGroupModifier group) {
            final var fileSelection = findFileSelection(group);
            fileSelection.modifyAnnotation(Widget.class).withProperty("title", "Target Folder")//
                .withProperty("description",
                    "The target folder in the file system connection where the files will be staged to.")
                .modify();
            fileSelection.addAnnotation(FileSelectionWidget.class).withValue(SingleFileSelectionMode.FOLDER).modify();
            fileSelection.addAnnotation(WithFileSystem.class)
                .withValue(new FileSystemOption[]{FileSystemOption.CONNECTED}).modify();
        }

    }

    interface TargetFolderRef extends Modification.Reference {
    }

    /**
     * Use this modifier to enable/disable the target folder field based on some predicate.
     *
     * Can only be attached to a class extending {@link ConnectedLoaderParametersWithEnabledField} class.
     *
     * @author Paul Baernreuther
     */
    public abstract static class TargetFolderModifier implements Modification.Modifier {

        @Override
        public void modify(final WidgetGroupModifier group) {
            if (getEnableTargetFolderClass() != null) {
                group.find(TargetFolderRef.class)//
                    .addAnnotation(Effect.class)//
                    .withProperty("predicate", getEnableTargetFolderClass())//
                    .withProperty("type", EffectType.SHOW)//
                    .modify();

                group.find(MessageFileSystemManagedByPortRef.class)//
                    .addAnnotation(Effect.class)//
                    .withProperty("predicate", getEnableTargetFolderClass())//
                    .withProperty("type", EffectType.SHOW)//
                    .modify();

                group.find(TargetFolderEnabledRef.class)//
                    .modifyAnnotation(ValueProvider.class)//
                    .withValue(getEnableTargetFolderStateProviderClass())//
                    .modify();
            }

        }

        /**
         * The predicate class that enables the target folder field.
         *
         * @return the predicate class
         */
        protected abstract Class<? extends EffectPredicateProvider> getEnableTargetFolderClass();

        /**
         * Needed in addition for legacy reasons: We need to save whether the target folder is enabled or not since this
         * is used to prevent validation in case it is not enabled.
         *
         * @return the state provider providing the enabled state
         */
        protected abstract Class<? extends StateProvider<Boolean>> getEnableTargetFolderStateProviderClass();

    }

}
