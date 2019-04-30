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
package org.knime.node.workflow.migration.action;

import static java.util.Objects.requireNonNull;

import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.wizard.IWizard;
import org.eclipse.jface.wizard.IWizardPage;
import org.eclipse.jface.wizard.WizardPage;

/**
 * Abstract base class for workflow migration wizard pages.
 *
 * @author Noemi Balassa
 */
abstract class WorkflowMigrationWizardPage extends WizardPage {

    /**
     * Constructs a {@link WorkflowMigrationWizardPage}.
     *
     * @param pageName the name of the page.
     * @param title the title for this wizard page, or {@code null} if none.
     * @param titleImage the image descriptor for the title of this wizard page, or {@code null} if none.
     */
    WorkflowMigrationWizardPage(final String pageName, final String title, final ImageDescriptor titleImage) {
        super(pageName, title, titleImage);
    }

    @Override
    public WorkflowMigrationWizard getWizard() {
        return (WorkflowMigrationWizard)super.getWizard();
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException if {@code newWizard} is not a {@link WorkflowMigrationWizard} instance.
     * @throws NullPointerException if {@code newWizard} is {@code null}.
     */
    @Override
    public void setWizard(final IWizard newWizard) {
        if (!(requireNonNull(newWizard, "newWizard") instanceof WorkflowMigrationWizard)) {
            throw new IllegalArgumentException(
                "newWizard must be a " + WorkflowMigrationWizard.class.getTypeName() + '.');
        }
        super.setWizard(newWizard);
    }

    @Override
    public IWizardPage getPreviousPage() {
        return getWizard().getStartingPage();
    }

    /**
     * The <em>Back</em> button on the wizard dialog has been pressed.
     *
     * @return {@code true} iff the previous page is to be shown.
     */
    boolean backPressed() {
        getWizard().reset();
        return true;
    }

    /**
     * Gets whether this page supports being canceled using the wizard dialog's <em>Cancel</em> button.
     *
     * @return {@code true} iff this wizard page supports the cancellation of the dialog.
     */
    boolean isCancellationSupported() {
        return true;
    }

    /**
     * The <em>Next</em> button on the wizard dialog has been pressed.
     *
     * @return {@code true} iff the next page is to be shown.
     */
    boolean nextPressed() {
        return true;
    }

}
