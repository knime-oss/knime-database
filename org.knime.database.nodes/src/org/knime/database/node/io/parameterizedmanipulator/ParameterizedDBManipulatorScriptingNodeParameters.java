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
 *   22 Dec 2025 (chaubold): created
 */
package org.knime.database.node.io.parameterizedmanipulator;

import org.knime.database.node.webui.typemapping.DBOutputTypeMappingParameters;
import org.knime.database.node.webui.typemapping.DBTypeMappingPersistorUtils.DBOutputTypeMappingMigration;
import org.knime.node.parameters.Advanced;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.migration.Migration;
import org.knime.node.parameters.persistence.Persist;
import org.knime.node.parameters.widget.number.NumberInputWidget;
import org.knime.node.parameters.widget.number.NumberInputWidgetValidation.MinValidation.IsPositiveIntegerValidation;

/**
 * Configuration parameters for the Parameterized DB Row Manipulator node.
 *
 * @author Carsten Haubold, KNIME GmbH, Konstanz, Germany
 */
class ParameterizedDBManipulatorScriptingNodeParameters implements NodeParameters {

    @Section(title = "Options")
    interface Options {
    }

    @Section(title = "Output Type Mapping", sideDrawer = true)
    @After(Options.class)
    @Advanced
    interface OutputTypeMapping {
    }

    // NOTE: This spelling error is deliberate because it matches the legacy persisted config key ('sqlStatemt') used
    // in existing workflows
    String m_sqlStatemt = "INSERT INTO TABLE";

    @Widget(title = "Batch size", description = """
            Enter a number greater than 0 for the number of rows used in one batch job.
            Entering 1 disables batch processing. This way only one row is processed at a time.
            """)
    @NumberInputWidget(minValidation = IsPositiveIntegerValidation.class)
    @Persist(configKey = "batchSize")
    @Layout(Options.class)
    int m_batchSize = 1000;

    @Widget(title = "Fail on error", description = "Disable this if you want to continue after a database error.")
    @Persist(configKey = "failOnError")
    @Layout(Options.class)
    boolean m_failOnError = true;

    @Widget(title = "Append manipulation status columns", description = """
            Enable this to append two additional (status and error) columns to the output table (see description).
            """)
    @Persist(configKey = "showStatus")
    @Layout(Options.class)
    boolean m_showStatus = true;

    @Layout(OutputTypeMapping.class)
    @Migration(DBOutputTypeMappingMigration.class)
    DBOutputTypeMappingParameters m_outputTypeMapping = new DBOutputTypeMappingParameters();
}
