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
 *   Oct 24, 2025 (Paul Baernreuther): created
 */
package org.knime.database.node.io.load.parameters;

import java.util.List;

import org.knime.base.node.io.csvwriter.FileWriterSettings;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.WidgetGroupModifier;
import org.knime.node.parameters.Advanced;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.persistence.Persist;
import org.knime.node.parameters.widget.choices.ChoicesProvider;
import org.knime.node.parameters.widget.choices.StringChoicesProvider;

/**
 * Node parameters used to configure CSV file format settings in a DBLoaderNode2. These settings are
 * backwards-compatible to the {@link FileWriterSettings} used within those loaders.
 *
 * <p>
 * Use the {@link #CSVFormatSettings(String)} constructor to set a custom missing value pattern
 * </p>
 * <p>
 * Implement and attach the {@link CSVFormatSettingsModifier} to provide custom choices for the character set.
 * </p>
 *
 *
 * @author Paul Baernreuther
 * @since 5.10
 */
@SuppressWarnings("restriction")
public final class CSVFormatSettings implements NodeParameters {

    /**
     * Use this constructor to use default parameters.
     */
    public CSVFormatSettings() {
        // default constructor
    }

    /**
     * Use this constructor to use non-default paramerters.
     *
     * @param missingValuePattern specific to a certain database
     */
    public CSVFormatSettings(final String missingValuePattern) {
        m_missingValue = missingValuePattern;
    }

    @Advanced
    @Section(title = "CSV Format Settings")
    interface CSVFileFormatSection {
    }

    /**
     * Base class for modifiers of {@link CSVFormatSettings} to be used in conjunction with the {@link Modification}
     * annotation in case the default ui states are not sufficient.
     *
     * @author Paul Baernreuther
     */
    public abstract static class CSVFormatSettingsModifier implements Modification.Modifier {

        List<Class<? extends Modification.Reference>> m_referencesToModify = List.of(//
            ColumnSeparatorReference.class, //
            MissingValueReference.class, //
            QuoteBeginReference.class, //
            QuoteEndReference.class, //
            QuoteReplacementReference.class, //
            LineEndingModeReference.class, //
            CharsetReference.class //
        );

        @Override
        public final void modify(final WidgetGroupModifier group) {
            if (getCharsetChoicesProvider() != null) {
                group.find(CharsetReference.class).modifyAnnotation(ChoicesProvider.class)
                    .withValue(getCharsetChoicesProvider()).modify();
            }
            if (getExternalizedLayout() != null) {
                for (final Class<? extends Modification.Reference> refClass : m_referencesToModify) {
                    group.find(refClass).modifyAnnotation(Layout.class).withValue(getExternalizedLayout()).modify();
                }

            }
        }

        /**
         * Provide a custom choices provider for the character set setting.
         *
         * Default choices provider returns "UTF-8", "ISO-8859-1", and "US-ASCII".
         *
         * @return the choices provider class or null to use the default one
         */
        protected Class<? extends StringChoicesProvider> getCharsetChoicesProvider() {
            return null;
        };

        /**
         * Provide a custom externalized layout for the CSV format settings section.
         *
         * @return the externalized layout class or null to use the default one
         */
        protected Class<?> getExternalizedLayout() {
            return null;
        }

    }

    // Configs copied from FileWriterSettings
    private static final String CFGKEY_SEPARATOR = "colSeparator";

    private static final String CFGKEY_QUOTE_BEGIN = "quoteBegin";

    private static final String CFGKEY_QUOTE_END = "quoteEnd";

    private static final String CFGKEY_QUOTE_REPL = "quoteReplacement";

    private static final String CFGKEY_QUOTE_MODE = "quoteMode";

    private static final String CFGKEY_SEPARATOR_REPL = "sepReplacePattern";

    private static final String CFGKEY_REPL_SEP_IN_STR = "ReplSepInStrings";

    private static final String CFGKEY_COLHEADER = "writeColHeader";

    private static final String CFGKEY_ROWHEADER = "writeRowHeader";

    private static final String CFGKEY_MISSING = "missing";

    private static final String CFGKEY_DEC_SEPARATOR = "decimalSeparator";

    private static final String CFGKEY_LINEENDING = "lineEndingMode";

    private static final String CFGKEY_CHARENCODING = "charSet";

