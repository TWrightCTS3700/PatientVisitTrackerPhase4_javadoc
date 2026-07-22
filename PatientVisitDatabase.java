package patienttracker;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;

/**
 * Connects the Patient Visit Tracker to a SQLite database.
 * This class handles the database work for the GUI.
 */
public final class PatientVisitDatabase {
    private String databasePath;

    /**
     * Creates a database helper with no database selected yet.
     */
    public PatientVisitDatabase() {
        databasePath = null;
    }

    /**
     * Connects to the selected database file.
     *
     * @param databasePath the path to the SQLite database file
     * @return the number of visits in the database
     * @throws SQLException if the database cannot be used
     */
    public int connect(String databasePath) throws SQLException {
        this.databasePath = databasePath;
        createTableIfNeeded();
        return countAllVisits();
    }

    /**
     * Checks if a database has been selected.
     *
     * @return true if the database is connected
     */
    public boolean isConnected() {
        return databasePath != null && !databasePath.isBlank();
    }

    /**
     * Gets all patient visits from the database.
     *
     * @return a list of patient visits
     * @throws SQLException if the database cannot be read
     */
    public ArrayList<PatientVisit> getAllVisits() throws SQLException {
        ArrayList<PatientVisit> visits = new ArrayList<>();
        String sql = "SELECT visit_id, patient_name, visit_date, reason_for_visit, "
                + "provider_name, follow_up_needed FROM patient_visits ORDER BY visit_id";

        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet results = statement.executeQuery()) {

            while (results.next()) {
                visits.add(makeVisit(results));
            }
        }
        return visits;
    }

    /**
     * Finds one visit by its ID.
     *
     * @param visitId the visit ID to search for
     * @return the matching visit, or null if it is not found
     * @throws SQLException if the database cannot be read
     */
    public PatientVisit findVisit(int visitId) throws SQLException {
        String sql = "SELECT visit_id, patient_name, visit_date, reason_for_visit, "
                + "provider_name, follow_up_needed FROM patient_visits WHERE visit_id = ?";

        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, visitId);

            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    return makeVisit(results);
                }
            }
        }
        return null;
    }

    /**
     * Adds a patient visit to the database.
     *
     * @param visit the visit to add
     * @return true if the visit was added
     * @throws SQLException if the database cannot be changed
     */
    public boolean addVisit(PatientVisit visit) throws SQLException {
        if (visit == null || findVisit(visit.getVisitId()) != null) {
            return false;
        }

        String sql = "INSERT INTO patient_visits "
                + "(visit_id, patient_name, visit_date, reason_for_visit, provider_name, follow_up_needed) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            fillVisitStatement(statement, visit);
            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Updates an existing patient visit.
     *
     * @param originalVisitId the ID of the visit being changed
     * @param updatedVisit the new visit information
     * @return true if the visit was updated
     * @throws SQLException if the database cannot be changed
     */
    public boolean updateVisit(int originalVisitId, PatientVisit updatedVisit) throws SQLException {
        if (updatedVisit == null || findVisit(originalVisitId) == null) {
            return false;
        }

        boolean idChanged = originalVisitId != updatedVisit.getVisitId();
        if (idChanged && findVisit(updatedVisit.getVisitId()) != null) {
            return false;
        }

        String sql = "UPDATE patient_visits SET visit_id = ?, patient_name = ?, visit_date = ?, "
                + "reason_for_visit = ?, provider_name = ?, follow_up_needed = ? WHERE visit_id = ?";

        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            fillVisitStatement(statement, updatedVisit);
            statement.setInt(7, originalVisitId);
            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Deletes a patient visit from the database.
     *
     * @param visitId the ID of the visit to delete
     * @return true if the visit was deleted
     * @throws SQLException if the database cannot be changed
     */
    public boolean deleteVisit(int visitId) throws SQLException {
        String sql = "DELETE FROM patient_visits WHERE visit_id = ?";

        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, visitId);
            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Counts visits that need follow-up.
     *
     * @return the number of visits needing follow-up
     * @throws SQLException if the database cannot be read
     */
    public int countFollowUps() throws SQLException {
        String sql = "SELECT COUNT(*) FROM patient_visits WHERE follow_up_needed = 1";

        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet results = statement.executeQuery()) {
            return results.getInt(1);
        }
    }

    /**
     * Counts all visits in the database.
     *
     * @return the total number of visits
     * @throws SQLException if the database cannot be read
     */
    public int countAllVisits() throws SQLException {
        String sql = "SELECT COUNT(*) FROM patient_visits";

        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet results = statement.executeQuery()) {
            return results.getInt(1);
        }
    }

    private void createTableIfNeeded() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS patient_visits ("
                + "visit_id INTEGER PRIMARY KEY, "
                + "patient_name TEXT NOT NULL, "
                + "visit_date TEXT NOT NULL, "
                + "reason_for_visit TEXT NOT NULL, "
                + "provider_name TEXT NOT NULL, "
                + "follow_up_needed INTEGER NOT NULL)";

        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private Connection openConnection() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException exception) {
            throw new SQLException("SQLite driver was not found.");
        }

        return DriverManager.getConnection("jdbc:sqlite:" + databasePath);
    }

    private PatientVisit makeVisit(ResultSet results) throws SQLException {
        return new PatientVisit(
                results.getInt("visit_id"),
                results.getString("patient_name"),
                LocalDate.parse(results.getString("visit_date")),
                results.getString("reason_for_visit"),
                results.getString("provider_name"),
                results.getInt("follow_up_needed") == 1);
    }

    private void fillVisitStatement(PreparedStatement statement, PatientVisit visit)
            throws SQLException {
        statement.setInt(1, visit.getVisitId());
        statement.setString(2, visit.getPatientName());
        statement.setString(3, visit.getVisitDate().toString());
        statement.setString(4, visit.getReasonForVisit());
        statement.setString(5, visit.getProviderName());

        if (visit.isFollowUpNeeded()) {
            statement.setInt(6, 1);
        } else {
            statement.setInt(6, 0);
        }
    }
}
