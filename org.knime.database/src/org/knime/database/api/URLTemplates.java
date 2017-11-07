/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Nov 6, 2017 (Viktor_Buria): created
 */
package org.knime.database.api;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * This class should contains URL Templates and related operations
 *
 * @author Viktor Buria, KNIME
 */
public class URLTemplates {

    private static final URLTemplate EMPTY_DEFAULT_TEMPLATE = new URLTemplate(URLTemplate.NAME_DEFAULT, "");

    private final Map<String, URLTemplate> templateMap = new LinkedHashMap<>();

    /**
     * @param templates
     */
    public URLTemplates(final URLTemplate... templates) {
        if (templates != null) {
            for (URLTemplate template : templates) {
                templateMap.put(template.getName(), template);
            }
        }
    }

    /**
     * @param name the Name of template to find
     * @return URL template
     */
    public URLTemplate findTemplateBy(final String name) {
        return templateMap.get(name);
    }

    /**
     * @return default URL Template or Empty Template if default is missing
     */
    public URLTemplate getDefault() {
        return templateMap.getOrDefault(URLTemplate.NAME_DEFAULT, EMPTY_DEFAULT_TEMPLATE);
    }

}
