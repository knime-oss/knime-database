/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Oct 31, 2017 (Tamas_Pacsay): created
 */
package org.knime.database.ui.generalhelper;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Driver;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.SubMonitor;
import org.eclipse.jface.operation.IRunnableWithProgress;
import org.knime.core.node.NodeLogger;

/**
 * Finds all the non abstract classes in the path/file specified that implement the Driver interface.
 * Can be executed from a IRunnableContext, delivering means to
 *  - cancel processing
 *  - display progress
 *
 * Based on DatabaseDriverLoader.
 *
 * @author Tamas_Pacsay
 */
public class FindDriverImplementations  implements IRunnableWithProgress {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(FindDriverImplementations.class);

    private static final String JAR_EXTENSION = ".jar";
    private static final String ZIP_EXTENSION = ".zip";
    private static final String CLASS_EXTENSION = ".class";

//    private final File m_driverFile;
    private final String[] m_driverFileNames;

//    private final Set<File> m_filesContainingDriver = new HashSet<>();
//    private final Set<String> m_driversFound = new HashSet<>();

    private final Map<String, List<String>> m_filesToDrivers = new HashMap<>();

    /**
     * Construct the class for a single time execution.
     *
     * @param driverFileNames the names of the library file / directory that is to be searched.
     */
    public FindDriverImplementations( final String[] driverFileNames) {
        m_driverFileNames = new String[driverFileNames.length];

        System.arraycopy( driverFileNames, 0, m_driverFileNames, 0, driverFileNames.length);
    }

    public Map<String, List<String>> getFilesToDrivers() {
        return m_filesToDrivers;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void run(final IProgressMonitor progressMonitor) throws InvocationTargetException, InterruptedException {

        SubMonitor subMonitor = SubMonitor.convert( progressMonitor, m_driverFileNames.length);

        try {
            for (String fileName : m_driverFileNames) {
                loadDriver( new File(fileName), subMonitor);
            }
        }
        catch ( IOException iOException) {
            LOGGER.error( "run() : " + iOException);

            subMonitor.done();

            throw new InvocationTargetException(iOException);
        }
    }

    /**
     * Loads <code>Driver</code> from the given file.
     *
     * @param file Load driver from.
     * @return The map with loaded drivers in this call
     * @throws IOException {@link IOException}
     */
    private void loadDriver(final File file, final IProgressMonitor progressMonitor) throws IOException {

        if ((file == null) || !file.exists()) {
            throw new IOException( "File \"" + file + "\" does not exist.");
        }

        if (file.isDirectory()) {
            readZipFiles(progressMonitor, file.listFiles());
        }
        else {
            final String fileName = file.getAbsolutePath();

            if (!fileName.endsWith(JAR_EXTENSION) && !fileName.endsWith(ZIP_EXTENSION)) {
                throw new IOException("Unsupported file \"" + file + "\"," + " only zip and jar files are allowed.");
            }

            readZipFiles(progressMonitor, file);
        }
    }

    @SuppressWarnings("resource")
    private void readZipFiles( final IProgressMonitor progressMonitor, final File... files) throws IOException {
        final List<String> driversFound = new ArrayList<>();

        final URL[] classURLs = new URL[files.length];
        for (int i = 0, length = files.length; i < length; i++) {
            classURLs[i] = files[i].toURI().toURL();
        }

        final ClassLoader fileClassLoader = new URLClassLoader(classURLs, ClassLoader.getSystemClassLoader());

        SubMonitor subMonitor = SubMonitor.convert(progressMonitor, files.length);

        for (File file : files) {
            final String fileName = file.getName();

            if (subMonitor.isCanceled()) {
                break;
            }

            if (!fileName.endsWith(JAR_EXTENSION) && !fileName.endsWith(ZIP_EXTENSION)) {
                subMonitor.worked(1);

                continue;
            }

            try (ZipInputStream is = new ZipInputStream(new FileInputStream(file))) {
                ZipEntry entry;

                while ((entry = is.getNextEntry()) != null) {
                    String name = entry.getName();

                    if (name.endsWith(CLASS_EXTENSION)) {
                        Class<?> driverClass = loadClass(name, fileClassLoader);
                        if ((driverClass != null) && Driver.class.isAssignableFrom(driverClass) && ((driverClass.getModifiers() & Modifier.ABSTRACT) == 0)) {
                            driversFound.add(driverClass.getName()); // maybe : .getCanonicalName()
                        }
                    }
                }

                if ( !driversFound.isEmpty() ) {
                    m_filesToDrivers.put(fileName, driversFound);

                    subMonitor.worked(1);
                }
            }

        }

//        subMonitor.done(); TODO : pt++

        progressMonitor.done();
    }

    private Class<?> loadClass(final String name, final ClassLoader classLoader) {
        String newName = name.substring(0, name.indexOf(CLASS_EXTENSION));
        String className = newName.replace('/', '.');

        if (classLoader != null) {
            try {
                return classLoader.loadClass(className);
            } catch (ClassNotFoundException | NoClassDefFoundError ex) {
                // ignore it
            }
        }

        return null;
    }

}
