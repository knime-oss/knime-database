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
 *   Oct 20, 2017 (Tamas_Pacsay): created
 */
package org.knime.database.ui.generalhelper;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Optional;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.operation.IRunnableWithProgress;
import org.knime.core.node.NodeLogger;
import org.knime.database.ui.guihelper.GuiHelper;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;

/**
 *
 * @author Tamas_Pacsay
 */
public class DriverClassFindJob implements IRunnableWithProgress {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DriverClassFindJob.class);

    public static final String OBJECT_CLASS_NAME = "java/lang/Object";

    public static final String CLASS_FILE_EXTENSION = ".class";

    private List<String> driverClassNames = new ArrayList<>();

    private final String[] driverFileNames;

    private final String interfaceName;

    private final boolean isInterface;

    // TODO : pt++ : new DriverClassFindJob(driver, "java/sql/Driver", true);
    public DriverClassFindJob(final String[] newDriverFileNames, final String newInterfaceName,
        final boolean newIsInterface) {
        if (newDriverFileNames == null) {
            driverFileNames = new String[0];
        } else {
            driverFileNames = new String[newDriverFileNames.length];
            System.arraycopy(newDriverFileNames, 0, driverFileNames, 0, newDriverFileNames.length);
        }

        interfaceName = newInterfaceName;
        isInterface = newIsInterface;
    }

    /**
     * Gets the classes that match the search criteria (exact match, or implements the interface)
     *
     * @return
     */
    public List<String> getDriverClassNames() {
        return driverClassNames;
    }

    @Override
    public void run(final IProgressMonitor monitor) {
        findDriverClasses(monitor);
    }

    // +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
    private void findDriverClasses(final IProgressMonitor monitor) {
        java.util.List<File> libFiles = new ArrayList<>();
        java.util.List<URL> libURLs = new ArrayList<>();

        for (String driverFileName : driverFileNames) {
            File libFile = new File(driverFileName);
            if (libFile != null && libFile.exists()) {

                if (!libFile.isDirectory()) {
                    if (driverFileName.endsWith(".jar")) {
                        libFiles.add(libFile);
                        try {
                            libURLs.add(libFile.toURI().toURL());
                        } catch (MalformedURLException malformedURLException) {
                            LOGGER.debug("findDriverClasses() " + malformedURLException);
                        }
                    }
                } else {
                    // A directory
                    File[] filesInTheDirectory = libFile.listFiles();

                    for (File singleFileInTheDirectory : filesInTheDirectory) {
                        if (singleFileInTheDirectory != null && singleFileInTheDirectory.exists()
                            && singleFileInTheDirectory.getName().endsWith(".jar")) {
                            libFiles.add(singleFileInTheDirectory);
                        }
                    }
                }
            }
        }

        ClassLoader uRlClassLoader = new URLClassLoader(libURLs.toArray(new URL[libURLs.size()]));

        for (File libFile : libFiles) {
            if (monitor.isCanceled()) {
                break;
            }

            findDriverClasses(monitor, uRlClassLoader, libFile);
        }
    }

    private void findDriverClasses(final IProgressMonitor monitor, final ClassLoader findCL, final File libFile) {
        try {
            JarFile currentFile = new JarFile(libFile, false);
            monitor.beginTask(libFile.getName(), currentFile.size());

            for (Enumeration<?> e = currentFile.entries(); e.hasMoreElements();) {
                {
                    if (monitor.isCanceled()) {
                        break;
                    }
                    JarEntry current = (JarEntry)e.nextElement();
                    String fileName = current.getName();
                    if (fileName.endsWith(CLASS_FILE_EXTENSION) && !fileName.contains("$")) { //$NON-NLS-1$ //$NON-NLS-2$
                        String className = fileName.replaceAll("/", ".").replace(CLASS_FILE_EXTENSION, ""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                        monitor.subTask(className);
                        try {
                            if (implementsInterface(currentFile, current, 0)) {
                                driverClassNames.add(className);
                            }
                        } catch (Throwable e1) {
                            // do nothing
                        }
                        monitor.worked(1);
                    }
                }
            }
            monitor.done();
        } catch (IOException ioException) {
            LOGGER.debug("findDriverClasses() : " + ioException);
        }
    }

    private boolean implementsInterface(final JarFile currentFile, final JarEntry current, final int depth)
        throws IOException {
        try (InputStream classStream = currentFile.getInputStream(current)) {
            ClassReader cr = new ClassReader(classStream);
            int access = cr.getAccess();
            if (depth == 0 && ((access & Opcodes.ACC_PUBLIC) == 0 || (access & Opcodes.ACC_ABSTRACT) != 0)) {
                return false;
            }

            final String superName = cr.getSuperName();

            if (isInterface) {
                String[] interfaces = cr.getInterfaces();
                // +++++++++++++++++++++++++++++++++++++++++++++++++++++++++
                // TODO : pt++ : new DriverClassFindJob(driver, "java/sql/Driver", true);
                Optional<String> firstIntfNameFound =
                    Stream.of(interfaces).filter(intf -> intf.equals(interfaceName)).findFirst();
                //                if (ArrayUtils.contains(interfaces, interfaceName)) {
                if (firstIntfNameFound.isPresent()) {
                    return true;
                } else if (!GuiHelper.isEmpty(superName) && !superName.equals(OBJECT_CLASS_NAME)) {
                    // Check recursively
                    JarEntry jarEntry = currentFile.getJarEntry(superName + CLASS_FILE_EXTENSION);
                    if (jarEntry != null) {
                        return implementsInterface(currentFile, jarEntry, depth + 1);
                    }
                }

                for (String intName : interfaces) {
                    JarEntry jarEntry = currentFile.getJarEntry(intName + CLASS_FILE_EXTENSION);
                    if (jarEntry != null) {
                        if (implementsInterface(currentFile, jarEntry, depth + 1)) {
                            return true;
                        }
                    }
                }
            } else if (superName != null) {
                // Superclass
                if (interfaceName.equals(superName)) {
                    return true;
                }
                JarEntry jarEntry = currentFile.getJarEntry(superName + CLASS_FILE_EXTENSION);
                if (jarEntry != null) {
                    if (implementsInterface(currentFile, jarEntry, depth + 1)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}