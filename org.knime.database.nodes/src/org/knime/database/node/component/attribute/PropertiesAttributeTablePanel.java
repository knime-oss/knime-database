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
 *   Mar 6, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.component.attribute;

import java.util.Map;
import java.util.Objects;
import java.util.Properties;

import org.knime.core.node.InvalidSettingsException;
import org.knime.database.attribute.Attribute;
import org.knime.database.node.component.PropertiesTablePanel;

/**
 * Panel for displaying the {@link Properties} data of an {@link Attribute} and, if editable, for allowing the addition
 * and removal or rows.
 *
 * @author Noemi Balassa
 */
public class PropertiesAttributeTablePanel extends PropertiesTablePanel {
    private static final long serialVersionUID = 2640051004116730787L;

    private final Attribute<Properties> m_attribute;

    /**
     * Constructs a {@link PropertiesAttributeTablePanel}.
     *
     * @param attribute the {@link Attribute} object whose {@link Properties} data to display in the panel.
     */
    public PropertiesAttributeTablePanel(final Attribute<Properties> attribute) {
        m_attribute = Objects.requireNonNull(attribute, "attribute");
        restoreAttributeData();
    }

    /**
     * Constructs a {@link PropertiesAttributeTablePanel}.
     *
     * @param attribute the {@link Attribute} object whose {@link Properties} data to display in the panel.
     * @param layout the {@linkplain org.knime.database.node.component.PropertiesTablePanel.Layout layout} of the panel.
     */
    public PropertiesAttributeTablePanel(final Attribute<Properties> attribute, final Layout layout) {
        super(layout);
        m_attribute = Objects.requireNonNull(attribute, "attribute");
        restoreAttributeData();
    }

    @Override
    public boolean stopTableCellEditing() {
        return super.stopTableCellEditing() && (!m_attribute.isEditable() || updateAttributeData());
    }

    /**
     * Validates the property keys and values.
     *
     * @throws InvalidSettingsException if any of the keys or values has the wrong type or is blank.
     */
    void validateProperties() throws InvalidSettingsException {
        final Properties properties;
        try {
            properties = getTableModel().getProperties();
        } catch (IllegalStateException exception) {
            throw new InvalidSettingsException(exception.getMessage(), exception);
        }
        for (Map.Entry<Object, Object> entry : properties.entrySet()) {
            final Object keyObject = entry.getKey();
            if (!(keyObject instanceof String)) {
                throw new InvalidSettingsException(m_attribute.getLabel().concat(" must contain only string keys."));
            }
            final String key = (String)keyObject;
            if (key.isEmpty()) {
                throw new InvalidSettingsException(m_attribute.getLabel().concat(" must not contain any empty keys."));
            }
            final Object valueObject = entry.getValue();
            if (!(valueObject instanceof String)) {
                throw new InvalidSettingsException(m_attribute.getLabel().concat(" must contain only string values."));
            }
            final String value = (String)valueObject;
            if (value.isEmpty()) {
                throw new InvalidSettingsException(
                    m_attribute.getLabel().concat(" must not contain any empty values."));
            }
        }
    }

    private boolean arePropertiesValid(final Properties properties) {
        for (Map.Entry<Object, Object> entry : properties.entrySet()) {
            final Object keyObject = entry.getKey();
            if (!(keyObject instanceof String)) {
                return false;
            }
            final String key = (String)keyObject;
            if (key.isEmpty()) {
                return false;
            }
            final Object valueObject = entry.getValue();
            if (!(valueObject instanceof String)) {
                return false;
            }
            final String value = (String)valueObject;
            if (value.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private void restoreAttributeData() {
        getTableModel().setProperties(m_attribute.getValue());
    }

    private boolean updateAttributeData() {
        final Properties properties;
        try {
            properties = getTableModel().getProperties();
        } catch (IllegalStateException exception) {
            return false;
        }
        final boolean valid = arePropertiesValid(properties);
        if (valid) {
            m_attribute.setValue(getTableModel().getProperties(), Attribute.InvalidValueAction.THROW_EXCEPTION);
        }
        return valid;
    }
}
