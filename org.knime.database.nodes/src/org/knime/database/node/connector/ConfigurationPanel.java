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
 */

package org.knime.database.node.connector;

import static java.util.Objects.requireNonNull;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DIALECT_IS_NOT_SELECTED;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_IS_NOT_SELECTED;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_NONE_REGISTERED;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_TYPES_ARE_NOT_AVAILABLE;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_TYPE_IS_NOT_SELETCED;
import static org.knime.database.node.connector.DBConnectorUIHelper.DB_TYPE_DEFAULT;
import static org.knime.database.node.connector.DBConnectorUIHelper.INSETS_FIELD;
import static org.knime.database.node.connector.DBConnectorUIHelper.INSETS_LABEL;
import static org.knime.database.node.connector.DBConnectorUIHelper.getDefaultDialect;
import static org.knime.database.node.util.swing.SwingHelper.findComboBoxModelItem;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import org.apache.commons.lang3.ArrayUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.connector.domain.DBDialectUI;
import org.knime.database.node.connector.domain.DBDriverUI;
import org.knime.database.node.connector.domain.DBTypeUI;
import org.knime.database.node.connector.file.DatabaseFileLocationPanel;
import org.knime.database.node.util.swing.SwingHelper;

/**
 * A UI panel class to change the database {@linkplain DBSessionSettings session settings}.
 *
 * @param <S> the type of the {@linkplain DBSessionSettings session settings} to be used.
 * @author Viktor Buria
 */
public class ConfigurationPanel<S extends DBSessionSettings> extends JPanel {

    private static final long serialVersionUID = -8346714035109561362L;

    /**
     * Constraints used for laying the panel out.
     */
    private final GridBagConstraints m_gbc = new GridBagConstraints();

    private final Supplier<DBTypeUI[]> m_availableDBTypesSupplier;

    private final boolean m_multipleDBTypes;

    private final Function<DBTypeUI, DBDialectUI[]> m_availableDialectsFunction;

    private final Function<DBTypeUI, DBDriverUI[]> m_availableDriversFunction;

    private final JLabel m_dbTypeLabel = new JLabel("Database Type:", SwingConstants.LEFT);

    private final JComboBox<DBTypeUI> m_dbType = new JComboBox<>();

    private final JComboBox<DBDialectUI> m_dialect = new JComboBox<>();

    private final JComboBox<DBDriverUI> m_driver = new JComboBox<>();

    private final JCheckBox m_useLatestDriver = new JCheckBox("Use latest driver version available");

