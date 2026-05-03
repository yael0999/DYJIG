package cc103.payrollsystem;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;

public class EmployeeAttendance extends JPanel {

    private static final double STANDARD_HOURS = 8.0;

    // ── Shift definitions ─────────────────────────────────────────────────────
    private enum Shift {
        MORNING   ("morning",    8,  0, 16,  0),
        AFTERNOON ("afternoon", 12,  0, 20,  0),
        MID_SHIFT ("mid_shift", 17,  0,  1,  0),
        EVENING   ("evening",   21,  0,  5,  0);

        final String key;
        final int startHour, startMinute, endHour, endMinute;

        Shift(String key, int sh, int sm, int eh, int em) {
            this.key = key;
            this.startHour = sh; this.startMinute = sm;
            this.endHour   = eh; this.endMinute   = em;
        }

        static Shift fromKey(String key) {
            if (key == null) return MORNING;
            for (Shift s : values())
                if (s.key.equalsIgnoreCase(key)) return s;
            return MORNING;
        }

        String displayString() {
            return formatH(startHour, startMinute) + " – " + formatH(endHour, endMinute);
        }

        private String formatH(int h, int m) {
            String ap = h < 12 || h == 24 ? "AM" : "PM";
            int hh = h % 12; if (hh == 0) hh = 12;
            return m == 0 ? hh + ap : String.format("%d:%02d%s", hh, m, ap);
        }

        boolean crossesMidnight() {
            return (endHour * 60 + endMinute) < (startHour * 60 + startMinute);
        }
    }

    private final String employeeName;
    private final String employeeCode;

    private Shift  employeeShift = Shift.MORNING;

    // KPI labels
    private JLabel totalHoursLabel;
    private JLabel totalOTLabel;
    private JLabel presentDaysLabel;
    private JLabel shiftLabel;
    private JLabel totalBreakLabel;

    // Live-status widgets
    private JLabel liveStatusDot;
    private JLabel liveStatusLabel;
    private JLabel breakTimerLabel;

    // Table
    private JTable            table;
    private DefaultTableModel model;

    // Break-timer thread
    private volatile boolean breakTimerRunning = false;
    private          Thread  breakTimerThread;
    
    // Buttons
    private JButton breakBtn;
    private JButton refreshBtn;

