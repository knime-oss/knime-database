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
 *   Aug 29, 2018 (Viktor Buria): created
 */
package org.knime.database.agent.rowfilter.panel.fetch;

import java.net.URL;

import javax.swing.Icon;
import javax.swing.ImageIcon;

import org.knime.core.node.NodeLogger;

/**
 * Icons for the {@link FetchPossibleValuesButton} button.
 *
 * @author Viktor Buria
 */
public enum DBFetchIcons {

        /** Fetch values. **/
        FETCH_VALUES("icons/fetch_values.png"),
        /** Cancel fetching values. **/
        FETCH_STOP("icons/fetch_stop.png"),
        /** Fetch is not possible. **/
        FETCH_SUCCESSFUL("icons/fetch_successful.png"),
        /** Fetch is not possible. **/
        FETCH_NOT_POSSIBLE("icons/fetch_not_possible.png");

    private final NodeLogger m_logger = NodeLogger.getLogger(DBFetchIcons.class);

    private final Icon m_icon;

    /**
     * Constructs a {@link DBFetchIcons} enum object.
     *
     * @param path the file path to the icon.
     */
    DBFetchIcons(final String path) {
        final URL url = DBFetchIcons.class.getResource(path);
        // if file does not exist or path is wrong
        if (url == null) {
            m_logger.warn("Icon at path " + path + " could not be found.");
            m_icon = new ImageIcon();
        } else {
            m_icon = new ImageIcon(url);
        }
    }

    /**
     * Gets the stored Icon.
     *
     * @return the actual Icon, not null.
     */
    public Icon get() {
        return m_icon;
    }

}
