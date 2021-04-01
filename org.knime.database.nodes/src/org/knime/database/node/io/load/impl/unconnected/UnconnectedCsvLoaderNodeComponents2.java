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
package org.knime.database.node.io.load.impl.unconnected;

import static java.util.Objects.requireNonNull;

import java.nio.charset.Charset;
import java.util.List;
import java.util.Optional;

import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.database.node.component.dbrowser.DBTableSelectorDialogComponent;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.database.node.component.dbrowser.VariableModelCreator;
import org.knime.database.node.component.format.file.DialogComponentCsvFileFormat;
import org.knime.database.node.component.format.file.SettingsModelCsvFileFormat;
import org.knime.database.node.io.load.DBLoaderNode2.DialogDelegate;
import org.knime.database.node.io.load.node.DBLoaderNodeModel2;

/**
 * Node dialog components and corresponding settings for {@link UnconnectedCsvLoaderNode2}.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.3
 */
public class UnconnectedCsvLoaderNodeComponents2 {

    private final DialogDelegate m_dialogDelegate;

    private final DialogComponentCsvFileFormat m_fileFormatComponent;

    private final SettingsModelCsvFileFormat m_fileFormatModel;

    private final DBTableSelectorDialogComponent m_tableNameComponent;

    private final SettingsModelDBMetadata m_tableNameModel;

    /**
     * Constructs an {@link UnconnectedCsvLoaderNodeComponents2} object.
     *
     * @param dialogDelegate the delegate of the node dialog to create components for.
     */
    public UnconnectedCsvLoaderNodeComponents2(final DialogDelegate dialogDelegate) {
        m_dialogDelegate = requireNonNull(dialogDelegate, "dialogDelegate");
        m_fileFormatModel = createFileFormatModel();
        m_fileFormatComponent = createFileFormatComponent(m_fileFormatModel);
        m_tableNameModel = createTableNameModel();
        m_tableNameComponent = createTableNameComponent(m_tableNameModel, dialogDelegate);
    }

    /**
     * Constructs an {@link UnconnectedCsvLoaderNodeComponents2} object.
     *
     * @param dialogDelegate the delegate of the node dialog to create components for.
     * @param charsets the allowed character set options.
     * @throws NullPointerException if {@code charsets} or any of its elements is {@code null}.
     */
    public UnconnectedCsvLoaderNodeComponents2(final DialogDelegate dialogDelegate, final List<Charset> charsets) {
        m_dialogDelegate = requireNonNull(dialogDelegate, "dialogDelegate");
        m_fileFormatModel = createFileFormatModel();
        m_fileFormatComponent = createFileFormatComponent(m_fileFormatModel, charsets);
        m_tableNameModel = createTableNameModel();
        m_tableNameComponent = createTableNameComponent(m_tableNameModel, dialogDelegate);
    }

    /**
     * Gets the delegate of the node dialog the components have been created for.
     *
     * @return a {@link DialogDelegate} object.
     */
    public DialogDelegate getDialogDelegate() {
        return m_dialogDelegate;
    }

    /**
     * Gets the CSV file format dialog component.
     *
     * @return a {@link DialogComponentCsvFileFormat} object.
     */
    public DialogComponentCsvFileFormat getFileFormatComponent() {
        return m_fileFormatComponent;
    }

    /**
     * Gets the CSV file format settings model.
     *
     * @return a {@link SettingsModelCsvFileFormat} object.
     */
    public SettingsModelCsvFileFormat getFileFormatModel() {
        return m_fileFormatModel;
    }

    /**
     * Gets the database table name dialog component.
     *
     * @return a {@link DBTableSelectorDialogComponent} object.
     */
    public DBTableSelectorDialogComponent getTableNameComponent() {
        return m_tableNameComponent;
    }

    /**
     * Gets the database table name settings model.
     *
     * @return a {@link SettingsModelDBMetadata} object.
     */
    public SettingsModelDBMetadata getTableNameModel() {
        return m_tableNameModel;
    }

    /**
     * Creates the file format component.
     *
     * @param fileFormatModel the already created file format settings model.
     * @return a {@link DialogComponentCsvFileFormat} object.
     */
    protected DialogComponentCsvFileFormat createFileFormatComponent(final SettingsModelCsvFileFormat fileFormatModel) {
        return new DialogComponentCsvFileFormat(fileFormatModel);
    }

    /**
     * Creates the file format component.
     *
     * @param fileFormatModel the already created file format settings model.
     * @param charsets the allowed character set options.
     * @return a {@link DialogComponentCsvFileFormat} object.
     */
    protected DialogComponentCsvFileFormat createFileFormatComponent(final SettingsModelCsvFileFormat fileFormatModel,
        final List<Charset> charsets) {
        return new DialogComponentCsvFileFormat(fileFormatModel, charsets);
    }

    /**
     * Creates the file format settings model.
     *
     * @return a {@link SettingsModelCsvFileFormat} object.
     */
    protected SettingsModelCsvFileFormat createFileFormatModel() {
        return new SettingsModelCsvFileFormat("fileFormat");
    }

    /**
     * Creates the table name component.
     *
     * @param tableNameModel the already created table name settings model.
     * @param delegate {@link DialogDelegate}
     * @return a {@link DBTableSelectorDialogComponent} object.
     */
    protected DBTableSelectorDialogComponent createTableNameComponent(final SettingsModelDBMetadata tableNameModel,
        final DialogDelegate delegate) {
        final Optional<? extends PortsConfiguration> configuration = delegate.getPortsConfiguration();
        final int idx;
        if (configuration.isPresent()) {
            idx = DBLoaderNodeModel2.getDBIdx(configuration.get().getInputPorts().length);
        } else {
            idx = 1;
        }
        return new DBTableSelectorDialogComponent(m_tableNameModel, idx, false, null, "Select a table",
            "Database Metadata Browser", true,
            (VariableModelCreator<String>)(keys, type) -> delegate.getDialog().createFlowVariableModel(keys, type));
    }

    /**
     * Creates the table name settings model.
     *
     * @return a {@link SettingsModelDBMetadata} object.
     */
    protected SettingsModelDBMetadata createTableNameModel() {
        return new SettingsModelDBMetadata("tableName");
    }

}
