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

package org.knime.database.node.testing.framework.helper;

import org.knime.core.node.NodeSettings;
import org.knime.core.node.config.Config;
import org.knime.core.node.config.base.ConfigIntEntry;
import org.knime.core.node.config.base.ConfigStringEntry;

/**
 * Node settings helper class.
 *
 * @author Mor Kalla
 */
public final class SettingsHelper {

    /**
     * Add column selection configurations to the given {@code NodeSettings}.
     *
     * @param settings the {@code NodeSettings}
     * @param configId the settings configuration ID
     * @param includeColumns the include columns filter
     * @param exludeColumns the exclude columns filter
     */
    public static void addConfigForColumnSelection(final NodeSettings settings, final String configId,
        final String[] includeColumns, final String[] exludeColumns) {
        final Config config = settings.addConfig(configId);
        config.addEntry(new ConfigStringEntry("filter-type", "STANDARD"));
        config.addEntry(new ConfigStringEntry("enforce_option", "EnforceExclusion"));
        addColumns(config, "included_names", includeColumns);
        addColumns(config, "excluded_names", exludeColumns);
    }

    private static void addColumns(final Config config, final String configId, final String[] columns) {
        final Config columnConfig = config.addConfig(configId);
        final int length = columns.length;
        columnConfig.addEntry(new ConfigIntEntry("array-size", length));
        for (int i = 0; i < length; i++) {
            columnConfig.addEntry(new ConfigStringEntry(Integer.toString(i), columns[i]));
        }
    }

    private SettingsHelper() {
        throw new UnsupportedOperationException();
    }

}
