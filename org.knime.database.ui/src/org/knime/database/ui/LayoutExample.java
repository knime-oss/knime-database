package org.knime.database.ui;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.List;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Text;

public final class LayoutExample {
    public static void main(final String[] args) {
        Display display = new Display();
        Shell shell = new Shell(display);
        // Create the layout.
        GridLayout layout = new GridLayout(4, false);
        // Set the layout into the composite.
        shell.setLayout(layout);

        //First row : Driver Name / Driver Type
        Label nameLabel = new Label(shell, SWT.NONE);
        nameLabel.setText("Driver Name:");
        Text nameText = new Text(shell, SWT.BORDER);
        GridData gridData = new GridData();
        gridData.horizontalAlignment = SWT.FILL;
        gridData.grabExcessHorizontalSpace = true;
        nameText.setLayoutData(gridData);
        nameText.setText("Text grows horizontally");

        Label typeLabel = new Label(shell, SWT.NONE);
        typeLabel.setText("Driver Type:");
        Combo typeCombo = new Combo(shell, SWT.BORDER | SWT.READ_ONLY);
        typeCombo.setItems(new String[]{"Oracle", "MySQL", "Postgre"});
        gridData = new GridData();
        gridData.horizontalAlignment = SWT.FILL;
        gridData.grabExcessHorizontalSpace = true;
        typeCombo.setLayoutData(gridData);

        //Second row : Default port
        Label portLabel = new Label(shell, SWT.NONE);
        portLabel.setText("Default port:");
        Spinner portSpinner = new Spinner(shell, SWT.BORDER);
        portSpinner.setDigits(21050);
        portSpinner.setValues(21050, 0, 65535, 0, 1, 100);
        gridData = new GridData();
        gridData.horizontalAlignment = SWT.FILL;
        gridData.grabExcessHorizontalSpace = true;
        portSpinner.setLayoutData(gridData);

        Label fillLabel = new Label(shell, SWT.NONE);
        gridData = new GridData();
        gridData.horizontalSpan = 2;
        fillLabel.setLayoutData(gridData);

        //Third row
        Label filesLabel = new Label(shell, SWT.NONE);
        filesLabel.setText("Files and directories");
        gridData = new GridData();
        gridData.horizontalSpan = 4;
        gridData.horizontalAlignment = SWT.BEGINNING;
        filesLabel.setLayoutData(gridData);

        //Fourth to sixt row
        List files = new List(shell, SWT.SINGLE | SWT.BORDER | SWT.V_SCROLL);
        files.setItems(new String[]{"c:/temp/myjdbc.jar", "c:/temp/hive", "c:/temp/myjdbc2.jar", "c:/temp/impala",
            "c:/temp/myjdbc6.jar", "c:/temp/oracle", "c:/temp/myjdbc9.jar", "c:/temp/mysql"});
        gridData = new GridData(GridData.FILL, GridData.FILL, true, false);
        gridData.horizontalSpan = 3;
        gridData.verticalSpan = 3;
        int listHeight = files.getItemHeight() * 5;
        Rectangle trim = files.computeTrim(0, 0, 0, listHeight);
        gridData.heightHint = trim.height;
        files.setLayoutData(gridData);

        Button addFile = new Button(shell, SWT.PUSH);
        addFile.setText("Add files");
        gridData = new GridData(GridData.FILL, GridData.CENTER, false, false);
        gridData.horizontalIndent = 5;
        addFile.setLayoutData(gridData);

        Button addDir = new Button(shell, SWT.PUSH);
        addDir.setText("Add directory");
        gridData = new GridData(GridData.FILL, GridData.CENTER, false, false);
        gridData.horizontalIndent = 5;
        addDir.setLayoutData(gridData);

        Button delete = new Button(shell, SWT.PUSH);
        delete.setText("Delete");
        gridData = new GridData(GridData.FILL, GridData.BEGINNING, false, false);
        gridData.horizontalIndent = 5;
        delete.setLayoutData(gridData);

        //Seventh row
        Label classLabel = new Label(shell, SWT.NONE);
        classLabel.setText("Driver Class:");
        Combo classCombo = new Combo(shell, SWT.BORDER);
        classCombo.setItems(new String[]{"oracle.thin", "oracle.fat"});
        classCombo.setToolTipText("Press 'Find class' button to search for available driver classes");
        gridData = new GridData();
        gridData.horizontalSpan = 2;
        gridData.horizontalAlignment = SWT.FILL;
        gridData.grabExcessHorizontalSpace = true;
        classCombo.setLayoutData(gridData);

        Button findClass = new Button(shell, SWT.PUSH);
        findClass.setText("Find class");
        gridData = new GridData(GridData.FILL, GridData.CENTER, false, false);
        gridData.horizontalIndent = 5;
        findClass.setLayoutData(gridData);

        shell.pack();
        shell.open();

        while (!shell.isDisposed()) {
            if (!display.readAndDispatch()) {
                display.sleep();
            }
        }
    }

    private LayoutExample() {
        throw new UnsupportedOperationException();
    }

}
