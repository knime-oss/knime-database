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

package org.knime.database.api.foreverydatabase.writer;

import java.util.TimeZone;

import org.knime.database.types.KNIME2DBTypeConverterFactory;
import org.knime.database.types.converter.binary.DBTypeConverterBinary;
import org.knime.database.types.converter.bit.DBTypeConverterBoolean;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterDuration;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalDate;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalDateTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterPeriod;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterZonedDateTime;
import org.knime.database.types.converter.numeric.DBTypeConverterDouble;
import org.knime.database.types.converter.numeric.DBTypeConverterInteger;
import org.knime.database.types.converter.numeric.DBTypeConverterLong;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DBWriterTestHelper {



	/** add converters to @{DBTypeConverterRegistry}
	 * @param typeConverterRegistry
	 */
	public static void addConvertersToTheGivenTypeConverterRegistry(final DBTypeConverterRegistry typeConverterRegistry) {

		 typeConverterRegistry.add( new KNIME2DBTypeConverterFactory[] {
				 						new DBTypeConverterInteger(),
				 						new DBTypeConverterBoolean(),
				 						new DBTypeConverterDuration(),
				 						new DBTypeConverterLocalDate(),
				 						new DBTypeConverterLocalDateTime(),
				 						new DBTypeConverterLocalTime(),
				 						new DBTypeConverterZonedDateTime(TimeZone.getDefault()),
				 						new DBTypeConverterPeriod(),
				 						new DBTypeConverterDouble(),
				 						new DBTypeConverterLong(),
				 						new DBTypeConverterBinary(null)
		 							} );
		}

}
