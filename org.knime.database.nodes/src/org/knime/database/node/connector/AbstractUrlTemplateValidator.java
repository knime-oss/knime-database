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
package org.knime.database.node.connector;

import static java.util.Collections.emptyList;
import static java.util.Collections.unmodifiableList;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.strip;
import static org.apache.commons.lang3.StringUtils.stripToEmpty;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.eclipse.core.runtime.IConfigurationElement;
import org.knime.database.UrlTemplateValidator;

/**
 * Abstract base class for {@link UrlTemplateValidator} implementations with helper methods.
 *
 * @author Noemi Balassa
 */
public abstract class AbstractUrlTemplateValidator implements UrlTemplateValidator {

    private static class TemplateExample implements UrlTemplateExample {
        private final String m_template;

        private final String m_title;

        TemplateExample(final String title, final String template) {
            m_title = title;
            m_template = template;
        }

        @Override
        public String getTemplate() {
            return m_template;
        }

        @Override
        public String getTitle() {
            return m_title;
        }

        @Override
        public String toString() {
            return getClass().getTypeName() + "(title=" + m_title + ", template=" + m_template + ")";
        }
    }

    private List<UrlTemplateExample> m_examples = emptyList();

    @Override
    public List<UrlTemplateExample> getExamples() {
        return m_examples;
    }

    /**
     * Sets the valid URL template examples to that of a UrlTemplateExamples configuration in an extension.
     *
     * @param configuration the parent of the UrlTemplateExamples configuration element.
     * @param examplesConfigurationOptional the indicator of whether to ignore if there is no UrlTemplateExamples
     *            configuration. If {@code true} and the UrlTemplateExamples element is missing, then the example list
     *            is set to be empty.
     */
    protected void setExamplesFrom(final IConfigurationElement configuration,
        final boolean examplesConfigurationOptional) {
        final IConfigurationElement[] exampleListElements = configuration.getChildren("UrlTemplateExamples");
        final int exampleListElementCount = exampleListElements.length;
        if (exampleListElementCount == 0) {
            if (examplesConfigurationOptional) {
                m_examples = emptyList();
                return;
            }
            throw new IllegalArgumentException("No UrlTemplateExamples configuration element is available.");
        }
        if (exampleListElementCount > 1) {
            throw new IllegalArgumentException(
                "More than one UrlTemplateExamples configuration elements are available.");
        }
        final IConfigurationElement[] exampleElements = exampleListElements[0].getChildren();
        final int exampleElementCount = exampleElements.length;
        if (exampleElementCount == 0) {
            throw new IllegalArgumentException("The UrlTemplateExamples configuration is empty.");
        }
        final List<UrlTemplateExample> examples = new ArrayList<>(exampleElementCount);
        for (int i = 0; i < exampleElementCount; ++i) {
            final IConfigurationElement exampleElement = exampleElements[i];
            if (!"UrlTemplateExample".equals(exampleElement.getName())) {
                throw new IllegalArgumentException("The configuration element of UrlTemplateExamples at index " + i
                    + " is not a UrlTemplateExample: " + exampleElement.getName());
            }
            final String template = exampleElement.getAttribute("template");
            if (template == null) {
                throw new IllegalArgumentException(
                    "The \"template\" attribute of the UrlTemplateExample configuration at index " + i
                        + " is missing.");
            }
            if (isBlank(template)) {
                throw new IllegalArgumentException(
                    "The template of the UrlTemplateExample configuration at index " + i + " is blank.");
            }
            final Optional<String> validationError = validate(template);
            if (validationError.isPresent()) {
                throw new IllegalArgumentException("The template of the UrlTemplateExample configuration at index " + i
                    + " is invalid: " + validationError.get());
            }
            examples.add(new TemplateExample(stripToEmpty(exampleElement.getAttribute("title")), strip(template)));
        }
        m_examples = unmodifiableList(examples);
    }

}
