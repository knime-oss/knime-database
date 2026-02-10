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
 *   15 Jan 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.util;


import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.PortObjectSpec;

/**
 * Service to extract {@link DataTableSpec} from {@link PortObjectSpec} instances using registered
 * {@link DataTableSpecExtractor} implementations.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 * @since 5.11
 */
public final class DataTableSpecExtractorService {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DataTableSpecExtractorService.class);

    private static final String EXTENSION_POINT_ID = "org.knime.database.DataTableSpecExtractor";

    private static final String EXTENSION_POINT_ATTRIBUTE = "extractor";

    private static final DataTableSpecExtractorService INSTANCE = new DataTableSpecExtractorService();

    private final Map<Class<? extends PortObjectSpec>, DataTableSpecExtractor> m_extractors;

    /**
     * Gets the singleton {@link DataTableSpecExtractorService} instance.
     *
     * @return the only {@link DataTableSpecExtractorService} instance
     */
    public static DataTableSpecExtractorService getInstance() {
        return INSTANCE;
    }

    private static Map<Class<? extends PortObjectSpec>, DataTableSpecExtractor> loadExtractors() {
        LOGGER.debug("Loading DataTableSpecExtractor extensions");
        final Map<Class<? extends PortObjectSpec>, DataTableSpecExtractor> extractors = new HashMap<>();
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, EXTENSION_POINT_ATTRIBUTE,
            DataTableSpecExtractor.class, (extractor, configuration) -> { // NOSONAR
                final var specType = extractor.getHandledSpecType();
                final var extensionNamespace = configuration.getDeclaringExtension().getNamespaceIdentifier();
                if (specType == null) {
                    LOGGER.errorWithFormat(
                        "DataTableSpecExtractor with null spec type cannot be registered. Extension: %s",
                        extensionNamespace);
                    return;
                }
                if (extractors.putIfAbsent(specType, extractor) != null) {
                    LOGGER.warnWithFormat(
                        "DataTableSpecExtractor for spec type %s already registered. Ignoring extension: %s",
                        specType.getName(), extensionNamespace);
                }
            });
        LOGGER.debug("DataTableSpecExtractor extensions loaded");
        return extractors.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(extractors);
    }

    private DataTableSpecExtractorService() {
        m_extractors = loadExtractors();
    }

    /**
     * For testing.
     *
     * @param extractors the map of extractors keyed by spec type
     */
    DataTableSpecExtractorService(final Map<Class<? extends PortObjectSpec>, DataTableSpecExtractor> extractors) {
        m_extractors = extractors == null || extractors.isEmpty() ? Collections.emptyMap()
            : Collections.unmodifiableMap(new HashMap<>(extractors));
    }

    /**
     * Extracts a {@link DataTableSpec} from the given {@link PortObjectSpec} if a suitable extractor is registered.
     *
     * @param spec the spec to extract from, may be {@code null}
     * @return the extracted {@link DataTableSpec}, or an empty {@link Optional} if extraction is not possible
     */
    public Optional<DataTableSpec> getDataTableSpec(final PortObjectSpec spec) {
        if (spec == null) {
            return Optional.empty();
        }
        final var extractor = m_extractors.get(spec.getClass());
        if (extractor != null) {
            return extractor.getDataTableSpec(spec);
        }
        return Optional.empty();
    }
}
