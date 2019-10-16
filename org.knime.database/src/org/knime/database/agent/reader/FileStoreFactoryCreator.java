/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */
package org.knime.database.agent.reader;

import org.knime.core.data.filestore.FileStoreFactory;
import org.knime.core.node.ExecutionContext;

/**
 * Interface that allows to create {@link FileStoreFactory} with different factory name prefixes.
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.1
 */
public interface FileStoreFactoryCreator {

    /**
     * Creates a not in workflow {@link FileStoreFactoryCreator}.
     * @return {@link FileStoreFactoryCreator} that creates new not in workflow {@link FileStoreFactory} instances.
     */
    static FileStoreFactoryCreator createNotInWorkflowCreator() {
        return new FileStoreFactoryCreator() {

            @Override
            public FileStoreFactory create(final String prefix) {
                return FileStoreFactory.createNotInWorkflowFileStoreFactory(prefix);
            }
        };
    }

    /**
     * Creates a {@link FileStoreFactoryCreator} that uses the given {@link ExecutionContext} to create a new
     * {@link FileStoreFactory} on request.
     * @param exec {@link ExecutionContext} used to create new {@link FileStoreFactory} instances
     * @return {@link FileStoreFactoryCreator}
     */
    static FileStoreFactoryCreator createFileStoreFactoryCreator(final ExecutionContext exec) {
        return new FileStoreFactoryCreator() {

            @Override
            public FileStoreFactory create(final String prefix) {
                return FileStoreFactory.createFileStoreFactory(exec, prefix);
            }
        };
    }

    /**
     * Creates a new {@link FileStoreFactory} that appends the given prefix whenever a FileStore is created.
     *
     * @param prefix prefix to use when creating a new {@link FileStoreFactory}
     * @return {@link FileStoreFactory} that uses the given prefix
     */
    FileStoreFactory create(String prefix);
}
