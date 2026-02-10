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
 *   10 Feb 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.util;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import javax.swing.JComponent;

import org.junit.Test;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataTableSpecCreator;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.flowvariable.FlowVariablePortObjectSpec;


/**
 * Tests for the {@link DataTableSpecExtractorService}.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("javadoc")
public class DataTableSpecExtractorServiceTest {

    /** Simple test spec to verify exact class matching. */
    private static class TestSpec implements PortObjectSpec {
        @Override
        public JComponent[] getViews() {
            return new JComponent[0];
        }
    }

    /** Subclass of TestSpec to verify that subclass specs are NOT matched. */
    private static final class TestSpecSubclass extends TestSpec {
        // empty subclass for testing assignable matching
    }

    /** Another test spec type for multi-extractor tests. */
    private static final class AnotherTestSpec implements PortObjectSpec {
        @Override
        public JComponent[] getViews() {
            return new JComponent[0];
        }
    }

    /** Extractor for TestSpec that returns a non-empty DataTableSpec. */
    private static final class TestSpecExtractor implements DataTableSpecExtractor {
        static final DataTableSpec RESULT_SPEC = new DataTableSpecCreator().createSpec();

        @Override
        public Class<? extends PortObjectSpec> getHandledSpecType() {
            return TestSpec.class;
        }

        @Override
        public Optional<DataTableSpec> getDataTableSpec(final PortObjectSpec spec) {
            return Optional.of(RESULT_SPEC);
        }
    }

    /** Extractor that returns empty from getDataTableSpec(). */
    private static final class EmptyResultExtractor implements DataTableSpecExtractor {
        @Override
        public Class<? extends PortObjectSpec> getHandledSpecType() {
            return AnotherTestSpec.class;
        }

        @Override
        public Optional<DataTableSpec> getDataTableSpec(final PortObjectSpec spec) {
            return Optional.empty();
        }
    }

    @Test
    public void testReturnsEmptyOptional() {
        assertFalse("Null spec", new DataTableSpecExtractorService(Map.of()).getDataTableSpec(null).isPresent());

        assertFalse("Empty map",
            new DataTableSpecExtractorService(Map.of()).getDataTableSpec(new TestSpec()).isPresent());
        assertFalse("Null map",
            new DataTableSpecExtractorService(null).getDataTableSpec(new TestSpec()).isPresent());

        final var service = new DataTableSpecExtractorService(Map.of(
            TestSpec.class, new TestSpecExtractor(),
            AnotherTestSpec.class, new EmptyResultExtractor()));

        assertFalse("Unregistered type", service.getDataTableSpec(FlowVariablePortObjectSpec.INSTANCE).isPresent());
        assertFalse("Subclass mismatch", service.getDataTableSpec(new TestSpecSubclass()).isPresent());
        assertFalse("Extractor returns empty", service.getDataTableSpec(new AnotherTestSpec()).isPresent());
    }

    @Test
    public void testSuccessfulExtraction() {
        // Test that correct extractor is selected when multiple are registered
        final var service = new DataTableSpecExtractorService(Map.of(
            TestSpec.class, new TestSpecExtractor(),
            AnotherTestSpec.class, new EmptyResultExtractor()));

        final var result = service.getDataTableSpec(new TestSpec());
        assertTrue("Should find extractor", result.isPresent());
        assertThat("Should return extractor's result", result.get(), is(TestSpecExtractor.RESULT_SPEC));
    }

    @Test
    public void testExtractorMapImmutability() {
        // Ensure the service's internal map cannot be modified externally
        final var extractors = new HashMap<Class<? extends PortObjectSpec>, DataTableSpecExtractor>(
            Map.of(TestSpec.class, new TestSpecExtractor())
        );
        final var service = new DataTableSpecExtractorService(extractors);
        extractors.clear();
        assertTrue("Service should be unaffected by external map modifications",
            service.getDataTableSpec(new TestSpec()).isPresent());
    }

    @Test
    public void testExtractionDelegation() {
        // Verify that the spec passed to the extractor is the same one passed to the service
        final var capturedSpec = new Object[1];
        final var inputSpec = new TestSpec();

        new DataTableSpecExtractorService(Map.of(TestSpec.class, new DataTableSpecExtractor() {
            @Override
            public Class<? extends PortObjectSpec> getHandledSpecType() {
                return TestSpec.class;
            }

            @Override
            public Optional<DataTableSpec> getDataTableSpec(final PortObjectSpec spec) {
                capturedSpec[0] = spec;
                return Optional.empty();
            }
        })).getDataTableSpec(inputSpec);

        assertThat("Extractor should receive the exact same spec instance", capturedSpec[0], is(inputSpec));
    }

    @Test
    public void testGetInstanceReturnsNonNull() {
        assertThat("Singleton instance should not be null", DataTableSpecExtractorService.getInstance() != null,
            is(true));
    }

    @Test
    public void testGetInstanceReturnsSameInstance() {
        assertThat("getInstance should return the same instance", DataTableSpecExtractorService.getInstance(),
            is(DataTableSpecExtractorService.getInstance()));
    }
}
