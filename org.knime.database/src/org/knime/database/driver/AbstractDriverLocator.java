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

package org.knime.database.driver;

import java.util.Objects;

import org.knime.core.node.message.Message;
import org.knime.core.node.message.MessageBuilder;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.driver.DBDriverDefinition.Origin;

/**
 * Abstract class for database driver locators.
 *
 * @author Viktor Buria, KNIME
 */
public abstract class AbstractDriverLocator implements DBDriverLocator {

    /**Default message that can be used in legacy database driver locators.
     * @since 5.3*/
    protected static final Message DEFAULT_DEPRECATED_MESSAGE;

    static {
        final MessageBuilder builder = Message.builder();
        builder.withSummary("Selected database driver no longer supported.");
        builder.addTextIssue("The selected database driver is outdated and might contain security vulnerabilities. "
            + "It will be moved to a separate extension that requires manual installation with one of the next "
            + "releases.");
        builder.addResolutions("Select a new version of the driver in the node dialog.");
        DEFAULT_DEPRECATED_MESSAGE = builder.build().get();
    }

    private final AttributeCollection m_attributes;

    /**
     * Constructs an {@link AbstractDriverLocator} object.
     *
     * @param attributes the {@linkplain Attribute attributes} to be overridden by the instance.
     */
    public AbstractDriverLocator(final AttributeCollection attributes) {
        m_attributes = Objects.requireNonNull(attributes, "attributes");
    }

    /**
     * Constructs an {@link AbstractDriverLocator} object without attributes.
     * <p>
     * This constructor is only available in the package for the user driver locator.
     * </p>
     */
    AbstractDriverLocator() {
        m_attributes = null;
    }

    @Override
    public AttributeCollection getAttributes() {
        final AttributeCollection attributes = m_attributes;
        if (attributes == null) {
            throw new UnsupportedOperationException("No attributes are available.");
        }
        return attributes;
    }

    @Override
    public Origin getOrigin() {
        return Origin.EXTENSION;
    }

    @Override
    public String toString() {
        final StringBuilder builder = new StringBuilder();
        builder.append("DriverLocator [m_dbType=");
        builder.append(getDBType());
        builder.append(", m_driverId=");
        builder.append(getDriverId());
        builder.append(", m_driverName=");
        builder.append(getDriverName());
        builder.append(", m_driverClassName=");
        builder.append(getDriverClassName());
        builder.append(", m_driverPaths=");
        builder.append(getDriverPaths());
        builder.append(", m_origin=");
        builder.append(getOrigin());
        builder.append(", m_urlTemplate=");
        builder.append(getURLTemplate());
        builder.append("]");
        return builder.toString();
    }

}
