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
package org.knime.database.agent.loader;

import static java.util.Objects.requireNonNull;

import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.database.model.DBTable;

/**
 * The parameters of a data loading operation from a file into a database table.
 * <p>
 * The {@linkplain #getAdditionalSettings() additional settings property} allows simple incorporation of already
 * existing configuration objects without the need of defining subclasses each time.
 * </p>
 *
 * @param <S> the type of the parameter containing additional settings, e.g. intermediate format specification(s).
 *            {@link Void} if not used.
 * @author Noemi Balassa
 */
public class DBLoadTableFileParameters<S> {

    private final Optional<S> m_additionalSettings;

    private final String m_filePath;

    private final DBTable m_table;

    /**
     * Constructs a {@link DBLoadTableFileParameters} object.
     *
     * @param filePath the path string of the file to load data from.
     * @param table the table to insert data into.
     * @param additionalSettings the object containing additional settings. Optional.
     */
    public DBLoadTableFileParameters(final String filePath, final DBTable table, final S additionalSettings) {
        if (StringUtils.isBlank(requireNonNull(filePath, "filePath"))) {
            throw new IllegalArgumentException("filePath must not be blank.");
        }
        m_filePath = filePath;
        m_table = requireNonNull(table, "table");
        m_additionalSettings = Optional.ofNullable(additionalSettings);
    }

    /**
     * Gets the optional additional settings.
     *
     * @return an {@link Optional}, either containing the additional settings or {@linkplain Optional#empty() empty}.
     */
    public Optional<S> getAdditionalSettings() {
        return m_additionalSettings;
    }

    /**
     * Gets the path string of the file to load data from.
     *
     * @return a non-blank {@link String}.
     */
    public String getFilePath() {
        return m_filePath;
    }

    /**
     * Gets the table to insert data into.
     *
     * @return a {@link DBTable} object.
     */
    public DBTable getTable() {
        return m_table;
    }

}
