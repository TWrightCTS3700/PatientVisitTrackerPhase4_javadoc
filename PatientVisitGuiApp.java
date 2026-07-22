package patienttracker;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Runs the Phase 4 Swing GUI for the Patient Visit Tracker.
 * This class lets the user work with the SQLite database through buttons and forms.
 */
public final class PatientVisitGuiApp {
    private final PatientVisitDatabase database;
    private final JTextField fileField;
    private final JTextField visitIdField;
    private final JTextField patientNameField;
    private final JTextField visitDateField;
    private final JTextField reasonField;
    private final JTextField providerField;
    private final JComboBox<String> followUpBox;
    private final DefaultTableModel tableModel;
    private final JLabel statusLabel;
    private int selectedVisitId;

    /**
     * Creates the GUI app and prepares the form fields.
     */
    public PatientVisitGuiApp() {
        database = new PatientVisitDatabase();
        fileField = new JTextField("No database selected", 24);
        fileField.setEditable(false);
        visitIdField = new JTextField(12);
        patientNameField = new JTextField(18);
        visitDateField = new JTextField("2027-01-01", 12);
        reasonField = new JTextField(18);
        providerField = new JTextField(18);
        followUpBox = new JComboBox<>(new String[] {"Yes", "No"});
        tableModel = new DefaultTableModel(
                new String[] {"Visit ID", "Patient Name", "Date", "Reason", "Provider", "Follow-Up"},
                0);
        statusLabel = new JLabel("Ready.");
        selectedVisitId = -1;
    }

