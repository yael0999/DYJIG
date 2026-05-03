package cc103.payrollsystem;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class EmployeeDashboardPanel extends JPanel {

    private final String employeeName;
    private final String employeeCode;
    private JLabel timeInStatusLabel;
    private JLabel latestSalaryLabel;
    private JLabel paydayLabel;
    private JLabel deductionsLabel;
    private JButton timeInBtn;
    private JButton timeOutBtn;
    private JButton breakOutBtn;   // NEW
    private JButton breakInBtn;    // NEW
    private int employeeId = -1;

    // Chart data loaded from DB
    private String[] chartMonths = {"", "", "", "", "", ""};
    private double[] chartValues  = {0, 0, 0, 0, 0, 0};
    private JPanel   chartHolder;

    public EmployeeDashboardPanel(String employeeName, String employeeCode) {
        this.employeeName = employeeName;
        this.employeeCode = employeeCode;
        setLayout(new BorderLayout());
        setBackground(EmployeeDashboard.C_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        loadEmployeeId();
        build();
        loadDashboardData();
    }

    // =========================================================================
    //  EMPLOYEE ID
    // =========================================================================
    private void loadEmployeeId() {
        try {
            ResultSet rs = DatabaseConnection.executeQuery(
                    "SELECT employee_id FROM employees WHERE employee_code = ?", employeeCode);
            if (rs.next()) {
                employeeId = rs.getInt("employee_id");
            } else {
                System.out.println("Employee not found for code: " + employeeCode);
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
        // ── Header ────────────────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 22, 0));

        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);
        titles.add(createTitle("Dashboard"));
        titles.add(createMuted("Welcome back, " + employeeName + ". Here's your overview."));
        header.add(titles, BorderLayout.WEST);

        String dateStr = new SimpleDateFormat("EEEE, MMMM d, yyyy").format(new Date());
        JLabel dateLbl = new JLabel(dateStr);
        dateLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        dateLbl.setForeground(EmployeeDashboard.C_MUTED);
        header.add(dateLbl, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ── Attendance buttons panel ──────────────────────────────────────────
        JPanel attendancePanel = buildAttendanceButtons();

        // ── KPI row ───────────────────────────────────────────────────────────
        JPanel scroll = new JPanel();
        scroll.setLayout(new BoxLayout(scroll, BoxLayout.Y_AXIS));
        scroll.setOpaque(false);

        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 16, 0));
        kpiRow.setOpaque(false);
        kpiRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        timeInStatusLabel = new JLabel("Not started");
        timeInStatusLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        latestSalaryLabel = new JLabel("$0");
        paydayLabel       = new JLabel("--");
        deductionsLabel   = new JLabel("$0");

        kpiRow.add(kpiCard("Today's Attendance", timeInStatusLabel, "Click TIME IN",  EmployeeDashboard.C_BLUE,   "⏰"));
        kpiRow.add(kpiCard("Latest Net Salary",   latestSalaryLabel, "Last month",     EmployeeDashboard.C_GREEN,  "💰"));
        kpiRow.add(kpiCard("Upcoming Payday",      paydayLabel,       "Next pay date",  EmployeeDashboard.C_ORANGE, "📅"));
        kpiRow.add(kpiCard("Total Deductions",     deductionsLabel,   "This month",     EmployeeDashboard.C_PURPLE, "📉"));
        scroll.add(kpiRow);
        scroll.add(Box.createVerticalStrut(20));

        // ── Chart holder ──────────────────────────────────────────────────────
        chartHolder = new JPanel(new GridLayout(1, 1, 16, 0));
        chartHolder.setOpaque(false);
        chartHolder.setPreferredSize(new Dimension(0, 300));
        chartHolder.add(buildSalaryChart());
        scroll.add(chartHolder);

        JScrollPane scroller = new JScrollPane(scroll);
        scroller.setBorder(BorderFactory.createEmptyBorder());
        scroller.getVerticalScrollBar().setUnitIncrement(12);

        attendancePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        JPanel centerPanel = new JPanel(new BorderLayout(0, 16));
        centerPanel.setOpaque(false);
        centerPanel.add(attendancePanel, BorderLayout.NORTH);
        centerPanel.add(scroller, BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);
    }

    // =========================================================================
    //  ATTENDANCE BUTTON PANEL  (Time In · Break Out · Break In · Time Out)
    // =========================================================================
    private JPanel buildAttendanceButtons() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 20));
        panel.setOpaque(false);
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EmployeeDashboard.C_BORDER, 1),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));

        // TIME IN
        timeInBtn = makeAttendanceBtn("⏰  TIME IN", new Color(0x4CAF50));
        timeInBtn.addActionListener(e -> recordTimeIn());

        // BREAK OUT
        breakOutBtn = makeAttendanceBtn("☕  BREAK OUT", new Color(0xF39C12));
        breakOutBtn.addActionListener(e -> recordBreakOut());

        // BREAK IN
        breakInBtn = makeAttendanceBtn("↩  BREAK IN", new Color(0x2196F3));
        breakInBtn.addActionListener(e -> recordBreakIn());

        // TIME OUT
        timeOutBtn = makeAttendanceBtn("🏁  TIME OUT", new Color(0xFF9800));
        timeOutBtn.addActionListener(e -> recordTimeOut());

        panel.add(timeInBtn);
        panel.add(breakOutBtn);
        panel.add(breakInBtn);
        panel.add(timeOutBtn);

        updateButtonStates();
        return panel;
    }

    /** Shared button factory — keeps all four buttons visually consistent. */
    private JButton makeAttendanceBtn(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI Emoji", Font.BOLD, 14));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setPreferredSize(new Dimension(160, 54));
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // =========================================================================
    //  BUTTON STATE MANAGEMENT
    // =========================================================================

    /**
     * Reads today's attendance + break logs and enables/disables buttons:
     *
     *  No record yet          → [TIME IN ✅]  [BREAK OUT ❌]  [BREAK IN ❌]  [TIME OUT ❌]
     *  Timed in, no break     → [TIME IN ❌]  [BREAK OUT ✅]  [BREAK IN ❌]  [TIME OUT ✅]
     *  On break               → [TIME IN ❌]  [BREAK OUT ❌]  [BREAK IN ✅]  [TIME OUT ❌]
     *  Break ended / multi    → [TIME IN ❌]  [BREAK OUT ✅]  [BREAK IN ❌]  [TIME OUT ✅]
     *  Timed out              → all ❌
     */
    private void updateButtonStates() {
        if (employeeId == -1) return;

        try {
            // ── Attendance row ────────────────────────────────────────────────
            boolean hasTI = false, hasTO = false;
            ResultSet attRs = DatabaseConnection.executeQuery(
                    "SELECT time_in, time_out FROM attendance "
                    + "WHERE employee_id = ? AND date = CURDATE()", employeeId);
            if (attRs.next()) {
                hasTI = attRs.getTime("time_in")  != null;
                hasTO = attRs.getTime("time_out") != null;
            }
            attRs.close();

            // ── Latest break-related log today ────────────────────────────────
            boolean onBreak = false;
            if (hasTI && !hasTO) {
                ResultSet brRs = DatabaseConnection.executeQuery(
                        "SELECT log_type FROM time_logs "
                        + "WHERE employee_id = ? "
                        + "  AND log_type IN ('break_out','break_in') "
                        + "  AND DATE(log_time) = CURDATE() "
                        + "ORDER BY log_time DESC LIMIT 1", employeeId);
                if (brRs.next()) {
                    onBreak = "break_out".equals(brRs.getString("log_type"));
                }
                brRs.close();
            }

            // ── Apply states ──────────────────────────────────────────────────
            if (!hasTI) {
                // Not yet timed in
                setBtn(timeInBtn,   true,  new Color(0x4CAF50));
                setBtn(breakOutBtn, false, new Color(0xBDBDBD));
                setBtn(breakInBtn,  false, new Color(0xBDBDBD));
                setBtn(timeOutBtn,  false, new Color(0xBDBDBD));

            } else if (hasTO) {
                // Shift complete — all done
                setBtn(timeInBtn,   false, new Color(0xBDBDBD));
                setBtn(breakOutBtn, false, new Color(0xBDBDBD));
                setBtn(breakInBtn,  false, new Color(0xBDBDBD));
                setBtn(timeOutBtn,  false, new Color(0xBDBDBD));

            } else if (onBreak) {
                // Currently on break — only Break In available
                setBtn(timeInBtn,   false, new Color(0xBDBDBD));
                setBtn(breakOutBtn, false, new Color(0xBDBDBD));
                setBtn(breakInBtn,  true,  new Color(0x2196F3));
                setBtn(timeOutBtn,  false, new Color(0xBDBDBD));

            } else {
                // Timed in, not on break — normal working state
                setBtn(timeInBtn,   false, new Color(0xBDBDBD));
                setBtn(breakOutBtn, true,  new Color(0xF39C12));
                setBtn(breakInBtn,  false, new Color(0xBDBDBD));
                setBtn(timeOutBtn,  true,  new Color(0xFF9800));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /** Sets enabled state + background colour in one call. */
    private void setBtn(JButton btn, boolean enabled, Color bg) {
        btn.setEnabled(enabled);
        btn.setBackground(bg);
    }

    // =========================================================================
    //  ACTIONS
    // =========================================================================

    // ── Time In ──────────────────────────────────────────────────────────────
    private void recordTimeIn() {
        if (employeeId == -1) { JOptionPane.showMessageDialog(this, "Employee not found!"); return; }
        try {
            // Determine late vs on_duty
            String shiftKey = "morning";
            ResultSet shiftRs = DatabaseConnection.executeQuery(
                    "SELECT time_shift FROM employees WHERE employee_id = ?", employeeId);
            if (shiftRs.next()) shiftKey = shiftRs.getString("time_shift");
            shiftRs.close();

            int shiftStartHour = switch (shiftKey.toLowerCase()) {
                case "afternoon" -> 12;
                case "mid_shift" -> 17;
                case "evening"   -> 21;
                default          -> 8;
            };

            java.util.Calendar now = java.util.Calendar.getInstance();
            int nowMinutes   = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE);
            String status    = nowMinutes > shiftStartHour * 60 ? "late" : "on_duty";

            ResultSet rs = DatabaseConnection.executeQuery(
                    "SELECT attendance_id, time_in FROM attendance "
                    + "WHERE employee_id = ? AND date = CURDATE()", employeeId);

            if (rs.next()) {
                if (rs.getTime("time_in") != null) {
                    JOptionPane.showMessageDialog(this,
                            "Already timed in at " + rs.getTime("time_in"),
                            "Already Timed In", JOptionPane.WARNING_MESSAGE);
                    rs.close(); return;
                }
                DatabaseConnection.executeUpdate(
                        "UPDATE attendance SET time_in = CURTIME(), status = ? WHERE attendance_id = ?",
                        status, rs.getInt("attendance_id"));
            } else {
                DatabaseConnection.executeUpdate(
                        "INSERT INTO attendance (employee_id, date, time_in, status) VALUES (?, CURDATE(), CURTIME(), ?)",
                        employeeId, status);
            }
            rs.close();

            DatabaseConnection.executeUpdate(
                    "INSERT INTO time_logs (employee_id, log_type, log_time, notes) VALUES (?, 'time_in', NOW(), 'Time in recorded')",
                    employeeId);

            JOptionPane.showMessageDialog(this, "✓ Time In recorded!", "Time In", JOptionPane.INFORMATION_MESSAGE);
            updateButtonStates();
            loadDashboardData();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ── Break Out ─────────────────────────────────────────────────────────────
    private void recordBreakOut() {
        if (employeeId == -1) return;
        try {
            DatabaseConnection.executeUpdate(
                    "INSERT INTO time_logs (employee_id, log_type, log_time, notes) VALUES (?, 'break_out', NOW(), 'Break started')",
                    employeeId);

            JOptionPane.showMessageDialog(this,
                    "☕ Break started! Don't forget to clock back in.",
                    "Break Out", JOptionPane.INFORMATION_MESSAGE);

            updateButtonStates();
            loadDashboardData();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ── Break In ──────────────────────────────────────────────────────────────
    private void recordBreakIn() {
        if (employeeId == -1) return;
        try {
            // Calculate break duration for the confirmation message
            long breakSecs = -1;
            ResultSet brRs = DatabaseConnection.executeQuery(
                    "SELECT TIMESTAMPDIFF(SECOND, log_time, NOW()) AS secs "
                    + "FROM time_logs "
                    + "WHERE employee_id = ? AND log_type = 'break_out' AND DATE(log_time) = CURDATE() "
                    + "ORDER BY log_time DESC LIMIT 1", employeeId);
            if (brRs.next()) breakSecs = brRs.getLong("secs");
            brRs.close();

            DatabaseConnection.executeUpdate(
                    "INSERT INTO time_logs (employee_id, log_type, log_time, notes) VALUES (?, 'break_in', NOW(), 'Break ended')",
                    employeeId);

            String durationMsg = breakSecs >= 0
                    ? String.format("\nBreak duration: %d min %d sec", breakSecs / 60, breakSecs % 60)
                    : "";

            JOptionPane.showMessageDialog(this,
                    "↩ Welcome back!" + durationMsg,
                    "Break In", JOptionPane.INFORMATION_MESSAGE);

            updateButtonStates();
            loadDashboardData();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ── Time Out ──────────────────────────────────────────────────────────────
    private void recordTimeOut() {
        if (employeeId == -1) { JOptionPane.showMessageDialog(this, "Employee not found!"); return; }
        try {
            ResultSet rs = DatabaseConnection.executeQuery(
                    "SELECT time_in, time_out FROM attendance WHERE employee_id = ? AND date = CURDATE()",
                    employeeId);

            if (!rs.next() || rs.getTime("time_in") == null) {
                JOptionPane.showMessageDialog(this,
                        "Please TIME IN first before timing out!",
                        "Not Timed In", JOptionPane.WARNING_MESSAGE);
                rs.close(); return;
            }
            if (rs.getTime("time_out") != null) {
                JOptionPane.showMessageDialog(this,
                        "You have already timed out at " + rs.getTime("time_out") + ".",
                        "Already Timed Out", JOptionPane.WARNING_MESSAGE);
                rs.close(); updateButtonStates(); return;
            }
            rs.close();

            int confirm = JOptionPane.showConfirmDialog(this,
                    "Are you sure you want to record your Time Out?\nThis cannot be undone.",
                    "Confirm Time Out", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) return;

            // If still on break, auto-close it first
            ResultSet brCheck = DatabaseConnection.executeQuery(
                    "SELECT log_type FROM time_logs "
                    + "WHERE employee_id = ? AND log_type IN ('break_out','break_in') "
                    + "  AND DATE(log_time) = CURDATE() "
                    + "ORDER BY log_time DESC LIMIT 1", employeeId);
            if (brCheck.next() && "break_out".equals(brCheck.getString("log_type"))) {
                DatabaseConnection.executeUpdate(
                        "INSERT INTO time_logs (employee_id, log_type, log_time, notes) "
                        + "VALUES (?, 'break_in', NOW(), 'Auto break-in on time out')", employeeId);
            }
            brCheck.close();

            DatabaseConnection.executeUpdate(
                    "UPDATE attendance SET "
                    + "  time_out     = CURTIME(), "
                    + "  hours_worked = ROUND(TIMESTAMPDIFF(MINUTE, time_in, CURTIME()) / 60.0, 1), "
                    + "  overtime     = GREATEST(0, ROUND((TIMESTAMPDIFF(MINUTE, time_in, CURTIME()) / 60.0) - 8, 1)) "
                    + "WHERE employee_id = ? AND date = CURDATE()", employeeId);

            DatabaseConnection.executeUpdate(
                    "UPDATE attendance SET status = CASE "
                    + "  WHEN status = 'on_duty' THEN 'present' ELSE status END "
                    + "WHERE employee_id = ? AND date = CURDATE()", employeeId);

            DatabaseConnection.executeUpdate(
                    "INSERT INTO time_logs (employee_id, log_type, log_time, notes) VALUES (?, 'time_out', NOW(), 'Time out recorded')",
                    employeeId);

            JOptionPane.showMessageDialog(this, "✓ Time Out recorded! Have a great day!",
                    "Time Out", JOptionPane.INFORMATION_MESSAGE);

            updateButtonStates();
            loadDashboardData();

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================================================================
    //  DATA LOADING
    // =========================================================================
    private void loadDashboardData() {
        if (employeeId == -1) return;
        try {
            // Attendance status label
            ResultSet attRs = DatabaseConnection.executeQuery(
                    "SELECT time_in, time_out FROM attendance WHERE employee_id = ? AND date = CURDATE()",
                    employeeId);
            if (attRs.next() && attRs.getTime("time_in") != null) {
                String timeIn = attRs.getTime("time_in").toString().substring(0, 5);
                if (attRs.getTime("time_out") != null) {
                    String timeOut = attRs.getTime("time_out").toString().substring(0, 5);
                    timeInStatusLabel.setText("<html>IN: " + timeIn + "<br>OUT: " + timeOut + "</html>");
                } else {
                    // Check if currently on break
                    ResultSet brRs = DatabaseConnection.executeQuery(
                            "SELECT log_type FROM time_logs "
                            + "WHERE employee_id = ? AND log_type IN ('break_out','break_in') "
                            + "  AND DATE(log_time) = CURDATE() "
                            + "ORDER BY log_time DESC LIMIT 1", employeeId);
                    boolean onBreak = brRs.next() && "break_out".equals(brRs.getString("log_type"));
                    brRs.close();

                    String breakTag = onBreak
                            ? "<br><span style='color:#F39C12;'>☕ On Break</span>"
                            : "<br><span style='color:gray;'>OUT: --</span>";
                    timeInStatusLabel.setText("<html>IN: " + timeIn + breakTag + "</html>");
                }
            } else {
                timeInStatusLabel.setText("Not started");
            }
            attRs.close();

            // Latest net salary
            ResultSet salRs = DatabaseConnection.executeQuery(
                    "SELECT net_pay FROM payroll WHERE employee_id = ? "
                    + "AND status IN ('processed','paid') "
                    + "ORDER BY period_year DESC, period_month DESC LIMIT 1", employeeId);
            if (salRs.next())
                latestSalaryLabel.setText("$" + String.format("%,.0f", salRs.getDouble("net_pay")));
            salRs.close();

            paydayLabel.setText(getPaydayDate());

            java.time.LocalDate now = java.time.LocalDate.now();
            ResultSet dedRs = DatabaseConnection.executeQuery(
                    "SELECT deductions FROM payroll WHERE employee_id = ? AND period_month = ? AND period_year = ?",
                    employeeId, now.getMonthValue(), now.getYear());
            if (dedRs.next())
                deductionsLabel.setText("$" + String.format("%,.0f", dedRs.getDouble("deductions")));
            dedRs.close();

            // Last 6 months salary chart
            ResultSet chartRs = DatabaseConnection.executeQuery(
                    "SELECT period_month, period_year, net_pay FROM payroll "
                    + "WHERE employee_id = ? AND status IN ('processed','paid') "
                    + "ORDER BY period_year DESC, period_month DESC LIMIT 6", employeeId);

            java.util.List<String> mLabels = new java.util.ArrayList<>();
            java.util.List<Double> mValues = new java.util.ArrayList<>();
            String[] monthNames = {"Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"};
            while (chartRs.next()) {
                mLabels.add(monthNames[chartRs.getInt("period_month") - 1]);
                mValues.add(chartRs.getDouble("net_pay"));
            }
            chartRs.close();

            java.util.Collections.reverse(mLabels);
            java.util.Collections.reverse(mValues);
            while (mLabels.size() < 6) { mLabels.add(0, ""); mValues.add(0, 0.0); }

            chartMonths = mLabels.toArray(new String[0]);
            chartValues = mValues.stream().mapToDouble(Double::doubleValue).toArray();

            chartHolder.removeAll();
            chartHolder.add(buildSalaryChart());
            chartHolder.revalidate();
            chartHolder.repaint();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // =========================================================================
    //  CHART
    // =========================================================================
    private JPanel buildSalaryChart() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EmployeeDashboard.C_BORDER, 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));

        JLabel title = new JLabel("Salary History (Net) — Last 6 Months");
        title.setFont(new Font("Segoe UI", Font.BOLD, 14));
        p.add(title, BorderLayout.NORTH);

        String[] months = chartMonths.clone();
        double[] values = chartValues.clone();

        JPanel chart = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int leftPad = 60, bottomPad = 50, topPad = 20;
                int chartH = getHeight() - bottomPad - topPad;
                int chartW = getWidth() - leftPad - 10;

                double rawMax = 0;
                for (double v : values) rawMax = Math.max(rawMax, v);
                double maxValue = rawMax == 0 ? 10000 : Math.ceil(rawMax / 1000.0) * 1000;

                int numBars  = values.length;
                int barWidth = Math.max(10, (chartW / numBars) - 12);

                for (int i = 0; i <= 5; i++) {
                    double fraction = i / 5.0;
                    int y = topPad + chartH - (int)(fraction * chartH);
                    g2.setColor(new Color(0xEEEEEE));
                    g2.drawLine(leftPad, y, leftPad + chartW, y);
                    g2.setColor(EmployeeDashboard.C_MUTED);
                    g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                    double lv = fraction * maxValue;
                    String label = lv >= 1000 ? String.format("$%.0fk", lv / 1000) : String.format("$%.0f", lv);
                    g2.drawString(label, 4, y + 4);
                }

                for (int i = 0; i < numBars; i++) {
                    int x    = leftPad + i * (barWidth + 12);
                    int barH = maxValue == 0 ? 0 : (int)((values[i] / maxValue) * chartH);
                    int y    = topPad + chartH - barH;
                    g2.setColor(values[i] == 0 ? new Color(0xDDDDDD) : new Color(0x2196F3));
                    g2.fillRoundRect(x, y, barWidth, Math.max(barH, 2), 8, 8);
                    g2.setColor(EmployeeDashboard.C_MUTED);
                    g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                    int lx = x + barWidth / 2 - g2.getFontMetrics().stringWidth(months[i]) / 2;
                    g2.drawString(months[i], lx, topPad + chartH + 18);
                    if (values[i] > 0) {
                        g2.setColor(EmployeeDashboard.C_TEXT);
                        g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                        String val = String.format("$%.0fk", values[i] / 1000);
                        int vx = x + barWidth / 2 - g2.getFontMetrics().stringWidth(val) / 2;
                        g2.drawString(val, vx, y - 4);
                    }
                }
                g2.dispose();
            }
        };
        chart.setPreferredSize(new Dimension(800, 280));
        p.add(chart, BorderLayout.CENTER);
        return p;
    }

    // =========================================================================
    //  HELPERS
    // =========================================================================
    private String getPaydayDate() {
        java.time.LocalDate today  = java.time.LocalDate.now();
        java.time.LocalDate payday = java.time.LocalDate.of(today.getYear(), today.getMonth(), 30);
        if (payday.isBefore(today)) payday = payday.plusMonths(1);
        return new SimpleDateFormat("MMM dd").format(java.sql.Date.valueOf(payday));
    }

    private JLabel createTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 22));
        l.setForeground(EmployeeDashboard.C_TEXT);
        return l;
    }

    private JLabel createMuted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        l.setForeground(EmployeeDashboard.C_MUTED);
        return l;
    }

    private JPanel kpiCard(String label, JLabel valueLabel, String sub, Color accent, String icon) {
        JPanel p = new JPanel(new BorderLayout(10, 5));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EmployeeDashboard.C_BORDER, 1),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        p.setPreferredSize(new Dimension(0, 120));

        JPanel strip = new JPanel();
        strip.setBackground(accent);
        strip.setPreferredSize(new Dimension(5, 0));
        p.add(strip, BorderLayout.WEST);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(EmployeeDashboard.C_MUTED);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        valueLabel.setForeground(EmployeeDashboard.C_TEXT);

        JLabel s = new JLabel(sub);
        s.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        s.setForeground(accent);

        content.add(lbl);
        content.add(Box.createVerticalStrut(5));
        content.add(valueLabel);
        content.add(Box.createVerticalStrut(5));
        content.add(s);
        p.add(content, BorderLayout.CENTER);

        JLabel ico = new JLabel(icon);
        ico.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
        p.add(ico, BorderLayout.EAST);

        return p;
    }
}