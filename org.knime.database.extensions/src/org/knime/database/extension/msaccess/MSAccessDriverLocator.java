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

package org.knime.database.extension.msaccess;

import java.util.Set;

/**
 * This class contains a MS Access driver definition. The definition will be used by Eclipse extensions API to create a
 * database driver instance.
 *
 * @author Gal Rubinstein
 *
 */
public class MSAccessDriverLocator extends MSAccessAbstractDriverLocator {

    /**
     * Driver id.
     */
    public static final String DRIVER_ID = "msaccess";

    private static final String PATH_PREFIX = "lib/msaccess/4.0.4/jdbc/";

    /**
     * Constructor for {@link MSAccessDriverLocator}.
     */
    public MSAccessDriverLocator() {
        super("4.0.4", Set.of(PATH_PREFIX + "bcprov-jdk15on-1.52.jar",
            PATH_PREFIX + "commons-lang-2.6.jar",
            PATH_PREFIX + "commons-logging-1.1.3.jar",
            PATH_PREFIX + "FastInfoset-1.2.16.jar",
            PATH_PREFIX + "hsqldb-2.3.1.jar",
            PATH_PREFIX + "istack-commons-runtime-3.0.8.jar",
            PATH_PREFIX + "jackcess-2.1.11.jar",
            PATH_PREFIX + "jackcess-encrypt-2.1.4.jar",
            PATH_PREFIX + "jakarta.activation-api-1.2.1.jar",
            PATH_PREFIX + "jakarta.xml.bind-api-2.3.2.jar",
            PATH_PREFIX + "jaxb-runtime-2.3.2.jar",
            PATH_PREFIX + "org.knime.database.extensions.msaccess.codec-1.0.1.jar",
            PATH_PREFIX + "stax-ex-1.8.1.jar",
            PATH_PREFIX + "txw2-2.3.2.jar",
            PATH_PREFIX + "ucanaccess-4.0.4.jar"));
    }

    @Override
    public String getDriverId() {
        return DRIVER_ID;
    }

    @Override
    public String getDriverName() {
        return "Microsoft Access";
    }
}
