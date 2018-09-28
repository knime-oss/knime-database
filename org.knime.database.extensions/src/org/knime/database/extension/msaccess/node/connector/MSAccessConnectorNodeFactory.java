/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */
package org.knime.database.extension.msaccess.node.connector;

import org.knime.core.node.ContextAwareNodeFactory;
import org.knime.core.node.NodeCreationContext;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeView;

/**
 * A node factory for the <em>H2 database connector node</em>.
 *
 * @author Viktor Buria
 */
public class MSAccessConnectorNodeFactory extends ContextAwareNodeFactory<MSAccessConnectorNodeModel> {

    @Override
    public MSAccessConnectorNodeModel createNodeModel() {
        return new MSAccessConnectorNodeModel(null);
    }

    @Override
    protected int getNrNodeViews() {
        return 0;
    }

    @Override
    public NodeView<MSAccessConnectorNodeModel> createNodeView(final int viewIndex,
        final MSAccessConnectorNodeModel nodeModel) {
        return null;
    }

    @Override
    protected boolean hasDialog() {
        return true;
    }

    @Override
    protected NodeDialogPane createNodeDialogPane() {
        return new MSAccessConnectorNodeDialog();
    }

    @Override
    public MSAccessConnectorNodeModel createNodeModel(final NodeCreationContext context) {
        return new MSAccessConnectorNodeModel(context.getUrl().toString());
    }
}
