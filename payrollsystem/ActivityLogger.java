package cc103.payrollsystem;

import java.sql.*;

public class ActivityLogger {
    
    // Log an action with employee ID
    public static void log(int employeeId, String actionType, String description) {
        try {
            String query = "INSERT INTO activity_log (employee_id, action_type, action_description) VALUES (?, ?, ?)";
            DatabaseConnection.executeUpdate(query, employeeId, actionType, description);
        } catch (SQLException e) {
            System.err.println("Failed to log activity: " + e.getMessage());
        }
    }
    
    // Log an action without employee ID (system actions)
    public static void log(String actionType, String description) {
        try {
            String query = "INSERT INTO activity_log (employee_id, action_type, action_description) VALUES (NULL, ?, ?)";
            DatabaseConnection.executeUpdate(query, actionType, description);
        } catch (SQLException e) {
            System.err.println("Failed to log activity: " + e.getMessage());
        }
    }
    
    // Get recent activities
    public static ResultSet getRecentActivities(int limit) throws SQLException {
        String query = "SELECT al.*, CONCAT(e.first_name, ' ', e.last_name) as employee_name " +
                       "FROM activity_log al " +
                       "LEFT JOIN employees e ON al.employee_id = e.employee_id " +
                       "ORDER BY al.created_at DESC LIMIT ?";
        PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(query);
        ps.setInt(1, limit);
        return ps.executeQuery();
    }
}