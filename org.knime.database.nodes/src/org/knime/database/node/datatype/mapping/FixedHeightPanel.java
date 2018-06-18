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
 *   Jun 08, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.datatype.mapping;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.LayoutManager;

import javax.swing.JPanel;

/**
 * {@link JPanel} whose maximum height is always its preferred height.
 *
 * @author Noemi Balassa
 */
class FixedHeightPanel extends JPanel {
    private static final long serialVersionUID = 883630555625076357L;

    private final int m_height;

    /**
     * Constructs a {@link FixedHeightPanel} with a double buffer and {@link FlowLayout}.
     *
     * @param height the height of the panel.
     */
    FixedHeightPanel(final int height) {
        m_height = height;
    }

    /**
     * Constructs a {@link FixedHeightPanel} with a double buffer and the specified layout.
     *
     * @param height the height of the panel.
     * @param layout the {@link LayoutManager} to use.
     */
    FixedHeightPanel(final int height, final LayoutManager layout) {
        super(layout);
        m_height = height;
    }

    /**
     * Constructs a {@link FixedHeightPanel} with {@link FlowLayout} and the specified buffering strategy.
     *
     * @param height the height of the panel.
     * @param isDoubleBuffered a {@code boolean} value that indicates whether double-buffering is to be used or not.
     */
    FixedHeightPanel(final int height, final boolean isDoubleBuffered) {
        super(isDoubleBuffered);
        m_height = height;
    }

    /**
     * Constructs a {@link FixedHeightPanel} with the specified layout and buffering strategy.
     *
     * @param height the height of the panel.
     * @param layout the {@link LayoutManager} to use.
     * @param isDoubleBuffered a {@code boolean} value that indicates whether double-buffering is to be used or not.
     */
    FixedHeightPanel(final int height, final LayoutManager layout, final boolean isDoubleBuffered) {
        super(layout, isDoubleBuffered);
        m_height = height;
    }

    @Override
    public Dimension getMaximumSize() {
        final Dimension maximumSize = super.getMaximumSize();
        return new Dimension(maximumSize.width, m_height);
    }

    @Override
    public Dimension getMinimumSize() {
        final Dimension minimumSize = super.getMinimumSize();
        return new Dimension(minimumSize.width, m_height);
    }

    @Override
    public Dimension getPreferredSize() {
        final Dimension preferredSize = super.getPreferredSize();
        return new Dimension(preferredSize.width, m_height);
    }
}
