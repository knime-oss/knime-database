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

package org.knime.database.driver;

import java.util.Objects;

import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;

/**
 * Abstract class for database driver locators.
 *
 * @author Viktor Buria, KNIME
 */
public abstract class AbstractDriverLocator implements DBDriverLocator {
    private final AttributeCollection m_attributes;

    /**
     * Constructs an {@link AbstractDriverLocator} object.
     *
     * @param attributes the {@linkplain Attribute attributes} to be overridden by the instance.
     */
    public AbstractDriverLocator(final AttributeCollection attributes) {
        m_attributes = Objects.requireNonNull(attributes, "attributes");
    }

    @Override
    public AttributeCollection getAttributes() {
        return m_attributes;
    }
}
