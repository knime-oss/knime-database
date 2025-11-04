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

package org.knime.database.node.component.dbrowser.filter.search;

import java.util.Iterator;
import java.util.Objects;
import java.util.regex.Pattern;

import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBObject;
import org.knime.database.model.DBSchema;

/**
 * Default search filter for all DB objects.
 *
 * @author Andisa Dewi, KNIME.com, Berlin, Germany
 */
public class DefaultSearchFilter implements SearchFilter {

    private final Pattern m_regex;

    /**
     * Constructor for the default search filter.
     *
     * @param regex the regular expression that should be matched
     */
    public DefaultSearchFilter(final Pattern regex) {
        m_regex = Objects.requireNonNull(regex, "regex");
    }

    @Override
    public boolean filter(final DBObject object) {
        if (object instanceof DBColumnContainer) {
            return filterDBColumnContainer((DBColumnContainer)object);
        }
        if (object instanceof DBSchema) {
            return filterDBSchema((DBSchema)object);
        }
        return true;
    }

    private boolean filterDBColumnContainer(final DBColumnContainer container) {
        return m_regex.matcher(container.getName()).matches() // the container name matches
            || m_regex.matcher(container.getSchemaName()).matches(); // or the schema name matches
    }

    private boolean filterDBSchema(final DBSchema schema) {
        if (m_regex.matcher(schema.getName()).matches()) {
            // The schema name matches, so we show it
            return true;
        } else {
            // Check if the schema has children that match
            if (!schema.childrenFetchedAlready()) {
                return false;
            }
            final Iterator<DBColumnContainer> iterator = schema.getColumnContainers().iterator();
            while (iterator.hasNext()) {
                var name = iterator.next().getName();
                if (m_regex.matcher(name).matches()) {
                    // At least one child matches, so we show the schema
                    return true;
                }
            }
            // No child matches
            return false;
        }
    }

}
