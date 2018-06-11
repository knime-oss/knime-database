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
 *   Jun 04, 2018 (Viktor_Buria): created
 */
package org.knime.database.connection.logger;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.ToStringBuilder;

/**
 * A transfer object to wrap the JDBC method call information.
 *
 * @author Viktor Buria
 */
public class MethodCall {

    /**
     * A key to store the input SQL string for JDBC functions.
     */
    public static final String KEY_SQL = "sql";

    private final Loggable m_target;

    private final String m_methodName;

    private final String[] m_sqls;

    private final Map<String, String> m_parameters = new LinkedHashMap<>();

    /**
     * Constructs the {@link MethodCall}.
     *
     * @param target the wrapped class where the SQLs occurred.
     * @param methodName the name of a JDBC method.
     * @param sqls the SQL statements that occurred.
     */
    public MethodCall(final Loggable target, final String methodName, final String... sqls) {
        m_target = Objects.requireNonNull(target, "target");
        if (StringUtils.isBlank(methodName)) {
            throw new IllegalArgumentException("Method name is blank.");
        }
        m_methodName = methodName;
        m_sqls = sqls;
    }

    /**
     * Adds a method call parameter.
     *
     * @param key the name of a parameter.
     * @param value the value of a parameter.
     * @return the {@linkplain MethodCall self}.
     * @throws IllegalArgumentException if parameters were added already.
     */
    public MethodCall addParameter(final String key, final Object value) {
        if (StringUtils.isBlank(key)) {
            throw new IllegalArgumentException("Parameter key is blank.");
        } else if (m_parameters.containsKey(key)) {
            throw new IllegalArgumentException("Parameter " + key + " already exists.");
        }

        if (KEY_SQL.equals(key)) {
            m_parameters.put(key, "<SQL>");
        } else if (value == null) {
            m_parameters.put(key, null);
        } else if (value instanceof int[]) {
            m_parameters.put(key, Arrays.toString((int[])value));
        } else if (value instanceof String[]) {
            m_parameters.put(key, Arrays.toString((String[])value));
        } else {
            m_parameters.put(key, value.toString());
        }
        return this;
    }

    /**
     * Get the wrapped class where the SQLs occurred.
     *
     * @return the instance of class which implements the {@link Loggable} interface.
     */
    public Loggable getTarget() {
        return m_target;
    }

    /**
     * Gets the name of JDBC method.
     *
     * @return the name of a JDBC method.
     */
    public String getMethodName() {
        return m_methodName;
    }

    /**
     * The SQL statements that occurred.
     *
     * @return the array of SQL strings.
     */
    public String[] getSqls() {
        return m_sqls;
    }

    /**
     * Gets the JDBC method parameters as an unmodifiable {@link Map} of strings.
     *
     * @return the {@link Map} of JDBC method parameters.
     */
    public Map<String, String> getAsStringParameters() {
        return Collections.unmodifiableMap(m_parameters);
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this).append("m_methodName", m_methodName).append("m_parameters", m_parameters)
            .toString();
    }

}
