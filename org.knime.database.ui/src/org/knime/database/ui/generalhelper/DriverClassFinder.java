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

package org.knime.database.ui.generalhelper;

import java.io.FileInputStream;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Driver;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.SubMonitor;
import org.eclipse.jface.operation.IRunnableWithProgress;
import org.knime.core.node.NodeLogger;
import org.knime.core.util.Version;
import org.knime.database.util.ArchivePaths;

/**
 * Finds all the non abstract classes in the path/file specified that implement the Driver interface. Can be executed
 * from a IRunnableContext, delivering means to - cancel processing - display progress
 *
 * Based on DatabaseDriverLoader.
 *
 * @author Tamas_Pacsay
 */
public class DriverClassFinder implements IRunnableWithProgress {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DriverClassFinder.class);

    private static final String CLASS_EXTENSION = ".class";

    private static Class<?> loadClass(final URLClassLoader classLoader, final String name)
        throws ClassNotFoundException {
        return classLoader.loadClass(name.substring(0, name.indexOf(CLASS_EXTENSION)).replace('/', '.'));
    }

    private static URL[] toUrls(final List<Path> paths) throws IOException {
        final int size = paths.size();
        final URL[] urls = new URL[size];
        for (int i = 0; i < size; i++) {
            urls[i] = paths.get(i).toUri().toURL();
        }
        return urls;
    }

    private static URLClassLoader createClassLoader(final Map<Path, List<Path>> archives) throws IOException {
        final List<Path> paths = archives.values().stream().flatMap(List::stream)
            .collect(Collectors.toCollection(() -> new ArrayList<>(archives.size())));
        return new URLClassLoader(toUrls(paths));
    }

    private static List<Path> getArchiveFilePaths(final Path origin) {
        final List<Path> paths;
        if (Files.isDirectory(origin, LinkOption.NOFOLLOW_LINKS)) {
            paths = new ArrayList<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(origin)) {
                for (final Path path : stream) {
                    if (Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                        paths.add(path);
                    }
                }
            } catch (final IOException exception) {
                LOGGER.error(exception.getMessage(), exception);
            }
        } else {
            if (!ArchivePaths.isJarOrZipFilePath(origin, LinkOption.NOFOLLOW_LINKS)) {
                LOGGER.error("Unsupported file \"" + origin.toString() + "\". Only zip and jar files are allowed.");
            }

            paths = Collections.singletonList(origin);
        }
        return paths.isEmpty() ? Collections.emptyList() : paths;
    }

    private static String getDriverVersion(final Driver driver) {
        try {
            return new Version(driver.getMajorVersion(), driver.getMinorVersion(), 0).toString();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private final List<String> m_origins;

    private final Map<String, String> m_driverClassVersions = new TreeMap<>();

    /**
     * Construct the class for a single time execution.
     *
     * @param paths the names of the library files/directories search in.
     */
    public DriverClassFinder(final String... paths) {
        final int length = Objects.requireNonNull(paths, "paths").length;
        final String[] copy = new String[length];
        System.arraycopy(paths, 0, copy, 0, length);
        m_origins = Arrays.asList(copy);
    }

    /**
     * Gets the names of the found driver classes.
     *
     * @return a sorted {@link Collection} of driver class names.
     */
    public Map<String, String> getDriverClassVersions() {
        return m_driverClassVersions;
    }

    @Override
    public void run(final IProgressMonitor progressMonitor) throws InvocationTargetException, InterruptedException {
        final SubMonitor subMonitor = SubMonitor.convert(progressMonitor, m_origins.size());
        try {
            final Map<Path, List<Path>> archivePaths = gatherArchivePaths(subMonitor);
            if (archivePaths.isEmpty()) {
                return;
            }
            LOGGER.debug("Search database drivers in archive paths: " + archivePaths);
            findDriversWithServiceLoader(archivePaths, subMonitor);
            if (m_driverClassVersions.isEmpty()) {
                LOGGER.debug("Using fallback solution to find database driver in archive.");
                findDrivers(archivePaths, subMonitor);
            }
            LOGGER.debug("Database drivers found: " + m_driverClassVersions);
        } catch (Exception exception) {
            LOGGER.error(exception.getMessage(), exception);
        } finally {
            subMonitor.worked(1);
            if (progressMonitor != null) {
                progressMonitor.done();
            }
        }
    }

    private Map<Path, List<Path>> gatherArchivePaths(final IProgressMonitor progressMonitor) {
        final Map<Path, List<Path>> archives;
        if (m_origins.isEmpty()) {
            archives = Collections.emptyMap();
        } else {
            archives = new LinkedHashMap<>(m_origins.size());
            for (final String origin : m_origins) {
                if (origin == null) {
                    LOGGER.error("null driver file or directory path.");
                } else {
                    final Path originPath = Paths.get(origin);
                    if (!Files.exists(originPath, LinkOption.NOFOLLOW_LINKS)) {
                        LOGGER.error("The file or directory \"" + origin + "\" does not exist.");
                    } else if (!originPath.isAbsolute()) {
                        LOGGER.error("The path must be absolute.");
                    } else {
                        final List<Path> paths = getArchiveFilePaths(originPath);
                        if (!paths.isEmpty()) {
                            archives.put(originPath, paths);
                        } else {
                            progressMonitor.worked(1);
                        }
                    }
                }
            }
        }
        return archives;
    }

    private void findDriversWithServiceLoader(final Map<Path, List<Path>> archives,
        final IProgressMonitor progressMonitor) {
        try (URLClassLoader classLoader = createClassLoader(archives)) {
            final ServiceLoader<Driver> loader = ServiceLoader.load(Driver.class, classLoader);
            final Map<String, String> driverClassVersions = m_driverClassVersions;
            for (final Driver driver : loader) {
                if (progressMonitor.isCanceled()) {
                    break;
                }
                final String driverVersion = getDriverVersion(driver);
                if (driverVersion != null) {
                    final Class<? extends Driver> driverClass = driver.getClass();
                    driverClassVersions.put(driverClass.getName(), driverVersion);
                }
            }

        } catch (Exception | ServiceConfigurationError e) {
            LOGGER.warn("Exception while finding database driver via service loader: " + e.getMessage(), e);
        }
        progressMonitor.worked(1);
    }

    /**
     * Loads <code>Driver</code> from the given file.
     *
     * @param origin the path of the file or directory to load drivers from.
     * @throws IOException {@link IOException}
     */
    private void findDrivers(final Map<Path, List<Path>> archives, final IProgressMonitor progressMonitor)
        throws IOException {
        try (URLClassLoader classLoader = createClassLoader(archives)) {
            final Map<String, String> driverClassVersions = m_driverClassVersions;
            for (final List<Path> paths : archives.values()) {
                for (final Path path : paths) {
                    if (progressMonitor.isCanceled()) {
                        break;
                    }
                    if (ArchivePaths.hasJarOrZipFileExtension(path)) {
                        try (ZipInputStream stream = new ZipInputStream(new FileInputStream(path.toFile()))) {
                            for (ZipEntry entry = stream.getNextEntry(); entry != null; entry = stream.getNextEntry()) {
                                final String name = entry.getName();
                                if (name.endsWith(CLASS_EXTENSION)) {
                                    try {
                                        final Class<?> type = loadClass(classLoader, name);

                                        if (Driver.class.isAssignableFrom(type)
                                            && (type.getModifiers() & Modifier.ABSTRACT) == 0) {

                                            @SuppressWarnings("unchecked") // Checked in the surrounding condition.
                                            final Class<? extends Driver> driverClass = (Class<? extends Driver>)type;
                                            final String version = getDriverVersion(driverClass.newInstance());

                                            if (version != null) {
                                                driverClassVersions.put(driverClass.getName(), version);
                                            }

                                        }
                                    } catch (ClassNotFoundException | IllegalAccessException | InstantiationException
                                            | NoClassDefFoundError ignored) {
                                        // Ignored.
                                    }
                                }
                            }
                        }
                    }
                }
                progressMonitor.worked(1);
            }
        }
    }

}
