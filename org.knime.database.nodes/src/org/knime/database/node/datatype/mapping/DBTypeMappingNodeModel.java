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
 *   Oct 14, 2018 (Mor Kalla): created
 */
package org.knime.database.node.datatype.mapping;

import java.sql.SQLType;
import java.util.ArrayList;
import java.util.List;

import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Node model class for the database type mapping node.
 *
 * @author Mor Kalla
 */
public class DBTypeMappingNodeModel extends DBNodeModel {

    /**
     * Constructs a {@link DBTypeMappingNodeModel} object.
     */
    protected DBTypeMappingNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE});
    }

    private final SettingsModelDatabaseDataTypeMapping m_config = new SettingsModelDatabaseDataTypeMapping(
        "external_to_knime_mapping", DataTypeMappingDirection.EXTERNAL_TO_KNIME, true);

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DBDataPortObjectSpec dbPortSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[0]);

        final DBSession session = dbPortSpec.getDBSession();

        m_config.setDBType(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> outputConfiguration =
            getExternalToKnimeConfiguration(dbPortSpec.getExternalToKnimeTypeMapping());

        return new PortObjectSpec[]{DBDataPortObjectSpec.create(session.getID(),
            dbPortSpec.getKnimeToExternalTypeMapping(), outputConfiguration, dbPortSpec::getData)};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        final DBDataPortObject dbPortObject = (DBDataPortObject)inObjects[0];

        final DataTypeMappingConfiguration<SQLType> outputConfiguration =
            getExternalToKnimeConfiguration(dbPortObject.getExternalToKnimeTypeMapping());

        return new PortObject[]{new DBDataPortObject(dbPortObject.getDBSession().getID(),
            dbPortObject.getKnimeToExternalTypeMapping(), outputConfiguration, dbPortObject.getData())};
    }

    private DataTypeMappingConfiguration<SQLType>
        getExternalToKnimeConfiguration(final DataTypeMappingConfiguration<SQLType> inputConfiguration) {

        final DataTypeMappingConfiguration<SQLType> userConfiguration = m_config.getDataTypeMappingConfiguration();

        final DataTypeMappingConfiguration<SQLType> outputConfiguration =
            m_config.getDataTypeMappingRegistry().createMappingConfiguration(m_config.getDataTypeMappingDirection());

        mergeTypeRulesIntoOutputConfig(inputConfiguration, userConfiguration, outputConfiguration);
        mergeNameRulesIntoOutputConfig(inputConfiguration, userConfiguration, outputConfiguration);
        return outputConfiguration;
    }

    private static void mergeTypeRulesIntoOutputConfig(final DataTypeMappingConfiguration<SQLType> inputConfiguration,
        final DataTypeMappingConfiguration<SQLType> userConfiguration,
        final DataTypeMappingConfiguration<SQLType> outputConfiguration) {
        final List<DataTypeMappingConfiguration<SQLType>.Rule> inputTypeRules = inputConfiguration.getTypeRules();

        final List<DataTypeMappingConfiguration<SQLType>.Rule> userTypeRules = userConfiguration.getTypeRules();

        final List<SQLType> addedRules = new ArrayList<>();

        for (final DataTypeMappingConfiguration<SQLType>.Rule rule : inputTypeRules) {
            if (userTypeRules.contains(rule)) {
                addTypeRule(outputConfiguration, userTypeRules.get(userTypeRules.indexOf(rule)));
                addedRules.add(rule.getExternalType());
            } else {
                addTypeRule(outputConfiguration, rule);
            }
        }

        for (final DataTypeMappingConfiguration<SQLType>.Rule rule : userTypeRules) {
            if (!addedRules.contains(rule.getExternalType())) {
                addTypeRule(outputConfiguration, rule);
            }
        }
    }

    private static void mergeNameRulesIntoOutputConfig(final DataTypeMappingConfiguration<SQLType> inputConfiguration,
        final DataTypeMappingConfiguration<SQLType> userConfiguration,
        final DataTypeMappingConfiguration<SQLType> outputConfiguration) {
        final List<DataTypeMappingConfiguration<SQLType>.Rule> inputNameRules = inputConfiguration.getNameRules();

        final List<DataTypeMappingConfiguration<SQLType>.Rule> userNameRules =
            userConfiguration.getNameRules();

        final List<DataTypeMappingConfiguration<SQLType>.Rule> addedRules = new ArrayList<>();

        for (final DataTypeMappingConfiguration<SQLType>.Rule rule : inputNameRules) {
            if (userNameRules.contains(rule)) {
                addNameRule(outputConfiguration, userNameRules.get(userNameRules.indexOf(rule)));
                addedRules.add(rule);
            } else {
                addNameRule(outputConfiguration, rule);
            }
        }

        for (final DataTypeMappingConfiguration<SQLType>.Rule rule : userNameRules) {
            if (!addedRules.contains(rule)) {
                addNameRule(outputConfiguration, rule);
            }
        }
    }

    private static void addNameRule(final DataTypeMappingConfiguration<SQLType> outputConfiguration,
        final DataTypeMappingConfiguration<SQLType>.Rule rule) {
        if (rule.isValid()) {
            outputConfiguration.addRule(rule.getColumnName(), rule.isRegex(), rule.getConverterFactory());
        } else {
            outputConfiguration.addInvalidRule(rule.getColumnName(), rule.isRegex(), rule.getIntermediateType(),
                rule.getKnimeType());
        }
    }

    private static void addTypeRule(final DataTypeMappingConfiguration<SQLType> outputConfiguration,
        final DataTypeMappingConfiguration<SQLType>.Rule rule) {
        if (rule.isValid()) {
            outputConfiguration.addRule(rule.getProductionPath());
        } else {
            outputConfiguration.addInvalidRule(rule.getExternalType(), rule.getIntermediateType(), rule.getKnimeType());
        }
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_config.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadSettingsFrom(settings);
    }

}
