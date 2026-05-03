package cc103.payrollsystem;

import static cc103.payrollsystem.EmployeeProfile.*;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class AdminLeave extends JPanel {

    private DefaultTableModel model;
    private JTable table;

    private static final String[] COLS = {
        "Leave ID", "Employee", "Leave Type", "Start Date",
        "End Date", "Days", "Reason", "Status", "Action"
    };

    public AdminLeave() {
        setLayout(new BorderLayout());
        setBackground(AdminDashboard.C_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        build();
        restoreActiveStatus();
        loadLeaveRequests();
    }

    private void build() {
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));

        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);
        titles.add(AdminDashboard.pageTitle("Leave Management"));
        titles.add(AdminDashboard.muted("Review and manage employee leave requests."));
        top.add(titles, BorderLayout.NORTH);

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterPanel.setOpaque(false);
        filterPanel.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        JButton allBtn     = filterBtn("All",     new Color(0x607D8B));
        JButton pendingBtn = filterBtn("Pending", new Color(0xF57C00));
        JButton approvedBtn= filterBtn("Approved",new Color(0x388E3C));

        allBtn.addActionListener(e -> filterLeaves(null));
        pendingBtn.addActionListener(e -> filterLeaves("pending"));
        approvedBtn.addActionListener(e -> filterLeaves("approved"));

        JButton newRequestBtn = styledBtn("+ New Leave Request", new Color(0x4CAF50));
        newRequestBtn.addActionListener(e -> openNewLeaveDialog());

        filterPanel.add(allBtn);
        filterPanel.add(pendingBtn);
        filterPanel.add(approvedBtn);
        filterPanel.add(Box.createHorizontalStrut(16));
        filterPanel.add(newRequestBtn);

        top.add(filterPanel, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        model = new DefaultTableModel(COLS, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c == 8; }
        };

        table = new JTable(model) {
            @Override public boolean isCellEditable(int r, int c) { return c == 8; }
        };
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(46);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(AdminDashboard.C_BORDER);
        table.setBackground(Color.WHITE);
        table.setForeground(AdminDashboard.C_TEXT);
        table.setSelectionBackground(new Color(0xE3F2FD));
        table.setSelectionForeground(AdminDashboard.C_TEXT);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(0xF0F4F8));
        table.getTableHeader().setForeground(AdminDashboard.C_MUTED);
        table.getTableHeader().setBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, AdminDashboard.C_BORDER));

        int[] widths = {70, 130, 100, 100, 100, 55, 130, 90, 200};
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        table.getColumn("Status").setCellRenderer((t, value, sel, foc, row, col) -> {
            JLabel lbl = new JLabel(value == null ? "" : value.toString(), SwingConstants.CENTER);
            lbl.setOpaque(true);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lbl.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            String s = value == null ? "" : value.toString();
            switch (s) {
                case "approved" -> { lbl.setBackground(new Color(0xC8E6C9)); lbl.setForeground(new Color(0x2E7D32)); }
                case "pending"  -> { lbl.setBackground(new Color(0xFFECB3)); lbl.setForeground(new Color(0xF57C00)); }
                default         -> { lbl.setBackground(new Color(0xFFCDD2)); lbl.setForeground(new Color(0xC62828)); }
            }
            return lbl;
        });

        table.getColumn("Action").setCellRenderer(new ButtonRenderer());
        table.getColumn("Action").setCellEditor(new ButtonEditor());

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(AdminDashboard.C_BORDER, 1));
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        add(scroll, BorderLayout.CENTER);
    }

    private JButton filterBtn(String text, Color accent) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        b.setBackground(Color.WHITE);
        b.setForeground(accent);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(accent, 1),
            BorderFactory.createEmptyBorder(5, 14, 5, 14)));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JButton styledBtn(String text, Color bg) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private void loadLeaveRequests() {
        model.setRowCount(0);
        try {
            String q = "SELECT l.*, CONCAT(e.first_name,' ',e.last_name) as employee_name " +
                       "FROM leave_requests l JOIN employees e ON l.employee_id = e.employee_id " +
                       "ORDER BY l.created_at DESC";
            ResultSet rs = DatabaseConnection.executeQuery(q);
            while (rs.next()) addRow(rs);
            rs.close();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void filterLeaves(String status) {
        model.setRowCount(0);
        try {
            String q = "SELECT l.*, CONCAT(e.first_name,' ',e.last_name) as employee_name " +
                       "FROM leave_requests l JOIN employees e ON l.employee_id = e.employee_id " +
                       (status != null ? "WHERE l.status = ? " : "") +
                       "ORDER BY l.created_at DESC";
            PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(q);
            if (status != null) ps.setString(1, status);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) addRow(rs);
            rs.close();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void addRow(ResultSet rs) throws SQLException {
        model.addRow(new Object[]{
            rs.getInt("leave_id"),
            rs.getString("employee_name"),
            rs.getString("leave_type"),
            rs.getDate("start_date"),
            rs.getDate("end_date"),
            rs.getInt("days"),
            rs.getString("reason"),
            rs.getString("status"),
            "Actions"
        });
    }

    private void openNewLeaveDialog() {
        try {
            ResultSet rs = DatabaseConnection.executeQuery(
                "SELECT employee_id, CONCAT(first_name,' ',last_name) as name FROM employees WHERE status='active'");
            DefaultComboBoxModel<String> empModel = new DefaultComboBoxModel<>();
            java.util.ArrayList<Integer> empIds = new java.util.ArrayList<>();
            while (rs.next()) { empModel.addElement(rs.getString("name")); empIds.add(rs.getInt("employee_id")); }
            rs.close();

            if (empIds.isEmpty()) { JOptionPane.showMessageDialog(this, "No active employees found!"); return; }

            JComboBox<String> employeeCombo = new JComboBox<>(empModel);
            JComboBox<String> typeCombo = new JComboBox<>(new String[]{"annual","sick","emergency","unpaid"});
            JTextField startDate = new JTextField(java.time.LocalDate.now().toString());
            JTextField endDate   = new JTextField(java.time.LocalDate.now().plusDays(3).toString());
            JTextArea  reason    = new JTextArea(3, 20);

            Object[] fields = {
                "Employee:", employeeCombo,
                "Leave Type:", typeCombo,
                "Start Date (YYYY-MM-DD):", startDate,
                "End Date (YYYY-MM-DD):", endDate,
                "Reason:", new JScrollPane(reason)
            };

            if (JOptionPane.showConfirmDialog(this, fields, "New Leave Request",
                    JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                int empId = empIds.get(employeeCombo.getSelectedIndex());
                java.time.LocalDate s = java.time.LocalDate.parse(startDate.getText());
                java.time.LocalDate e2= java.time.LocalDate.parse(endDate.getText());
                int days = (int) java.time.temporal.ChronoUnit.DAYS.between(s, e2) + 1;
                DatabaseConnection.executeUpdate(
                    "INSERT INTO leave_requests (employee_id,leave_type,start_date,end_date,days,reason,status) VALUES(?,?,?,?,?,?,'pending')",
                    empId, typeCombo.getSelectedItem(), startDate.getText(), endDate.getText(), days, reason.getText());
                JOptionPane.showMessageDialog(this, "Leave request submitted!");
                loadLeaveRequests();
            }
        } catch (SQLException | java.time.format.DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private void approveLeave(int leaveId, int employeeId) {
        try {
            ResultSet leaveRs = DatabaseConnection.executeQuery(
                "SELECT end_date FROM leave_requests WHERE leave_id=?", leaveId);
            java.sql.Date endDate = null;
            if (leaveRs.next()) endDate = leaveRs.getDate("end_date");
            leaveRs.close();

            DatabaseConnection.executeUpdate(
                "UPDATE leave_requests SET status='approved', approved_date=CURDATE() WHERE leave_id=?", leaveId);
            DatabaseConnection.executeUpdate(
                "UPDATE employees SET status='on_leave', return_date=? WHERE employee_id=?", endDate, employeeId);
            
            // ✅ LOG ACTIVITY
            String leaveType = getLeaveType(leaveId);
            ActivityLogger.log(employeeId, "LEAVE_APPROVED", "Leave request approved (" + leaveType + ")");
            
            JOptionPane.showMessageDialog(this, "Leave approved!");
            loadLeaveRequests();
        } catch (SQLException ex) { JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage()); }
    }
    
    private String getLeaveType(int leaveId) {
        try {
            ResultSet rs = DatabaseConnection.executeQuery("SELECT leave_type FROM leave_requests WHERE leave_id=?", leaveId);
            if (rs.next()) return rs.getString("leave_type");
        } catch (SQLException e) {}
        return "leave";
    }

    private void rejectLeave(int leaveId) {
        try {
            DatabaseConnection.executeUpdate(
                "UPDATE leave_requests SET status='rejected' WHERE leave_id=?", leaveId);
            JOptionPane.showMessageDialog(this, "Leave request rejected.");
            loadLeaveRequests();
        } catch (SQLException ex) { JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage()); }
    }
    
    private void restoreActiveStatus() {
        try {
            DatabaseConnection.executeUpdate(
                "UPDATE employees SET status='active', return_date=NULL "
                + "WHERE status='on_leave' AND return_date IS NOT NULL AND return_date < CURDATE()");
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private int getEmployeeIdByLeaveId(int leaveId) {
        try {
            ResultSet rs = DatabaseConnection.executeQuery(
                "SELECT employee_id FROM leave_requests WHERE leave_id=?", leaveId);
            if (rs.next()) return rs.getInt("employee_id");
        } catch (SQLException ignored) {}
        return -1;
    }

    class ButtonRenderer extends JPanel implements TableCellRenderer {
        private final JButton approveBtn = smallBtn("Approve", new Color(0x4CAF50));
        private final JButton rejectBtn  = smallBtn("Reject",  new Color(0xF44336));

        ButtonRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 6, 8));
            setOpaque(true);
            add(approveBtn);
            add(rejectBtn);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v,
                boolean sel, boolean foc, int row, int col) {
            setBackground(sel ? new Color(0xE3F2FD) : Color.WHITE);
            String status = (String) t.getValueAt(row, 7);
            boolean pending = "pending".equals(status);
            approveBtn.setEnabled(pending);
            rejectBtn.setEnabled(pending);
            approveBtn.setBackground(pending ? new Color(0x4CAF50) : new Color(0xBDBDBD));
            rejectBtn.setBackground(pending  ? new Color(0xF44336) : new Color(0xBDBDBD));
            return this;
        }
    }

    class ButtonEditor extends AbstractCellEditor implements TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 8));
        private final JButton approveBtn = smallBtn("Approve", new Color(0x4CAF50));
        private final JButton rejectBtn  = smallBtn("Reject",  new Color(0xF44336));

        ButtonEditor() {
            panel.setBackground(Color.WHITE);
            panel.add(approveBtn);
            panel.add(rejectBtn);

            approveBtn.addActionListener(e -> {
                int row = table.getSelectedRow();
                if (row < 0) return;
                int leaveId = (int) table.getValueAt(row, 0);
                fireEditingStopped();
                approveLeave(leaveId, getEmployeeIdByLeaveId(leaveId));
            });

            rejectBtn.addActionListener(e -> {
                int row = table.getSelectedRow();
                if (row < 0) return;
                int leaveId = (int) table.getValueAt(row, 0);
                fireEditingStopped();
                rejectLeave(leaveId);
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable t, Object v,
                boolean sel, int row, int col) {
            String status = (String) t.getValueAt(row, 7);
            boolean pending = "pending".equals(status);
            approveBtn.setEnabled(pending);
            rejectBtn.setEnabled(pending);
            approveBtn.setBackground(pending ? new Color(0x4CAF50) : new Color(0xBDBDBD));
            rejectBtn.setBackground(pending  ? new Color(0xF44336) : new Color(0xBDBDBD));
            return panel;
        }

        @Override public Object getCellEditorValue() { return null; }
    }

    private JButton smallBtn(String text, Color bg) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 11));
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setPreferredSize(new Dimension(78, 28));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
}