    /**
     * Constructs a database {@linkplain ConfigurationPanel configuration panel}.
     *
     * @param title the title of the database {@linkplain DatabaseFileLocationPanel configuration panel}
     * @param availableDBTypesSupplier the {@link Supplier} for getting {@linkplain DBTypeUI database types}
     * @param availableDialectsFunction the {@link Function} for getting {@linkplain DBTypeUI database dialects}
     * @param availableDriversFunction the {@link Function} for getting {@linkplain DBTypeUI database drivers}
     */
    public ConfigurationPanel(final String title, final Supplier<DBTypeUI[]> availableDBTypesSupplier,
        final Function<DBTypeUI, DBDialectUI[]> availableDialectsFunction,
        final Function<DBTypeUI, DBDriverUI[]> availableDriversFunction) {
        super(new GridBagLayout());
        m_availableDBTypesSupplier = requireNonNull(availableDBTypesSupplier, "availableDBTypesSupplier");
        m_multipleDBTypes = availableDBTypesSupplier.get().length > 1;
        m_availableDialectsFunction = requireNonNull(availableDialectsFunction, "availableDialectsFunction");
        m_availableDriversFunction = requireNonNull(availableDriversFunction, "availableDriversFunction");

        m_driver.setRenderer(new DriverComboBoxToolTipRenderer());
        m_driver.setEnabled(!m_useLatestDriver.isSelected());
        m_useLatestDriver.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(final ActionEvent e) {
                final var useLatest = ((JCheckBox)e.getSource()).isSelected();
                if (useLatest) {
                    m_driver.setEnabled(false);
                    SwingHelper.selectFirstItem(m_driver);
                } else {
                    m_driver.setEnabled(true);
                }
            }
        });

        initializePanel(title);

        registerConnectionTabListeners();
    }

    /**
     * Gets the current {@link GridBagLayout} constraints. You should re-use the constraints when extending this panel.
     *
     * @return this panel's {@link GridBagLayout}.
     */
    public GridBagConstraints getGridBagConstraints() {
        return m_gbc;
    }

    /**
     * Gets the chosen {@linkplain DBTypeUI database type}.
     *
     * @return the current {@linkplain DBTypeUI database type}
     */
    public DBTypeUI getDBType() {
        return (DBTypeUI)m_dbType.getSelectedItem();
    }

    /**
     * Gets the chosen {@linkplain DBDialectUI database dialect}.
     *
     * @return the current {@linkplain DBDialectUI database dialect}
     */
    public DBDialectUI getDialect() {
        return (DBDialectUI)m_dialect.getSelectedItem();
    }

    /**
     * Gets the chosen {@linkplain DBDriverUI database driver}.
     *
     * @return the current {@linkplain DBDriverUI database driver}
     */
    public DBDriverUI getDriver() {
        return (DBDriverUI)m_driver.getSelectedItem();
    }

    private void initializePanel(final String title) {
        setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), title));

        m_gbc.anchor = GridBagConstraints.LINE_START;
        // line: DB Type
        m_gbc.fill = GridBagConstraints.HORIZONTAL;
        m_gbc.gridy = 0;
        m_gbc.gridx = 0;
        m_gbc.gridwidth = 1;
        m_gbc.weightx = 0;
        m_gbc.insets = INSETS_LABEL;
        add(m_dbTypeLabel, m_gbc);
        m_gbc.gridx++;
        m_gbc.insets = INSETS_FIELD;
        m_gbc.ipadx = 10;
        m_gbc.weightx = 1;
        add(m_dbType, m_gbc);
        // line: DB Dialect
        final JLabel dialectLabel = new JLabel("Database Dialect:", SwingConstants.LEFT);
        m_gbc.gridy++;
        m_gbc.gridx = 0;
        m_gbc.weightx = 0;
        m_gbc.insets = INSETS_LABEL;
        add(dialectLabel, m_gbc);
        m_gbc.gridx++;
        m_gbc.insets = INSETS_FIELD;
        m_gbc.ipadx = 10;
        m_gbc.weightx = 1;
        add(m_dialect, m_gbc);

        // line: Driver Name
        final JLabel driverLabel = new JLabel("Database Driver:", SwingConstants.LEFT);
        m_gbc.gridy++;
        m_gbc.gridx = 0;
        m_gbc.ipadx = 0;
        m_gbc.weightx = 0;
        m_gbc.insets = INSETS_LABEL;
        add(driverLabel, m_gbc);
        m_gbc.gridx++;
        m_gbc.weightx = 1;
        m_gbc.insets = INSETS_FIELD;
        add(m_useLatestDriver, m_gbc);

        m_gbc.gridy++;
        m_gbc.gridx = 0;
        m_gbc.ipadx = 0;
        m_gbc.weightx = 0;
        m_gbc.insets = INSETS_LABEL;
        add(new JLabel(), m_gbc);
        m_gbc.gridx++;
        m_gbc.weightx = 1;
        m_gbc.insets = INSETS_FIELD;
        add(m_driver, m_gbc);

        m_driver.setRenderer(new DriverComboBoxToolTipRenderer());
    }

    //********************** Action Listeners **********************

    /**
     * Adds an {@link ActionListener} to the {@linkplain DBTypeUI database type} combo box.
     *
     * @param listener the {@link ActionListener} to add
     */
    public void addDBTypeActionListener(final ActionListener listener) {
        m_dbType.addActionListener(listener);
    }

    /**
     * Adds an {@link ActionListener} to the {@linkplain DBDialectUI database dialect} combo box.
     *
     * @param listener the {@link ActionListener} to add
     */
    public void addDialectActionListener(final ActionListener listener) {
        m_dialect.addActionListener(listener);
    }

    /**
     * Adds an {@link ActionListener} to the {@linkplain DBDriverUI database driver} combo box.
     *
     * @param listener the {@link ActionListener} to add
     */
    public void addDriverActionListener(final ActionListener listener) {
        m_driver.addActionListener(listener);
    }

    private void registerConnectionTabListeners() {
        addDBTypeActionListener(event -> {
            refreshDialects();
            refreshDrivers();
        });

        addDriverActionListener(event -> {
            final DBDriverUI driverUI = (DBDriverUI)m_driver.getSelectedItem();
            m_driver.setToolTipText(driverUI.getToolTip());
        });
    }

    private void refreshDBTypes() {
        m_dbType.setModel(new DefaultComboBoxModel<>(m_availableDBTypesSupplier.get()));
        SwingHelper.setVisible(m_multipleDBTypes, m_dbTypeLabel, m_dbType);
    }

    private void refreshDialects() {
        final DBTypeUI dbTypeUI = getDBType();
        final DBDialectUI[] dialects = m_availableDialectsFunction.apply(dbTypeUI);
        m_dialect.setModel(new DefaultComboBoxModel<>(dialects));
        m_dialect.setSelectedItem(getDefaultDialect(dbTypeUI));
    }

    private void refreshDrivers() {
        final var dbType = getDBType();
        final DBDriverUI[] drivers = m_availableDriversFunction.apply(dbType);
        if (!ArrayUtils.isEmpty(drivers)) {
            //ensure that the drivers are sorted from latest version to oldest version
            Arrays.sort(drivers);
        }
        m_driver.setModel(new DefaultComboBoxModel<>(drivers));
        SwingHelper.selectFirstItem(m_driver);
    }

    //********************** Save / Load Settings **********************

    /**
     * Updates the settings object with this component's values.
     *
     * @param settings the server-based database connector {@linkplain DBSessionSettings settings}
     * @throws InvalidSettingsException if settings are invalid
     */
    public void updateSettings(final S settings) throws InvalidSettingsException {
        final DBTypeUI dbType = getDBType();
        if (dbType == null) {
            throw new InvalidSettingsException(DATABASE_TYPE_IS_NOT_SELETCED);
        }
        settings.setDBType(dbType.getId());

        final DBDialectUI dialect = getDialect();
        if (dialect == null) {
            throw new InvalidSettingsException(DATABASE_DIALECT_IS_NOT_SELECTED);
        }
        settings.setDialect(dialect.getId());

        final DBDriverUI driver = getDriver();
        if (driver == null) {
            if (m_useLatestDriver.isSelected()) {
                throw new InvalidSettingsException(String.format(DATABASE_DRIVER_NONE_REGISTERED, dbType.getName()));
            }
            throw new InvalidSettingsException(DATABASE_DRIVER_IS_NOT_SELECTED);
        }
        settings.setUseLatestDriver(m_useLatestDriver.isSelected());
        settings.setDriver(driver.getId());
    }

    /**
     * Updates this component with the values from the settings object.
     *
     * @param settings the database {@linkplain DBSessionSettings session settings}
     * @param specs the incoming port specifications
     * @throws NotConfigurableException if the dialog should not open because necessary information is missing
     */
    public void updateComponent(final S settings, final PortObjectSpec[] specs) throws NotConfigurableException {

        refreshDBTypes();

        // DB Types
        final String dbTypeId = settings.getDBType();
        final Optional<DBTypeUI> dbType =
            findComboBoxModelItem(m_dbType.getModel(), item -> item.getId().equals(dbTypeId));
        if (dbType.isPresent()) {
            m_dbType.setSelectedItem(dbType.get());
        } else {
            if (m_multipleDBTypes) {
                m_dbType.setSelectedItem(DB_TYPE_DEFAULT);
            } else {
                if (m_dbType.getModel().getSize() == 0) {
                    throw new NotConfigurableException(DATABASE_TYPES_ARE_NOT_AVAILABLE);
                }
                SwingHelper.selectFirstItem(m_dbType);
            }
        }

        // SQL Dialects
        final String dialectName = settings.getDialect();
        final Optional<DBDialectUI> dialect =
            findComboBoxModelItem(m_dialect.getModel(), item -> item.getId().equals(dialectName));
        if (dialect.isPresent()) {
            m_dialect.setSelectedItem(dialect.get());
        } else {
            m_dialect.setSelectedItem(getDefaultDialect(getDBType()));
        }

        // Drivers
        m_useLatestDriver.setSelected(settings.useLatestDriver());
        final String driverId = settings.getDriver();
        final Predicate<DBDriverUI> driverPredicate = t -> t.getId().equals(driverId);
        final Optional<DBDriverUI> driver = findComboBoxModelItem(m_driver.getModel(), driverPredicate);
        if (driver.isPresent()) {
            m_driver.setSelectedItem(driver.get());
        } else {
            SwingHelper.selectFirstItem(m_driver);
        }
        m_driver.setEnabled(!m_useLatestDriver.isSelected());
    }

}
