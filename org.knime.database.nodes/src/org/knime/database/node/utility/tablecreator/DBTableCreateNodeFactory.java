package org.knime.database.node.utility.tablecreator;

import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeView;

/**
 * Factory class for the database table creator node.
 *
 *
 * @author Mor Kalla
 */
public class DBTableCreateNodeFactory extends NodeFactory<DBTableCreateNodeModel> {

    @Override
    public DBTableCreateNodeModel createNodeModel() {
        return new DBTableCreateNodeModel();
    }

    @Override
    public int getNrNodeViews() {
        return 0;
    }

    @Override
    public NodeView<DBTableCreateNodeModel> createNodeView(final int viewIndex,
        final DBTableCreateNodeModel nodeModel) {
        return null;
    }

    @Override
    public boolean hasDialog() {
        return true;
    }

    @Override
    public NodeDialogPane createNodeDialogPane() {
        return new DBTableCreateNodeDialog();
    }

}
