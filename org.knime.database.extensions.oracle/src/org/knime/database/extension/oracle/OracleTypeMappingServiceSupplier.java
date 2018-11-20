/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.extension.oracle;

import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.datatype.mapping.DBTypeMappingServiceSupplier;

/**
 * Oracle data type mapping service supplier.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class OracleTypeMappingServiceSupplier implements DBTypeMappingServiceSupplier<OracleSource, DBDestination> {

    @Override
    public DBTypeMappingService<OracleSource, DBDestination> get() {
        return OracleTypeMappingService.getInstance();
    }

}
