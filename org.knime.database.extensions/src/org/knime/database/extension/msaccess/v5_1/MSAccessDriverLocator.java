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
 */

package org.knime.database.extension.msaccess.v5_1;

import java.util.Set;

import org.knime.database.extension.msaccess.MSAccessAbstractDriverLocator;

/**
 * Microsoft Access driver definition for UCanAccess 5.1.5 (based on {@code io.github.spannm:ucanaccess}).
 * The definition will be used by Eclipse extensions API to create a database driver instance.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 *
 * @since 5.12
 */
public class MSAccessDriverLocator extends MSAccessAbstractDriverLocator {

    private static final String BASE_PATH = "lib/msaccess/5.1.5/";
    private static final String JDBC_PATH = BASE_PATH + "jdbc/";
    private static final String CODEC_PATH = BASE_PATH + "codec/";

    private static final Set<String> DRIVER_PATHS = Set.of(
        JDBC_PATH + "commons-codec-1.20.0.jar", //
        JDBC_PATH + "commons-collections4-4.5.0.jar", //
        JDBC_PATH + "commons-io-2.21.0.jar", //
        JDBC_PATH + "commons-math3-3.6.1.jar", //
        JDBC_PATH + "hsqldb-2.7.4.jar", //
        JDBC_PATH + "jackcess-5.1.2.jar", //
        JDBC_PATH + "log4j-api-2.24.3.jar", //
        JDBC_PATH + "poi-5.5.1.jar", //
        JDBC_PATH + "SparseBitSet-1.3.jar", //
        JDBC_PATH + "ucanaccess-5.1.5.jar", //
        CODEC_PATH + "bcprov-jdk18on-1.83.jar", //
        CODEC_PATH + "jackcess-encrypt-5.1.3.jar", //
        CODEC_PATH + "org.knime.database.extensions.msaccess.codec2-1.0.0.jar" //
    );

    /**
     * Default Constructor.
     */
    public MSAccessDriverLocator() {
        super("5.1.5", DRIVER_PATHS, "org.knime.database.extensions.msaccess.codec2.CryptCodecOpener");
    }
}
