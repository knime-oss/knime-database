The SQLite jar contains native binaries for macOS. However some of the are not signed
and therefore notarization of a DMG containing the database extension will fail.
Therefore we have to sign these included binaries ourselves and add the modified Jar
to the repository. Using the "fetch jars" way as for the other database drivers
does not work in this case.

Signing has to happen on a macOS system:
1. Unzip the Jar file
2. Unlock the KNIME-Build keychain
3. find . -type f \( -name '*.jnilib' -o -name '*.dylib' \) -exec codesign -f -v --options runtime -s "KNIME GmbH" {} \;
4. Zip the directory back to the original Jar file

