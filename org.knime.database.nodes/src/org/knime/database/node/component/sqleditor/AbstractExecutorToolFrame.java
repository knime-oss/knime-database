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
package org.knime.database.node.component.sqleditor;

import java.util.Collection;
import java.util.function.Consumer;

import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.node.component.sqleditor.completion.AutoCompletionResolver;
import org.knime.database.node.component.sqleditor.fragment.FlowVariableFragment;
import org.knime.database.node.component.sqleditor.fragment.MetadataBrowserFragment;

/**
 * Abstract class that creates a tool-frame with a DB metadata browser and a panel to select a flow variable.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public abstract class AbstractExecutorToolFrame extends AbstractToolFrame {

    private final MetadataBrowserFragment m_metadataBrowser;

    private final FlowVariableFragment m_flowVariables;

    /**
     * Constructor for {@code DBExecutorToolFrame}.
     *
     * @param onValueSelection the function to be called on selecting value
     * @param completionResolver the object to manage the SQL text editor auto-completions
     */
    public AbstractExecutorToolFrame(final Consumer<String> onValueSelection,
        final AutoCompletionResolver completionResolver) {

        m_metadataBrowser =
            new MetadataBrowserFragment(onValueSelection, completionResolver::refreshDatabaseSchemaCompletions);
        completionResolver.setMetadataAutoCompletable(m_metadataBrowser);

        m_flowVariables = new FlowVariableFragment(onValueSelection);

        completionResolver.registerAutoCompletable(m_flowVariables);
    }

    /**
     * Gets the {@link MetadataBrowserFragment}.
     *
     * @return the metadataBrowser
     */
    protected MetadataBrowserFragment getMetadataBrowser() {
        return m_metadataBrowser;
    }

    /**
     * Gets the {@link FlowVariableFragment}.
     *
     * @return the flowVariables
     */
    protected FlowVariableFragment getFlowVariables() {
        return m_flowVariables;
    }

    @Override
    public void cancelExecutingOperations() {
        m_metadataBrowser.cancelExecutingOperations();
    }

    /**
     * Sets the {@code DBSQLDialect} and the {@code DBSQLDialectParameters} objects.
     *
     * @param dialect the {@link DBSQLDialect} object
     */
    public void setSQLDialect(final DBSQLDialect dialect) {
        m_metadataBrowser.setSQLDialect(dialect);
    }

    /**
     * Sets the {@code DBMetadataReader} object.
     *
     * @param metadataReader the latest {@link DBMetadataReader}
     */
    public void setMetadataReader(final DBMetadataReader metadataReader) {
        m_metadataBrowser.setMetadataReader(metadataReader);
    }

    /**
     * Sets the external to KNIME mapping configuration supplier.
     *
     * @param externalToKnimeSupplier the configuration supplier that contains the data type mapping rules
     */
    public void setDataTypeMapping(final DBDataTypeMappingConfigurationSupplier externalToKnimeSupplier) {
        m_metadataBrowser.setDataTypeMapping(externalToKnimeSupplier);
    }

    /**
     * Updates flow variables.
     *
     * @param flowVariables a collection of {@link FlowVariable} objects
     */
    public void updateFlowVariables(final Collection<FlowVariable> flowVariables) {
        m_flowVariables.updateFlowVariables(flowVariables);
    }

}