    // =========================================================================
    public EmployeeAttendance(String employeeName, String employeeCode) {
        this.employeeName = employeeName;
        this.employeeCode = employeeCode;
        setLayout(new BorderLayout());
        setBackground(EmployeeDashboard.C_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        loadEmployeeShift();
        build();
        loadAttendanceData();
        startPeriodicStatusRefresh();
    }

    public void refresh() {
        loadEmployeeShift();
        loadAttendanceData();
    }

    // =========================================================================
    //  PERIODIC STATUS REFRESH
    // =========================================================================
    private void startPeriodicStatusRefresh() {
        Timer timer = new Timer(5000, e -> {
            try {
                int empId = getEmployeeId();
                if (empId != -1) {
                    updateButtonAndStatusState(empId);
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        });
        timer.start();
    }

    // =========================================================================
    //  SHIFT LOOKUP
    // =========================================================================
    private void loadEmployeeShift() {
        try {
            ResultSet rs = DatabaseConnection.executeQuery(
                "SELECT time_shift FROM employees WHERE employee_code = ?", employeeCode);
            if (!rs.next()) {
                rs.close();
                try {
                    int id = Integer.parseInt(employeeCode);
                    rs = DatabaseConnection.executeQuery(
                        "SELECT time_shift FROM employees WHERE employee_id = ?", id);
                    if (rs.next()) employeeShift = Shift.fromKey(rs.getString("time_shift"));
                } catch (NumberFormatException ignored) {}
            } else {
                employeeShift = Shift.fromKey(rs.getString("time_shift"));
            }
            rs.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // =========================================================================
    //  BUILD UI
    // =========================================================================
    private void build() {

        // ── Title + live status ───────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 24, 0));

        JPanel titleGroup = new JPanel();
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));
        titleGroup.setOpaque(false);

        JLabel title = new JLabel("Attendance");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(EmployeeDashboard.C_TEXT);

        JLabel sub = new JLabel("Your attendance logs for this month");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(EmployeeDashboard.C_MUTED);

        titleGroup.add(title);
        titleGroup.add(Box.createVerticalStrut(4));
        titleGroup.add(sub);
        header.add(titleGroup, BorderLayout.WEST);

        // ── Top-right: live dot + break timer + buttons + refresh ─────────────
        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topRight.setOpaque(false);

        liveStatusDot = new JLabel("●");
        liveStatusDot.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        liveStatusDot.setForeground(new Color(0xBDBDBD));

        liveStatusLabel = new JLabel("—");
        liveStatusLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        liveStatusLabel.setForeground(EmployeeDashboard.C_MUTED);

        breakTimerLabel = new JLabel("");
        breakTimerLabel.setFont(new Font("Segoe UI Mono", Font.BOLD, 12));
        breakTimerLabel.setForeground(new Color(0xF39C12));
        breakTimerLabel.setVisible(false);

        refreshBtn = makeIconBtn("🔄 Refresh");
        refreshBtn.addActionListener(e -> loadAttendanceData());
        
        breakBtn = makeIconBtn("☕ Break");
        breakBtn.addActionListener(e -> handleBreakAction());

        topRight.add(liveStatusDot);
        topRight.add(liveStatusLabel);
        topRight.add(breakTimerLabel);
        topRight.add(Box.createHorizontalStrut(4));
        topRight.add(breakBtn);
        topRight.add(refreshBtn);
        header.add(topRight, BorderLayout.EAST);

        // ── KPI cards ─────────────────────────────────────────────────────────
        JPanel kpiRow = new JPanel(new GridLayout(1, 5, 14, 0));
        kpiRow.setOpaque(false);

        totalHoursLabel  = new JLabel("0h");
        totalOTLabel     = new JLabel("0h");
        presentDaysLabel = new JLabel("0");
        shiftLabel       = new JLabel(employeeShift.displayString());
        totalBreakLabel  = new JLabel("0m");

        kpiRow.add(kpiCard("Total Hours",    totalHoursLabel,  new Color(0x2196F3), "⏱"));
        kpiRow.add(kpiCard("Total Overtime", totalOTLabel,     new Color(0xF39C12), "⚡"));
        kpiRow.add(kpiCard("Days Present",   presentDaysLabel, new Color(0x2ECC71), "📅"));
        kpiRow.add(kpiCard("Break Time",     totalBreakLabel,  new Color(0xE67E22), "☕"));
        kpiRow.add(kpiCard("Time Shift",     shiftLabel,       new Color(0x9B59B6), "🕐"));

        // ── North wrapper ─────────────────────────────────────────────────────
        JPanel northWrapper = new JPanel();
        northWrapper.setLayout(new BoxLayout(northWrapper, BoxLayout.Y_AXIS));
        northWrapper.setOpaque(false);
        northWrapper.add(header);
        northWrapper.add(Box.createVerticalStrut(16));
        northWrapper.add(kpiRow);
        northWrapper.add(Box.createVerticalStrut(20));
        add(northWrapper, BorderLayout.NORTH);

        // ── Table card ────────────────────────────────────────────────────────
        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(Color.WHITE);
        tableCard.setBorder(BorderFactory.createLineBorder(EmployeeDashboard.C_BORDER, 1));

        JPanel tableHeader = new JPanel(new BorderLayout());
        tableHeader.setBackground(Color.WHITE);
        tableHeader.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, EmployeeDashboard.C_BORDER),
                BorderFactory.createEmptyBorder(14, 20, 14, 20)));

        JLabel tableTitle = new JLabel("Monthly Log");
        tableTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tableTitle.setForeground(EmployeeDashboard.C_TEXT);
        tableHeader.add(tableTitle, BorderLayout.WEST);

        JLabel monthBadge = new JLabel(
                new java.text.SimpleDateFormat("MMMM yyyy").format(new java.util.Date()));
        monthBadge.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        monthBadge.setForeground(Color.WHITE);
        monthBadge.setBackground(new Color(0x2196F3));
        monthBadge.setOpaque(true);
        monthBadge.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        tableHeader.add(monthBadge, BorderLayout.EAST);
        tableCard.add(tableHeader, BorderLayout.NORTH);

        String[] cols = {"Date", "Day", "Time In", "Time Out", "Break", "Hours", "Overtime", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        table = new JTable(model) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int col) {
                Component c = super.prepareRenderer(renderer, row, col);
                if (!isRowSelected(row))
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xF8FAFC));
                return c;
            }
        };

        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(44);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(0xF0F0F0));
        table.setSelectionBackground(new Color(0xE3F2FD));
        table.setSelectionForeground(EmployeeDashboard.C_TEXT);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFocusable(false);

        JTableHeader th = table.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 12));
        th.setBackground(new Color(0xF8FAFC));
        th.setForeground(EmployeeDashboard.C_MUTED);
        th.setPreferredSize(new Dimension(0, 42));
        th.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, EmployeeDashboard.C_BORDER));
        th.setReorderingAllowed(false);

        int[] widths = {115, 60, 95, 95, 80, 75, 90, 110};
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        applyRenderers();

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(Color.WHITE);
        tableCard.add(scrollPane, BorderLayout.CENTER);

        add(tableCard, BorderLayout.CENTER);
    }

    // =========================================================================
    //  BREAK ACTION HANDLER
    // =========================================================================
    private void handleBreakAction() {
        try {
            int empId = getEmployeeId();
            if (empId == -1) {
                JOptionPane.showMessageDialog(this, "Employee not found!", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            // Check if employee has time in today
            ResultSet checkInRs = DatabaseConnection.executeQuery(
                "SELECT attendance_id FROM attendance WHERE employee_id = ? AND date = CURDATE() AND time_in IS NOT NULL",
                empId);
            
            boolean hasTimeIn = checkInRs.next();
            checkInRs.close();
            
            if (!hasTimeIn) {
                JOptionPane.showMessageDialog(this, 
                    "You must clock in before taking a break!", 
                    "Cannot Start Break", 
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            // Check if already clocked out
            ResultSet checkOutRs = DatabaseConnection.executeQuery(
                "SELECT time_out FROM attendance WHERE employee_id = ? AND date = CURDATE() AND time_out IS NOT NULL",
                empId);
            
            boolean hasTimeOut = checkOutRs.next();
            checkOutRs.close();
            
            if (hasTimeOut) {
                JOptionPane.showMessageDialog(this, 
                    "You have already completed your shift!", 
                    "Cannot Take Break", 
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            // Check current break status from time_logs table
            ResultSet checkRs = DatabaseConnection.executeQuery(
                "SELECT log_type FROM time_logs " +
                "WHERE employee_id = ? AND log_type IN ('break_out','break_in') " +
                "AND DATE(log_time) = CURDATE() ORDER BY log_time DESC LIMIT 1", empId);
            
            boolean onBreak = false;
            if (checkRs.next()) {
                onBreak = "break_out".equals(checkRs.getString("log_type"));
            }
            checkRs.close();
            
            String newLogType = onBreak ? "break_in" : "break_out";
            String message = onBreak ? "✅ Break ended. Welcome back!" : "☕ Break started. Take your time!";
            String title = onBreak ? "Break Ended" : "Break Started";
            
            // Insert break log into time_logs table
            DatabaseConnection.executeUpdate(
                "INSERT INTO time_logs (employee_id, log_type, log_time) VALUES (?, ?, NOW())",
                empId, newLogType);
            
            JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
            
            // Update the break button text
            updateBreakButtonText(!onBreak);
            
            // Refresh the data
            loadAttendanceData();
            
            // Force immediate status update
            updateButtonAndStatusState(empId);
            
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, 
                "Error processing break: " + ex.getMessage(), 
                "Database Error", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void updateBreakButtonText(boolean isOnBreak) {
        SwingUtilities.invokeLater(() -> {
            if (isOnBreak) {
                breakBtn.setText("⏹️ End Break");
                breakBtn.setBackground(new Color(0xFF5722));
                breakBtn.setForeground(Color.WHITE);
            } else {
                breakBtn.setText("☕ Break");
                breakBtn.setBackground(Color.WHITE);
                breakBtn.setForeground(EmployeeDashboard.C_TEXT);
            }
            breakBtn.repaint();
        });
    }

    // =========================================================================
    //  LIVE STATUS STATE
    // =========================================================================
    private void updateButtonAndStatusState(int empId) {
        try {
            // ── Read attendance row ───────────────────────────────────────────
            boolean hasTI = false, hasTO = false;
            String  dbStatus = null;
            Time    timeInVal = null;

            ResultSet attRs = DatabaseConnection.executeQuery(
                "SELECT time_in, time_out, status FROM attendance " +
                "WHERE employee_id = ? AND date = CURDATE()", empId);
            if (attRs.next()) {
                timeInVal = attRs.getTime("time_in");
                hasTI     = timeInVal != null;
                hasTO     = attRs.getTime("time_out") != null;
                dbStatus  = attRs.getString("status");
            }
            attRs.close();

            // ── Check latest break log from time_logs table ───────────────────
            boolean onBreak = false;
            if (hasTI && !hasTO) {
                ResultSet brRs = DatabaseConnection.executeQuery(
                    "SELECT log_type FROM time_logs " +
                    "WHERE employee_id = ? " +
                    "  AND log_type IN ('break_out','break_in') " +
                    "  AND DATE(log_time) = CURDATE() " +
                    "ORDER BY log_time DESC LIMIT 1", empId);
                if (brRs.next()) {
                    onBreak = "break_out".equals(brRs.getString("log_type"));
                }
                brRs.close();
            }

            // Update break button text based on break status
            updateBreakButtonText(onBreak);

            // Pre-fetch break start time for timer
            final long breakStartMs;
            if (onBreak) {
                long ms = System.currentTimeMillis();
                try {
                    ResultSet bsRs = DatabaseConnection.executeQuery(
                        "SELECT log_time FROM time_logs " +
                        "WHERE employee_id = ? AND log_type = 'break_out' " +
                        "  AND DATE(log_time) = CURDATE() " +
                        "ORDER BY log_time DESC LIMIT 1", empId);
                    if (bsRs.next()) {
                        Timestamp ts = bsRs.getTimestamp("log_time");
                        if (ts != null) ms = ts.getTime();
                    }
                    bsRs.close();
                } catch (SQLException ignored) {}
                breakStartMs = ms;
            } else {
                breakStartMs = 0;
            }

            // ── Live-status indicator ─────────────────────────────────────────
            final boolean fHasTI = hasTI, fHasTO = hasTO, fOnBreak = onBreak;
            final String  fDbStatus = dbStatus;
            final Time    fTimeIn   = timeInVal;

            SwingUtilities.invokeLater(() -> {
                if (!fHasTI) {
                    liveStatusDot.setForeground(new Color(0xBDBDBD));
                    liveStatusLabel.setText("No Record Today");
                    liveStatusLabel.setForeground(EmployeeDashboard.C_MUTED);
                    stopBreakTimer();

                } else if (fHasTO) {
                    liveStatusDot.setForeground(new Color(0x2ECC71));
                    liveStatusLabel.setText("Shift Complete");
                    liveStatusLabel.setForeground(new Color(0x2ECC71));
                    stopBreakTimer();

                } else if (fOnBreak) {
                    liveStatusDot.setForeground(new Color(0xF39C12));
                    liveStatusLabel.setText("On Break");
                    liveStatusLabel.setForeground(new Color(0xF39C12));
                    if (!breakTimerRunning) {
                        breakTimerLabel.setVisible(true);
                        breakTimerRunning = true;
                        breakTimerThread = new Thread(() -> {
                            while (breakTimerRunning) {
                                long elapsed = (System.currentTimeMillis() - breakStartMs) / 1000;
                                long mm = elapsed / 60, ss = elapsed % 60;
                                String text = String.format("☕ %02d:%02d", mm, ss);
                                SwingUtilities.invokeLater(() -> breakTimerLabel.setText(text));
                                try { Thread.sleep(1000); } catch (InterruptedException ie) { break; }
                            }
                        });
                        breakTimerThread.setDaemon(true);
                        breakTimerThread.start();
                    }

                } else {
                    // On duty — check if late
                    boolean isLate = "late".equalsIgnoreCase(fDbStatus);
                    if (!isLate && fTimeIn != null) {
                        java.util.Calendar inCal = java.util.Calendar.getInstance();
                        inCal.setTime(fTimeIn);
                        int inMin    = inCal.get(java.util.Calendar.HOUR_OF_DAY) * 60
                                     + inCal.get(java.util.Calendar.MINUTE);
                        int shiftMin = employeeShift.startHour * 60 + employeeShift.startMinute;
                        isLate = inMin > shiftMin;
                    }
                    if (isLate) {
                        liveStatusDot.setForeground(new Color(0xE65100));
                        liveStatusLabel.setText("Late");
                        liveStatusLabel.setForeground(new Color(0xE65100));
                    } else {
                        liveStatusDot.setForeground(new Color(0x2196F3));
                        liveStatusLabel.setText("On Duty");
                        liveStatusLabel.setForeground(new Color(0x2196F3));
                    }
                    stopBreakTimer();
                }
            });

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void stopBreakTimer() {
        breakTimerRunning = false;
        if (breakTimerThread != null) {
            breakTimerThread.interrupt();
            breakTimerThread = null;
        }
        SwingUtilities.invokeLater(() -> {
            breakTimerLabel.setText("");
            breakTimerLabel.setVisible(false);
        });
    }

    // =========================================================================
    //  RENDERERS
    // =========================================================================
    private void applyRenderers() {
        // Status badge — column 7
        table.getColumnModel().getColumn(7).setCellRenderer(
                (t, value, isSel, hasFocus, row, col) -> {
            String status = value == null ? "" : value.toString();
            JLabel badge = new JLabel(status, SwingConstants.CENTER);
            badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
            badge.setOpaque(true);
            badge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            switch (status.toLowerCase()) {
                case "present"  -> { badge.setBackground(new Color(0xE8F5E9)); badge.setForeground(new Color(0x2E7D32)); }
                case "on duty"  -> { badge.setBackground(new Color(0xE3F2FD)); badge.setForeground(new Color(0x1565C0)); }
                case "late"     -> { badge.setBackground(new Color(0xFFF3E0)); badge.setForeground(new Color(0xE65100)); }
                case "absent"   -> { badge.setBackground(new Color(0xFFEBEE)); badge.setForeground(new Color(0xC62828)); }
                case "on leave" -> { badge.setBackground(new Color(0xF3E5F5)); badge.setForeground(new Color(0x6A1B9A)); }
                default         -> { badge.setBackground(new Color(0xF5F5F5)); badge.setForeground(EmployeeDashboard.C_MUTED); }
            }
            JPanel wrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 7));
            wrap.setBackground(isSel ? new Color(0xE3F2FD)
                    : (row % 2 == 0 ? Color.WHITE : new Color(0xF8FAFC)));
            wrap.add(badge);
            return wrap;
        });

        // Overtime — column 6
        table.getColumnModel().getColumn(6).setCellRenderer(
                (t, value, isSel, hasFocus, row, col) -> {
            String txt = value == null ? "—" : value.toString();
            JLabel lbl = new JLabel(txt, SwingConstants.CENTER);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lbl.setOpaque(true);
            lbl.setForeground(!txt.equals("—") ? new Color(0x2E7D32) : EmployeeDashboard.C_MUTED);
            lbl.setBackground(isSel ? new Color(0xE3F2FD)
                    : (row % 2 == 0 ? Color.WHITE : new Color(0xF8FAFC)));
            return lbl;
        });

        // Break — column 4
        table.getColumnModel().getColumn(4).setCellRenderer(
                (t, value, isSel, hasFocus, row, col) -> {
            String txt = value == null ? "—" : value.toString();
            JLabel lbl = new JLabel(txt, SwingConstants.CENTER);
            lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            lbl.setOpaque(true);
            lbl.setForeground(!txt.equals("—") ? new Color(0xE67E22) : EmployeeDashboard.C_MUTED);
            lbl.setBackground(isSel ? new Color(0xE3F2FD)
                    : (row % 2 == 0 ? Color.WHITE : new Color(0xF8FAFC)));
            return lbl;
        });

        // Center-align columns 0–3, 5
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i : new int[]{0, 1, 2, 3, 5})
            table.getColumnModel().getColumn(i).setCellRenderer(center);
    }

    // =========================================================================
    //  DATA LOADING
    // =========================================================================
    private void loadAttendanceData() {
        model.setRowCount(0);

        int empId;
        try {
            empId = getEmployeeId();
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Error resolving employee: " + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (empId == -1) {
            JOptionPane.showMessageDialog(this,
                    "No employee record found for: " + employeeCode,
                    "Not Found", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            String query =
                "SELECT " +
                "  a.date, " +
                "  a.status, " +
                "  COALESCE(a.time_in,  TIME(MIN(tl_in.log_time)))  AS resolved_time_in, " +
                "  COALESCE(a.time_out, TIME(MAX(tl_out.log_time))) AS resolved_time_out, " +
                "  CASE " +
                "    WHEN a.hours_worked > 0 THEN a.hours_worked " +
                "    WHEN MIN(tl_in.log_time) IS NOT NULL AND MAX(tl_out.log_time) IS NOT NULL " +
                "      THEN ROUND(TIMESTAMPDIFF(MINUTE, MIN(tl_in.log_time), MAX(tl_out.log_time)) / 60.0, 2) " +
                "    ELSE 0 " +
                "  END AS computed_hours, " +
                "  CASE " +
                "    WHEN a.overtime > 0 THEN a.overtime " +
                "    WHEN MIN(tl_in.log_time) IS NOT NULL AND MAX(tl_out.log_time) IS NOT NULL " +
                "      THEN GREATEST(0, ROUND(TIMESTAMPDIFF(MINUTE, MIN(tl_in.log_time), MAX(tl_out.log_time)) / 60.0, 2) - " + STANDARD_HOURS + ") " +
                "    ELSE 0 " +
                "  END AS computed_overtime, " +
                "  COALESCE((" +
                "    SELECT SUM(TIMESTAMPDIFF(MINUTE, bo.log_time, " +
                "      (SELECT MIN(bi.log_time) FROM time_logs bi " +
                "       WHERE bi.employee_id = bo.employee_id " +
                "         AND bi.log_type = 'break_in' " +
                "         AND bi.log_time > bo.log_time " +
                "         AND DATE(bi.log_time) = DATE(bo.log_time)))) " +
                "    FROM time_logs bo " +
                "    WHERE bo.employee_id = a.employee_id " +
                "      AND DATE(bo.log_time) = a.date " +
                "      AND bo.log_type = 'break_out' " +
                "  ), 0) AS total_break_minutes " +
                "FROM attendance a " +
                "LEFT JOIN time_logs tl_in " +
                "  ON tl_in.employee_id = a.employee_id " +
                "  AND DATE(tl_in.log_time) = a.date " +
                "  AND tl_in.log_type = 'time_in' " +
                "LEFT JOIN time_logs tl_out " +
                "  ON tl_out.employee_id = a.employee_id " +
                "  AND DATE(tl_out.log_time) = a.date " +
                "  AND tl_out.log_type = 'time_out' " +
                "WHERE a.employee_id = ? " +
                "  AND MONTH(a.date) = MONTH(CURDATE()) " +
                "  AND YEAR(a.date)  = YEAR(CURDATE()) " +
                "GROUP BY a.date, a.status, a.time_in, a.time_out, a.hours_worked, a.overtime " +
                "ORDER BY a.date DESC";

            ResultSet rs = DatabaseConnection.executeQuery(query, empId);

            double totalHours = 0, totalOT = 0;
            long   totalBreakMins = 0;
            int    presentDays = 0;
            String[] dayNames = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
            java.util.Calendar cal = java.util.Calendar.getInstance();

            while (rs.next()) {
                java.sql.Date date  = rs.getDate("date");
                double hours        = rs.getDouble("computed_hours");
                double ot           = hours > STANDARD_HOURS ? hours - STANDARD_HOURS : 0;
                Time   timeIn       = rs.getTime("resolved_time_in");
                Time   timeOut      = rs.getTime("resolved_time_out");
                long   breakMins    = rs.getLong("total_break_minutes");
                String dbStatus     = rs.getString("status");

                String displayStatus = formatStatusForDisplay(dbStatus, timeIn);

                totalHours     += hours;
                totalOT        += ot;
                totalBreakMins += breakMins;
                if (!displayStatus.equalsIgnoreCase("Absent")) presentDays++;

                cal.setTime(date);
                String dayName = dayNames[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1];

                model.addRow(new Object[]{
                    new java.text.SimpleDateFormat("MMM dd, yyyy").format(date),
                    dayName,
                    timeIn  != null ? timeIn.toString().substring(0, 5)  : "--:--",
                    timeOut != null ? timeOut.toString().substring(0, 5) : "--:--",
                    breakMins > 0 ? breakMins + "m" : "—",
                    hours > 0 ? String.format("%.1fh", hours) : "—",
                    ot    > 0 ? String.format("+%.1fh", ot)   : "—",
                    displayStatus
                });
            }
            rs.close();

            if (model.getRowCount() == 0) {
                loadFromTimeLogsOnly(empId, dayNames);
                updateButtonAndStatusState(empId);
                return;
            }

            updateKpis(totalHours, totalOT, presentDays, totalBreakMins);
            updateButtonAndStatusState(empId);

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Error loading attendance: " + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadFromTimeLogsOnly(int empId, String[] dayNames) throws SQLException {
        String query =
            "SELECT " +
            "  DATE(tl_in.log_time) AS log_date, " +
            "  TIME(MIN(tl_in.log_time))  AS time_in, " +
            "  TIME(MAX(tl_out.log_time)) AS time_out, " +
            "  ROUND(TIMESTAMPDIFF(MINUTE, MIN(tl_in.log_time), MAX(tl_out.log_time)) / 60.0, 2) AS hours_worked, " +
            "  COALESCE((" +
            "    SELECT SUM(TIMESTAMPDIFF(MINUTE, bo.log_time, " +
            "      (SELECT MIN(bi.log_time) FROM time_logs bi " +
            "       WHERE bi.employee_id = bo.employee_id " +
            "         AND bi.log_type = 'break_in' " +
            "         AND bi.log_time > bo.log_time " +
            "         AND DATE(bi.log_time) = DATE(bo.log_time)))) " +
            "    FROM time_logs bo " +
            "    WHERE bo.employee_id = tl_in.employee_id " +
            "      AND DATE(bo.log_time) = DATE(tl_in.log_time) " +
            "      AND bo.log_type = 'break_out' " +
            "  ), 0) AS total_break_minutes " +
            "FROM time_logs tl_in " +
            "LEFT JOIN time_logs tl_out " +
            "  ON tl_out.employee_id = tl_in.employee_id " +
            "  AND DATE(tl_out.log_time) = DATE(tl_in.log_time) " +
            "  AND tl_out.log_type = 'time_out' " +
            "WHERE tl_in.employee_id = ? " +
            "  AND tl_in.log_type = 'time_in' " +
            "  AND MONTH(tl_in.log_time) = MONTH(CURDATE()) " +
            "  AND YEAR(tl_in.log_time)  = YEAR(CURDATE()) " +
            "GROUP BY DATE(tl_in.log_time) " +
            "ORDER BY log_date DESC";

        ResultSet rs = DatabaseConnection.executeQuery(query, empId);

        double totalHours = 0, totalOT = 0;
        long   totalBreakMins = 0;
        int    presentDays = 0;
        java.util.Calendar cal = java.util.Calendar.getInstance();

        while (rs.next()) {
            java.sql.Date date  = rs.getDate("log_date");
            double hours        = rs.getDouble("hours_worked");
            double ot           = hours > STANDARD_HOURS ? hours - STANDARD_HOURS : 0;
            Time   timeIn       = rs.getTime("time_in");
            Time   timeOut      = rs.getTime("time_out");
            long   breakMins    = rs.getLong("total_break_minutes");
            String derivedStatus = deriveStatusFromTimeIn(timeIn, timeOut);

            totalHours     += hours;
            totalOT        += ot;
            totalBreakMins += breakMins;
            if (timeIn != null) presentDays++;

            cal.setTime(date);
            String dayName = new String[]{"Sun","Mon","Tue","Wed","Thu","Fri","Sat"}
                             [cal.get(java.util.Calendar.DAY_OF_WEEK) - 1];

            model.addRow(new Object[]{
                new java.text.SimpleDateFormat("MMM dd, yyyy").format(date),
                dayName,
                timeIn  != null ? timeIn.toString().substring(0, 5)  : "--:--",
                timeOut != null ? timeOut.toString().substring(0, 5) : "--:--",
                breakMins > 0 ? breakMins + "m" : "—",
                hours > 0 ? String.format("%.1fh", hours) : "—",
                ot    > 0 ? String.format("+%.1fh", ot)   : "—",
                derivedStatus
            });
        }
        rs.close();

        updateKpis(totalHours, totalOT, presentDays, totalBreakMins);
    }

    // =========================================================================
    //  STATUS HELPERS
    // =========================================================================
    private String formatStatusForDisplay(String dbStatus, Time timeIn) {
        if (dbStatus != null && !dbStatus.isBlank()) {
            return switch (dbStatus.toLowerCase()) {
                case "on_duty", "on duty" -> "On Duty";
                case "late"               -> "Late";
                case "present"            -> "Present";
                case "absent"             -> "Absent";
                case "on_leave"           -> "On Leave";
                default                   -> dbStatus;
            };
        }
        return timeIn != null ? "On Duty" : "Absent";
    }

    private String deriveStatusFromTimeIn(Time timeIn, Time timeOut) {
        if (timeIn == null) return "Absent";
        java.util.Calendar inCal = java.util.Calendar.getInstance();
        inCal.setTime(timeIn);
        int inMinutes         = inCal.get(java.util.Calendar.HOUR_OF_DAY) * 60
                              + inCal.get(java.util.Calendar.MINUTE);
        int shiftStartMinutes = employeeShift.startHour * 60 + employeeShift.startMinute;
        boolean isLate        = inMinutes > shiftStartMinutes;
        if (timeOut == null) return isLate ? "Late" : "On Duty";
        return isLate ? "Late" : "Present";
    }

    // =========================================================================
    //  KPI UPDATE
    // =========================================================================
    private void updateKpis(double totalHours, double totalOT, int presentDays, long totalBreakMins) {
        totalHoursLabel.setText(String.format("%.1fh", totalHours));
        totalOTLabel.setText(String.format("%.1fh", totalOT));
        presentDaysLabel.setText(String.valueOf(presentDays));
        shiftLabel.setText(employeeShift.displayString());

        if (totalBreakMins >= 60) {
            totalBreakLabel.setText(totalBreakMins / 60 + "h " + totalBreakMins % 60 + "m");
        } else {
            totalBreakLabel.setText(totalBreakMins + "m");
        }
    }

    // =========================================================================
    //  DB HELPERS
    // =========================================================================
    private int getEmployeeId() throws SQLException {
        ResultSet rs = DatabaseConnection.executeQuery(
                "SELECT employee_id FROM employees WHERE employee_code = ?", employeeCode);
        if (rs.next()) {
            int id = rs.getInt("employee_id");
            rs.close();
            return id;
        }
        rs.close();
        try {
            int directId = Integer.parseInt(employeeCode);
            ResultSet rs2 = DatabaseConnection.executeQuery(
                    "SELECT employee_id FROM employees WHERE employee_id = ?", directId);
            if (rs2.next()) {
                int id = rs2.getInt("employee_id");
                rs2.close();
                return id;
            }
            rs2.close();
        } catch (NumberFormatException ignored) {}
        System.err.println("[EmployeeAttendance] Could not resolve employee_id for: " + employeeCode);
        return -1;
    }

    // =========================================================================
    //  UI COMPONENTS
    // =========================================================================
    private JPanel kpiCard(String label, JLabel valueLabel, Color accent, String icon) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EmployeeDashboard.C_BORDER, 1),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(EmployeeDashboard.C_MUTED);
        top.add(lbl, BorderLayout.WEST);

        JLabel ico = new JLabel(icon);
        ico.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
        top.add(ico, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        boolean isShiftCard = label.equals("Time Shift");
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, isShiftCard ? 22 : 28));
        valueLabel.setForeground(accent);
        valueLabel.setBorder(BorderFactory.createEmptyBorder(isShiftCard ? 12 : 6, 0, 0, 0));
        card.add(valueLabel, BorderLayout.CENTER);

        JPanel line = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(accent);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        line.setPreferredSize(new Dimension(0, 3));
        card.add(line, BorderLayout.SOUTH);
        return card;
    }

    private JButton makeIconBtn(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 12));
        btn.setBackground(Color.WHITE);
        btn.setForeground(EmployeeDashboard.C_TEXT);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EmployeeDashboard.C_BORDER, 1),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }
}