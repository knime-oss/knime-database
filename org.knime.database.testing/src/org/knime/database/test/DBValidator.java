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

package org.knime.database.test;

import java.sql.Connection;
import java.sql.SQLException;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public interface DBValidator {

	String getValidateConnectionQuery();

	void validate(final ValidationConsumer consumer) throws Exception;

	Boolean hasTable(String tableNamePattern) throws SQLException;

	int queryRowNumbers(String query) throws SQLException;

	String getDatabaseProductName() throws SQLException;

	@FunctionalInterface
	public interface DBValidatorSupplier<V extends DBValidator> {

		V createValidator(Connection connection) throws SQLException;
	}

	@FunctionalInterface
	public interface ValidationConsumer {

		void validate(Connection connection) throws Exception;
	}

}