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
 *   30 Dec 2025 (chaubold): created
 */
package org.knime.database.node.webui.util;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.node.parameters.persistence.NodeParametersPersistor;

/**
 * Mock type mapping placeholders for database type mappings.
 */
public abstract class MockTypeMapping {
    public static final String CFG_KNIME_TO_EXTERNAL = "knime_to_external_mapping";

    public static final String CFG_EXTERNAL_TO_KNIME = "external_to_knime_mapping";

    private final NodeSettings m_typeMapping;

    protected abstract String getKey();

    protected MockTypeMapping(NodeSettings typeMapping) {
        var key = getKey();
        if (typeMapping == null) {
            typeMapping = new NodeSettings(key);
        }

        if (!typeMapping.getKey().equals(key)) {
            throw new IllegalArgumentException("TypeMapping must have the correct key, got '" + typeMapping.getKey()
                + "', expected '" + key + "'");
        }
        if (!typeMapping.containsKey(MockTypeMappingPersistor.CFG_RULES_KEY)) {
            typeMapping.addNodeSettings(MockTypeMappingPersistor.CFG_RULES_KEY);
        }
        this.m_typeMapping = typeMapping;
    }

    public static final class ExternalToKnimeMockTypeMapping extends MockTypeMapping {
        public ExternalToKnimeMockTypeMapping() {
            super(new NodeSettings(CFG_EXTERNAL_TO_KNIME));
        }

        public ExternalToKnimeMockTypeMapping(final NodeSettings settings) {
            super(settings);
        }

        @Override
        protected String getKey() {
            return CFG_EXTERNAL_TO_KNIME;
        }

    }

    public static final class KnimeToExternalMockTypeMapping extends MockTypeMapping {
        public KnimeToExternalMockTypeMapping() {
            super(new NodeSettings(CFG_KNIME_TO_EXTERNAL));
        }

        public KnimeToExternalMockTypeMapping(final NodeSettings settings) {
            super(settings);
        }

        @Override
        protected String getKey() {
            return CFG_KNIME_TO_EXTERNAL;
        }
    }

    /**
     * Custom persistor for MockTypeMapping that saves/loads an empty NodeSettings object.
     */
    private static abstract class MockTypeMappingPersistor implements NodeParametersPersistor<MockTypeMapping> {

        static final String CFG_RULES_KEY = "name_to_type_mapping_rules";

        protected abstract String getConfigKey();

        protected abstract MockTypeMapping createTypeMapping(NodeSettings settings);

        @Override
        public MockTypeMapping load(final NodeSettingsRO settings) throws InvalidSettingsException {
            // Load empty NodeSettings object from the config key, or create empty one if not present
            var key = getConfigKey();
            if (settings.containsKey(key)) {
                NodeSettings typeMapping;
                typeMapping = (NodeSettings)settings.getNodeSettings(key);
                return createTypeMapping(typeMapping);
            }
            return createTypeMapping(null);
        }

        @Override
        public void save(final MockTypeMapping param, final NodeSettingsWO settings) {
            settings.addNodeSettings(param.m_typeMapping);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{{getConfigKey()}};
        }
    }

    public static final class KnimeToExternalMockTypeMappingPersistor extends MockTypeMappingPersistor {
        @Override
        protected String getConfigKey() {
            return CFG_KNIME_TO_EXTERNAL;
        }

        @Override
        protected MockTypeMapping createTypeMapping(final NodeSettings settings) {
            if (settings == null) {
                return new KnimeToExternalMockTypeMapping();
            } else {
                return new KnimeToExternalMockTypeMapping(settings);
            }
        }
    }

    public static final class ExternalToKnimeMockTypeMappingPersistor extends MockTypeMappingPersistor {
        @Override
        protected String getConfigKey() {
            return CFG_EXTERNAL_TO_KNIME;
        }

        @Override
        protected MockTypeMapping createTypeMapping(final NodeSettings settings) {
            if (settings == null) {
                return new ExternalToKnimeMockTypeMapping();
            } else {
                return new ExternalToKnimeMockTypeMapping(settings);
            }
        }
    }
}