    /**
     * Starts the GUI program.
     *
     * @param args command line arguments are not used
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new PatientVisitGuiApp().showWindow());
    }

    private void showWindow() {
        JFrame frame = new JFrame("Patient Visit Tracker - Phase 4");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1050, 650);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout());

        frame.add(createHeaderPanel(), BorderLayout.NORTH);
        frame.add(createMainPanel(), BorderLayout.CENTER);
        frame.add(createStatusPanel(), BorderLayout.SOUTH);

        frame.setVisible(true);
    }

    private JPanel createHeaderPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(21, 85, 96));
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("Patient Visit Tracker");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Arial", Font.BOLD, 26));

        JLabel subtitle = new JLabel("Phase 4 SQLite Database");
        subtitle.setForeground(new Color(215, 230, 235));
        subtitle.setFont(new Font("Arial", Font.PLAIN, 15));

        panel.add(title, BorderLayout.WEST);
        panel.add(subtitle, BorderLayout.EAST);
        return panel;
    }

    private JPanel createMainPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(new Color(238, 240, 242));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        panel.add(createFilePanel(), BorderLayout.NORTH);
        panel.add(createTablePanel(), BorderLayout.CENTER);
        panel.add(createFormPanel(), BorderLayout.EAST);
        return panel;
    }

    private JPanel createFilePanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBackground(new Color(238, 240, 242));

        JButton browseButton = new JButton("Choose Database");

        browseButton.addActionListener(event -> browseForFile());

        panel.add(new JLabel("Selected database:"));
        panel.add(fileField);
        panel.add(browseButton);
        return panel;
    }

    private JScrollPane createTablePanel() {
        JTable table = new JTable(tableModel);
        table.setFillsViewportHeight(true);
        table.setRowHeight(24);
        table.getTableHeader().setBackground(new Color(60, 64, 67));
        table.getTableHeader().setForeground(Color.WHITE);

        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                fillFieldsFromSelectedRow(table.getSelectedRow());
            }
        });

        return new JScrollPane(table);
    }

    private JPanel createFormPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(190, 195, 199)),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));

        GridBagConstraints label = new GridBagConstraints();
        label.gridx = 0;
        label.gridy = 0;
        label.anchor = GridBagConstraints.WEST;
        label.insets = new Insets(6, 4, 6, 8);

        GridBagConstraints field = new GridBagConstraints();
        field.gridx = 1;
        field.gridy = 0;
        field.fill = GridBagConstraints.HORIZONTAL;
        field.weightx = 1;
        field.insets = new Insets(6, 4, 6, 4);

        addRow(panel, label, field, "Visit ID", visitIdField);
        addRow(panel, label, field, "Patient Name", patientNameField);
        addRow(panel, label, field, "Visit Date", visitDateField);
        addRow(panel, label, field, "Reason", reasonField);
        addRow(panel, label, field, "Provider", providerField);
        addRow(panel, label, field, "Follow-Up", followUpBox);

        JPanel buttonPanel = new JPanel(new GridBagLayout());
        buttonPanel.setBackground(Color.WHITE);

        addButton(buttonPanel, "Add", 0, event -> addVisit());
        addButton(buttonPanel, "Update", 1, event -> updateVisit());
        addButton(buttonPanel, "Delete", 2, event -> deleteVisit());
        addButton(buttonPanel, "Display All", 3, event -> displayVisits());
        addButton(buttonPanel, "Count Follow-Ups", 4, event -> countFollowUps());
        addButton(buttonPanel, "Clear Fields", 5, event -> clearFields());
        addButton(buttonPanel, "Exit", 6, event -> System.exit(0));

        GridBagConstraints buttons = new GridBagConstraints();
        buttons.gridx = 0;
        buttons.gridy = label.gridy + 1;
        buttons.gridwidth = 2;
        buttons.fill = GridBagConstraints.HORIZONTAL;
        buttons.insets = new Insets(12, 4, 4, 4);
        panel.add(buttonPanel, buttons);

        return panel;
    }

    private JPanel createStatusPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(60, 64, 67));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        statusLabel.setForeground(Color.WHITE);
        panel.add(statusLabel, BorderLayout.WEST);
        return panel;
    }

    private void addRow(JPanel panel, GridBagConstraints label, GridBagConstraints field,
            String text, java.awt.Component input) {
        panel.add(new JLabel(text + ":"), label);
        panel.add(input, field);
        label.gridy++;
        field.gridy++;
    }

    private void addButton(JPanel panel, String text, int row,
            java.awt.event.ActionListener listener) {
        JButton button = new JButton(text);
        button.addActionListener(listener);

        GridBagConstraints position = new GridBagConstraints();
        position.gridx = 0;
        position.gridy = row;
        position.fill = GridBagConstraints.HORIZONTAL;
        position.weightx = 1;
        position.insets = new Insets(4, 0, 4, 0);
        panel.add(button, position);
    }

    private void browseForFile() {
        JFileChooser chooser = new JFileChooser();
        int result = chooser.showOpenDialog(null);

        if (result == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            fileField.setText(file.getPath());
            connectDatabase(file);
        }
    }

    private void connectDatabase(File file) {
        try {
            int loaded = database.connect(file.getPath());
            refreshTable();
            showStatus("Loaded " + loaded + " patient visit records.");
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            showStatus("Database error: " + exception.getMessage());
        }
    }

    private void displayVisits() {
        if (!requireDatabase()) {
            return;
        }

        try {
            refreshTable();
            showStatus("Displaying " + database.countAllVisits() + " patient visit records.");
        } catch (SQLException exception) {
            showStatus("Database error: " + exception.getMessage());
        }
    }

    private void addVisit() {
        if (!requireDatabase()) {
            return;
        }

        Integer visitId = readVisitId();

        if (visitId == null) {
            return;
        }

        try {
            if (database.findVisit(visitId) != null) {
                showStatus("Add failed: Visit ID " + visitId + " already exists.");
                return;
            }
        } catch (SQLException exception) {
            showStatus("Database error: " + exception.getMessage());
            return;
        }

        PatientVisit visit = buildVisit(visitId);

        if (visit == null) {
            return;
        }
        try {
            if (database.addVisit(visit)) {
                refreshTable();
                clearFields();
                showStatus("Patient visit " + visitId + " was added.");
            } else {
                showStatus("Add failed: Visit ID " + visitId + " already exists.");
            }
        } catch (SQLException exception) {
            showStatus("Database error: " + exception.getMessage());
        }
    }

    private void updateVisit() {
        if (!requireDatabase()) {
            return;
        }

        Integer visitId = readVisitId();

        if (visitId == null) {
            return;
        }

        int originalId = visitId;
        if (selectedVisitId != -1) {
            originalId = selectedVisitId;
        }

        try {
            if (database.findVisit(originalId) == null) {
                showStatus("Update failed: Visit ID " + originalId + " does not exist.");
                return;
            }
        } catch (SQLException exception) {
            showStatus("Database error: " + exception.getMessage());
            return;
        }

        PatientVisit updatedVisit = buildVisit(visitId);

        if (updatedVisit == null) {
            return;
        }
        try {
            if (database.updateVisit(originalId, updatedVisit)) {
                refreshTable();
                selectedVisitId = visitId;
                showStatus("Patient visit " + originalId + " was updated.");
            } else {
                showStatus("Update failed: The updated Visit ID is already in use.");
            }
        } catch (SQLException exception) {
            showStatus("Database error: " + exception.getMessage());
        }
    }

    private void deleteVisit() {
        if (!requireDatabase()) {
            return;
        }

        Integer visitId = readVisitId();

        if (visitId == null) {
            return;
        }
        try {
            if (database.deleteVisit(visitId)) {
                refreshTable();
                clearFields();
                showStatus("Patient visit " + visitId + " was deleted.");
            } else {
                showStatus("Delete failed: Visit ID " + visitId + " does not exist.");
            }
        } catch (SQLException exception) {
            showStatus("Database error: " + exception.getMessage());
        }
    }

    private void countFollowUps() {
        if (!requireDatabase()) {
            return;
        }

        int count;

        try {
            count = database.countFollowUps();
        } catch (SQLException exception) {
            showStatus("Database error: " + exception.getMessage());
            return;
        }

        if (count == 1) {
            showStatus("Follow-up result: 1 patient visit requires follow-up.");
        } else {
            showStatus("Follow-up result: " + count + " patient visits require follow-up.");
        }
    }

    private Integer readVisitId() {
        String input = visitIdField.getText().trim();

        try {
            int visitId = Integer.parseInt(input);

            if (visitId >= 1 && visitId <= 999999) {
                return visitId;
            }
            showStatus("Visit ID must be a whole number from 1 to 999999.");
        } catch (NumberFormatException exception) {
            showStatus("Visit ID must be a whole number from 1 to 999999.");
        }
        return null;
    }

    private PatientVisit buildVisit(int visitId) {
        try {
            LocalDate visitDate = LocalDate.parse(visitDateField.getText().trim());
            boolean followUp = followUpBox.getSelectedItem().equals("Yes");

            return new PatientVisit(
                    visitId,
                    patientNameField.getText(),
                    visitDate,
                    reasonField.getText(),
                    providerField.getText(),
                    followUp);
        } catch (DateTimeParseException exception) {
            showStatus("Visit date must use YYYY-MM-DD.");
        } catch (IllegalArgumentException exception) {
            showStatus(exception.getMessage());
        }
        return null;
    }

    private void refreshTable() throws SQLException {
        ArrayList<PatientVisit> visits = database.getAllVisits();
        tableModel.setRowCount(0);

        for (PatientVisit visit : visits) {
            String followUpText = "No";

            if (visit.isFollowUpNeeded()) {
                followUpText = "Yes";
            }

            tableModel.addRow(new Object[] {
                    visit.getVisitId(),
                    visit.getPatientName(),
                    visit.getVisitDate(),
                    visit.getReasonForVisit(),
                    visit.getProviderName(),
                    followUpText
            });
        }
    }

    private void fillFieldsFromSelectedRow(int row) {
        selectedVisitId = (Integer) tableModel.getValueAt(row, 0);
        visitIdField.setText(String.valueOf(tableModel.getValueAt(row, 0)));
        patientNameField.setText(String.valueOf(tableModel.getValueAt(row, 1)));
        visitDateField.setText(String.valueOf(tableModel.getValueAt(row, 2)));
        reasonField.setText(String.valueOf(tableModel.getValueAt(row, 3)));
        providerField.setText(String.valueOf(tableModel.getValueAt(row, 4)));
        followUpBox.setSelectedItem(String.valueOf(tableModel.getValueAt(row, 5)));
        showStatus("Selected visit " + selectedVisitId + " for viewing or updating.");
    }

    private void clearFields() {
        selectedVisitId = -1;
        visitIdField.setText("");
        patientNameField.setText("");
        visitDateField.setText("2027-01-01");
        reasonField.setText("");
        providerField.setText("");
        followUpBox.setSelectedItem("Yes");
    }

    private void showStatus(String message) {
        statusLabel.setText(message);
    }

    private boolean requireDatabase() {
        if (database.isConnected()) {
            return true;
        }

        showStatus("Choose a SQLite database before using this option.");
        return false;
    }

}
