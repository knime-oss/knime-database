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
 *   29.04.2017 (koetter): created
 */
package org.knime.database.datatype.converter.impl.helper;

import org.apache.commons.lang3.StringUtils;
import org.knime.database.datatype.converter.DBTypeConverterFactory;

/**
 *
 * @author Tobias Koetter, KNIME.com
 */
public abstract class AbstractDBTypeConverterFactory implements DBTypeConverterFactory {

    private final String m_id;

    private final String m_name;

    private final String m_description;

    private final int m_priority;

    private final boolean m_deprecated;

    /**
     * @param id the unique ID of the factory
     * @param name the name of the converter
     * @param description the description that could be shown in a pop up
     */
    public AbstractDBTypeConverterFactory(final String id, final String name, final String description) {
        this(id, name, description, 0);
    }

    /**
     * @param id the unique ID of the factory
     * @param name the name of the converter
     * @param description the description that could be shown in a pop up
     * @param priority factory priority. Default is 0.
     */
    public AbstractDBTypeConverterFactory(final String id, final String name, final String description,
        final int priority) {
        this(id, name, description, priority, false);
    }

    /**
     * @param id the unique ID of the factory
     * @param name the name of the converter
     * @param description the description that could be shown in a pop up
     * @param priority factory priority. Default is 0.
     * @param deprecated <code>true</code> if the converter should not be available for selection any more
     */
    public AbstractDBTypeConverterFactory(final String id, final String name, final String description,
        final int priority, final boolean deprecated) {
        StringUtils.isNotEmpty(id);
        StringUtils.isNotEmpty(name);
        m_id = id;
        m_name = name;
        m_description = description;
        m_priority = priority;
        m_deprecated = deprecated;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getID() {
        return m_id;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return m_name;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription() {
        return m_description;
    }

    /**
     * @return the priority
     */
    @Override
    public int getPriority() {
        return m_priority;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isDeprecated() {
        return m_deprecated;
    }

}
