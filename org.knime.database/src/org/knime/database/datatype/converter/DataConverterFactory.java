package org.knime.database.datatype.converter;

import java.util.Optional;

/**
 * A factory interface for custom DB data type converter loading with the help of extension point
 *
 * @author Viktor Buria, KNIME
 */
public interface DataConverterFactory {

    /**
     * @return the Optional type of {@link KNIME2DBTypeConverterFactory} KNIME to DB converter factory
     */
    Optional<KNIME2DBTypeConverterFactory> getKnime2DBFactory();

    /**
     * @return the Optional type of {@link DB2KNIMETypeConverterFactory} DB to KNIME converter factory
     */
    Optional<DB2KNIMETypeConverterFactory> getDB2KnimeFactory();

}
