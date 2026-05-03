package cc103.payrollsystem;

import static cc103.payrollsystem.EmployeeProfile.*;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class EmployeeLeave extends JPanel {

    private final String employeeName;
    private final String employeeEmail;
    private int employeeId = -1;
    private DefaultTableModel model;
    private JTable table;

    // ── Stat card value labels (now saved as fields) ───────────────────────
    private JLabel totalVal, approvedVal, pendingVal;

    private static final String[] COLS =
        {"Leave ID", "Type", "Start Date", "End Date", "Days", "Reason", "Status"};

    public EmployeeLeave(String employeeName, String employeeEmail) {
        this.employeeName  = employeeName;
        this.employeeEmail = employeeEmail;
        setLayout(new BorderLayout());
        setBackground(EmployeeProfile.BG);
        setBorder(BorderFactory.createEmptyBorder(32, 32, 32, 32));
        loadEmployeeId();
        build();
        loadMyLeaveRequests();
    }

    private void loadEmployeeId() {
        try {
            ResultSet rs = DatabaseConnection.executeQuery(
                "SELECT employee_id FROM employees WHERE employee_code = ?", employeeEmail);
            if (rs.next()) employeeId = rs.getInt("employee_id");
            rs.close();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void build() {
        // ── Page header ───────────────────────────────────────────────────
        JPanel topArea = new JPanel(new BorderLayout());
        topArea.setOpaque(false);
        topArea.setBorder(BorderFactory.createEmptyBorder(0, 0, 24, 0));

        JPanel titleBlock = new JPanel();
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        titleBlock.setOpaque(false);

        JLabel pageTitle = new JLabel("Leave Requests");
        pageTitle.setFont(EmployeeProfile.FONT_TITLE);
        pageTitle.setForeground(EmployeeProfile.TEXT_PRI);

        JLabel pageSub = new JLabel("Submit and track your time-off requests");
        pageSub.setFont(EmployeeProfile.FONT_BODY);
        pageSub.setForeground(EmployeeProfile.TEXT_SEC);

        titleBlock.add(pageTitle);
        titleBlock.add(Box.createVerticalStrut(4));
        titleBlock.add(pageSub);
        topArea.add(titleBlock, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        JButton refreshBtn = ghostButton("Refresh");
        refreshBtn.addActionListener(e -> loadMyLeaveRequests());

        JButton newBtn = primaryButton("+ New Request");
        newBtn.addActionListener(e -> openNewLeaveDialog());

        actions.add(refreshBtn);
        actions.add(newBtn);
        topArea.add(actions, BorderLayout.EAST);

        add(topArea, BorderLayout.NORTH);

        // ── Stats strip — labels saved to fields so loadMyLeaveRequests() can update them ──
        JPanel statsStrip = new JPanel(new GridLayout(1, 3, 16, 0));
        statsStrip.setOpaque(false);
        statsStrip.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));

        totalVal    = new JLabel("—");
        approvedVal = new JLabel("—");
        pendingVal  = new JLabel("—");

        statsStrip.add(statCard("Total Requests", totalVal,    EmployeeProfile.ACCENT));
        statsStrip.add(statCard("Approved",        approvedVal, new Color(0x10B981)));
        statsStrip.add(statCard("Pending",         pendingVal,  new Color(0xF59E0B)));

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.add(statsStrip, BorderLayout.NORTH);
        body.add(buildTable(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    // ── statCard now accepts a pre-created JLabel so the field reference is kept ──
    private JPanel statCard(String label, JLabel valLabel, Color accentColor) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(EmployeeProfile.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(EmployeeProfile.BORDER, 1),
            BorderFactory.createEmptyBorder(16, 18, 16, 18)));

        JPanel stripe = new JPanel();
        stripe.setBackground(accentColor);
        stripe.setPreferredSize(new Dimension(4, 0));
        p.add(stripe, BorderLayout.WEST);

        JPanel inner = new JPanel(new BorderLayout());
        inner.setOpaque(false);
        inner.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));

        JLabel lbl = new JLabel(label);
        lbl.setFont(EmployeeProfile.FONT_LABEL);
        lbl.setForeground(EmployeeProfile.TEXT_MUT);

        valLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        valLabel.setForeground(EmployeeProfile.TEXT_PRI);

        inner.add(lbl,      BorderLayout.NORTH);
        inner.add(valLabel, BorderLayout.CENTER);
        p.add(inner, BorderLayout.CENTER);
        return p;
    }

    private JScrollPane buildTable() {
        model = new DefaultTableModel(COLS, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        table = new JTable(model);
        table.setFont(EmployeeProfile.FONT_BODY);
        table.setForeground(EmployeeProfile.TEXT_PRI);
        table.setBackground(EmployeeProfile.WHITE);
        table.setRowHeight(44);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(EmployeeProfile.BORDER);
        table.setSelectionBackground(EmployeeProfile.ACCENT_SOFT);
        table.setSelectionForeground(EmployeeProfile.TEXT_PRI);
        table.setIntercellSpacing(new Dimension(0, 0));

        JTableHeader header = table.getTableHeader();
        header.setFont(EmployeeProfile.FONT_LABEL);
        header.setForeground(EmployeeProfile.TEXT_MUT);
        header.setBackground(new Color(0xF9FAFB));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, EmployeeProfile.BORDER));
        header.setReorderingAllowed(false);

        table.getColumn("Status").setCellRenderer((t, value, sel, foc, row, col) -> {
            String s = value == null ? "" : value.toString();
            JLabel lbl = new JLabel(s);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lbl.setOpaque(true);
            lbl.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            if (s.equalsIgnoreCase("approved")) {
                lbl.setBackground(new Color(0xD1FAE5));
                lbl.setForeground(new Color(0x065F46));
            } else if (s.equalsIgnoreCase("pending")) {
                lbl.setBackground(new Color(0xFEF3C7));
                lbl.setForeground(new Color(0x92400E));
            } else {
                lbl.setBackground(new Color(0xFEE2E2));
                lbl.setForeground(new Color(0x991B1B));
            }
            return lbl;
        });

        table.getColumn("Type").setCellRenderer((t, value, sel, foc, row, col) -> {
            String s = value == null ? "" : value.toString();
            JLabel lbl = new JLabel(s);
            lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            lbl.setOpaque(true);
            lbl.setBackground(EmployeeProfile.ACCENT_SOFT);
            lbl.setForeground(EmployeeProfile.ACCENT);
            lbl.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            return lbl;
        });

        DefaultTableCellRenderer paddedLeft = new DefaultTableCellRenderer();
        paddedLeft.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        for (String col : COLS) {
            if (!col.equals("Status") && !col.equals("Type"))
                table.getColumn(col).setCellRenderer(paddedLeft);
        }

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(EmployeeProfile.BORDER, 1));
        scroll.getViewport().setBackground(EmployeeProfile.WHITE);
        return scroll;
    }

    // ── Now counts rows and updates the three stat labels ─────────────────
    private void loadMyLeaveRequests() {
        if (employeeId == -1) return;
        model.setRowCount(0);
        int total = 0, approved = 0, pending = 0;
        try {
            ResultSet rs = DatabaseConnection.executeQuery(
                "SELECT leave_id, leave_type, start_date, end_date, days, reason, status " +
                "FROM leave_requests WHERE employee_id = ? ORDER BY created_at DESC", employeeId);
            while (rs.next()) {
                String status = rs.getString("status");
                model.addRow(new Object[]{
                    rs.getInt("leave_id"),     rs.getString("leave_type"),
                    rs.getDate("start_date"),  rs.getDate("end_date"),
                    rs.getInt("days"),         rs.getString("reason"),
                    status
                });
                total++;
                if ("approved".equalsIgnoreCase(status)) approved++;
                else if ("pending".equalsIgnoreCase(status)) pending++;
            }
            rs.close();
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading leave requests: " + e.getMessage());
        }

        // Update stat cards
        totalVal.setText(String.valueOf(total));
        approvedVal.setText(String.valueOf(approved));
        pendingVal.setText(String.valueOf(pending));
    }

    private void openNewLeaveDialog() {
        JPanel panel = new JPanel(new GridLayout(4, 2, 10, 14));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JComboBox<String> typeCombo = new JComboBox<>(
            new String[]{"annual", "sick", "emergency", "unpaid"});

        java.time.LocalDate today      = java.time.LocalDate.now();
        java.time.LocalDate defaultEnd = today.plusDays(3);

        JTextField startDate = new JTextField(today.toString());
        JTextField endDate   = new JTextField(defaultEnd.toString());
        JTextArea  reason    = new JTextArea(3, 20);
        reason.setLineWrap(true);
        reason.setWrapStyleWord(true);

        panel.add(styledDialogLabel("Leave Type")); panel.add(typeCombo);
        panel.add(styledDialogLabel("Start Date")); panel.add(startDate);
        panel.add(styledDialogLabel("End Date"));   panel.add(endDate);
        panel.add(styledDialogLabel("Reason"));     panel.add(new JScrollPane(reason));

        int result = JOptionPane.showConfirmDialog(
            this, panel, "New Leave Request",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                java.time.LocalDate start = java.time.LocalDate.parse(startDate.getText().trim());
                java.time.LocalDate end   = java.time.LocalDate.parse(endDate.getText().trim());
                int days = (int) java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;

                if (days <= 0) {
                    JOptionPane.showMessageDialog(this, "End date must be after start date!");
                    return;
                }

                DatabaseConnection.executeUpdate(
                    "INSERT INTO leave_requests (employee_id, leave_type, start_date, end_date, days, reason, status) " +
                    "VALUES (?, ?, ?, ?, ?, ?, 'pending')",
                    employeeId, typeCombo.getSelectedItem(),
                    startDate.getText(), endDate.getText(), days, reason.getText());

                JOptionPane.showMessageDialog(this,
                    "Leave request submitted!\nStatus: Pending approval",
                    "Submitted", JOptionPane.INFORMATION_MESSAGE);
                loadMyLeaveRequests(); // refreshes table AND stat cards

            } catch (java.time.format.DateTimeParseException ex) {
                JOptionPane.showMessageDialog(this, "Invalid date format! Use YYYY-MM-DD");
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
            }
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────
    private JLabel styledDialogLabel(String text) {
        JLabel l = new JLabel(text + ":");
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(EmployeeProfile.TEXT_SEC);
        return l;
    }

    private JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(Color.WHITE);
        b.setBackground(EmployeeProfile.ACCENT);
        b.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(new Color(0x4338CA)); }
            public void mouseExited(MouseEvent e)  { b.setBackground(EmployeeProfile.ACCENT); }
        });
        return b;
    }

    private JButton ghostButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        b.setForeground(EmployeeProfile.TEXT_SEC);
        b.setBackground(EmployeeProfile.WHITE);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(EmployeeProfile.BORDER, 1),
            BorderFactory.createEmptyBorder(8, 16, 8, 16)));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
}