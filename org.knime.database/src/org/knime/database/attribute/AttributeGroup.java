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
 *   Jan 23, 2018 (Noemi_Balassa): created
 */
package org.knime.database.attribute;

import java.io.Serializable;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;

/**
 * Immutable titled group of {@link Attribute} instances.
 *
 * @author Noemi Balassa
 */
public class AttributeGroup implements Serializable {
    private static final long serialVersionUID = 7447124015514565421L;

    private static final AttributeGroup NO_GROUP = new AttributeGroup();

    /**
     * Gets the singleton {@link AttributeGroup} object signifying that an {@link Attribute} is not in a group.
     *
     * @return the <em>none</em> {@link AttributeGroup} instance.
     */
    public static AttributeGroup getNoGroup() {
        return NO_GROUP;
    }

    private final String m_id;

    private final String m_title;

    /**
     * Constructs an {@link AttributeGroup} object.
     *
     * @param id the descriptive but short title of the group.
     * @param title the (as unique as possible) ID of the group.
     * @throws IllegalArgumentException if {@code id} or {@code title} is empty or whitespace only.
     * @throws NullPointerException if {@code id} or {@code title} is {@code null}.
     */
    public AttributeGroup(final String id, final String title) {
        // TODO: We may need to have a singleton group for not grouped attributes.
        if (StringUtils.isBlank(Objects.requireNonNull(id, "id"))) {
            throw new IllegalArgumentException("id must not be " + (id.isEmpty() ? "empty." : "whitespace only."));
        }
        if (StringUtils.isBlank(Objects.requireNonNull(title, "title"))) {
            throw new IllegalArgumentException(
                "title must not be " + (title.isEmpty() ? "empty." : "whitespace only."));
        }
        this.m_id = id;
        this.m_title = title;
    }

    private AttributeGroup() {
        this.m_id = null;
        this.m_title = null;
    }

    /**
     * Gets the ID of this {@link AttributeGroup}.
     *
     * @return the (as unique as possible) ID of this {@link AttributeGroup}.
     */
    public String getId() {
        return m_id;
    }

    /**
     * Gets the title of this {@link AttributeGroup}.
     *
     * @return the descriptive but short title of this {@link AttributeGroup}.
     */
    public String getTitle() {
        return m_title;
    }
}
