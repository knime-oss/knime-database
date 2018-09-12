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
 *   Aug 23, 2018 (Mor Kalla): created
 */
package org.knime.database.node.component.dbrowser;

import java.sql.Timestamp;

/**
 * Helper class for calculation the fetch time label value.
 *
 * @author Mor Kalla
 */
public final class FetchTimeCalculator {

    private static final int SHIFT_SECOND_TO_MINUTES = 60;

    private static final int ROUND_SECONDS_UP = SHIFT_SECOND_TO_MINUTES / 2;

    private static final int SHIFT_MINUTES_TO_HOURS = 60;

    private static final int ROUND_MINUTES_UP = SHIFT_MINUTES_TO_HOURS / 2;

    private static final int SHIFT_HOURS_TO_DAYS = 24;

    private static final int ROUND_HOURS_UP = SHIFT_HOURS_TO_DAYS / 2;

    private enum Unit {

            MINUTE("minute"), HOUR("hour"), DAY("day");

        private final String m_text;

        Unit(final String text) {
            m_text = text;
        }

        @Override
        public String toString() {
            return m_text;
        }

    }

    private FetchTimeCalculator() {
    }

    /**
     * Gets the time difference between the current time and the given fetch time.
     *
     * @param fetchTime the given {@link Timestamp} object
     * @return the {@code String} value which represent the difference for the fetch time label
     */
    public static String getFetchTimeLabelText(final Timestamp fetchTime) {
        final Timestamp currentTime = new Timestamp(System.currentTimeMillis());
        final long diff = currentTime.getTime() - fetchTime.getTime();

        final long diffInSeconds = (diff / 1000);
        final long diffInMinutes = getDiffInMinutes(diffInSeconds);

        long returnValue = diffInMinutes == 0 ? 1 : diffInMinutes;
        Unit unit = Unit.MINUTE;

        if (diffInMinutes >= SHIFT_MINUTES_TO_HOURS) {
            final long diffInHours = getDiffInHours(diffInMinutes);

            if (diffInHours >= SHIFT_HOURS_TO_DAYS) {
                final long diffInDays = getDiffInDays(diffInHours);
                returnValue = diffInDays;
                unit = Unit.DAY;
            } else {
                returnValue = diffInHours;
                unit = Unit.HOUR;
            }
        }

        final String unitString = isPlural(returnValue) ? unit.toString().concat("s") : unit.toString();
        return "Fetched " + returnValue + " " + unitString + " ago";
    }

    private static long getDiffInMinutes(final long diffInSeconds) {
        long diffInMinutes = diffInSeconds / SHIFT_SECOND_TO_MINUTES;

        if (diffInSeconds % SHIFT_SECOND_TO_MINUTES > ROUND_SECONDS_UP) {
            diffInMinutes++;
        }
        return diffInMinutes;
    }

    private static long getDiffInHours(final long diffInMinutes) {
        long diffInHours = diffInMinutes / SHIFT_MINUTES_TO_HOURS;

        if (diffInMinutes % SHIFT_MINUTES_TO_HOURS > ROUND_MINUTES_UP) {
            diffInHours++;
        }
        return diffInHours;
    }

    private static long getDiffInDays(final long diffInHours) {
        long diffInDays = diffInHours / SHIFT_HOURS_TO_DAYS;

        if (diffInHours % SHIFT_HOURS_TO_DAYS > ROUND_HOURS_UP) {
            diffInDays++;
        }
        return diffInDays;
    }

    private static boolean isPlural(final long returnValue) {
        return returnValue > 1;
    }

}