    private static final String CFGKEY_SCIENTIFIC_EXTREMA = "scientificExtrema";

    @Widget(title = "Column separator", description = "The character(s) used to separate columns in the CSV file.")
    @Persist(configKey = CFGKEY_SEPARATOR)
    @Layout(CSVFormatSettings.CSVFileFormatSection.class)
    @Modification.WidgetReference(ColumnSeparatorReference.class)
    String m_columnSeparator = ",";

    interface ColumnSeparatorReference extends Modification.Reference {
    }

    @Widget(title = "Missing value pattern",
        description = "The pattern that represents missing values in the CSV file.")
    @Persist(configKey = CFGKEY_MISSING)
    @Layout(CSVFormatSettings.CSVFileFormatSection.class)
    @Modification.WidgetReference(MissingValueReference.class)
    String m_missingValue = "";

    interface MissingValueReference extends Modification.Reference {
    }

    @Widget(title = "Quote begin", description = "The character(s) used to begin quoted strings in the CSV file.")
    @Persist(configKey = CFGKEY_QUOTE_BEGIN)
    @Layout(CSVFormatSettings.CSVFileFormatSection.class)
    @Modification.WidgetReference(QuoteBeginReference.class)
    String m_quoteBegin = "\"";

    interface QuoteBeginReference extends Modification.Reference {
    }

    @Widget(title = "Quote end", description = "The character(s) used to end quoted strings in the CSV file.")
    @Persist(configKey = CFGKEY_QUOTE_END)
    @Layout(CSVFormatSettings.CSVFileFormatSection.class)
    @Modification.WidgetReference(QuoteEndReference.class)
    String m_quoteEnd = "\"";

    interface QuoteEndReference extends Modification.Reference {
    }

    @Persist(configKey = CFGKEY_QUOTE_MODE)
    String m_quoteMode = "STRINGS";

    @Widget(title = "Quote replacement",
        description = "The character(s) that replace quotes inside quoted strings in the CSV file.")
    @Persist(configKey = CFGKEY_QUOTE_REPL)
    @Layout(CSVFormatSettings.CSVFileFormatSection.class)
    @Modification.WidgetReference(QuoteReplacementReference.class)
    String m_quoteReplacement = "";

    interface QuoteReplacementReference extends Modification.Reference {
    }

    @Persist(configKey = CFGKEY_SEPARATOR_REPL)
    String m_sepReplacePattern = "";

    @Persist(configKey = CFGKEY_REPL_SEP_IN_STR)
    boolean m_replaceSepInStrings;

    @Persist(configKey = CFGKEY_COLHEADER)
    boolean m_writeColumnHeader;

    @Persist(configKey = CFGKEY_ROWHEADER)
    boolean m_writeRowHeader;

    @Persist(configKey = CFGKEY_DEC_SEPARATOR)
    char m_decimalSeparator = '.';

    @Widget(title = "Line ending mode", description = "The line ending characters used in the CSV file.")
    @Persist(configKey = CFGKEY_LINEENDING)
    @Layout(CSVFormatSettings.CSVFileFormatSection.class)
    @Modification.WidgetReference(LineEndingModeReference.class)
    CSVFormatSettings.LineEndingMode m_lineEndingMode = LineEndingMode.SYST;

    interface LineEndingModeReference extends Modification.Reference {
    }

    enum LineEndingMode {
            SYST, LF, CRLF, CR;
    }

    static final class CharsetChoicesProvider implements StringChoicesProvider {

        @Override
        public List<String> choices(final NodeParametersInput context) {
            return List.of("UTF-8", "ISO-8859-1", "US-ASCII");
        }
    }

    @ChoicesProvider(CSVFormatSettings.CharsetChoicesProvider.class)
    @Widget(title = "Character set", description = "The character set used to encode the CSV file.")
    @Persist(configKey = CFGKEY_CHARENCODING)
    @Modification.WidgetReference(CharsetReference.class)
    @Layout(CSVFormatSettings.CSVFileFormatSection.class)
    String m_characterSet = "UTF-8";

    interface CharsetReference extends Modification.Reference {
    }

    @Persist(configKey = CFGKEY_SCIENTIFIC_EXTREMA)
    boolean m_scientificExtrema = true;

}
