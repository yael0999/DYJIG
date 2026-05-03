package cc103.payrollsystem;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Calendar;

public class AdminDashboardPanel extends JPanel {

    private JLabel totalEmployeesLabel;
    private JLabel onLeaveLabel;
    private JLabel monthlyPayrollLabel;
    private JLabel pendingPayrollsLabel;
    private JLabel attendanceRateLabel;
    private JPanel activitiesPanel;
    private Timer autoRefreshTimer;

    private String[] chartMonths = {"Nov", "Dec", "Jan", "Feb", "Mar", "Apr"};
    private int[] chartValues = {0, 0, 0, 0, 0, 0};

    public AdminDashboardPanel() {
        setLayout(new BorderLayout());
        setBackground(AdminDashboard.C_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        build();
        loadDashboardStats();
        loadRecentActivity();
        startAutoRefresh();
    }

    private void startAutoRefresh() {
        // Auto-refresh timestamps every 60 seconds (1 minute)
        autoRefreshTimer = new Timer(60000, e -> {
            if (isVisible() && activitiesPanel != null) {
                loadRecentActivity();
            }
        });
        autoRefreshTimer.start();
    }

    private void build() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 22, 0));

        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);
        titles.add(AdminDashboard.pageTitle("Admin Dashboard"));
        titles.add(AdminDashboard.muted("Organization-wide payroll overview."));
        header.add(titles, BorderLayout.WEST);

        String dateStr = new SimpleDateFormat("MMMM yyyy").format(new java.util.Date());
        JLabel dateLbl = new JLabel(dateStr);
        dateLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        dateLbl.setForeground(AdminDashboard.C_MUTED);
        header.add(dateLbl, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel scroll = new JPanel();
        scroll.setLayout(new BoxLayout(scroll, BoxLayout.Y_AXIS));
        scroll.setOpaque(false);

        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 16, 0));
        kpiRow.setOpaque(false);
        kpiRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        totalEmployeesLabel = new JLabel("0");
        onLeaveLabel = new JLabel("0 on leave");
        monthlyPayrollLabel = new JLabel("$0");
        pendingPayrollsLabel = new JLabel("0");
        attendanceRateLabel = new JLabel("—");

        kpiRow.add(kpiCard("Total Employees", totalEmployeesLabel, "Active employees", AdminDashboard.C_BLUE, "👥"));
        kpiRow.add(kpiCard("Monthly Payroll", monthlyPayrollLabel, "vs last month", AdminDashboard.C_GREEN, "💰"));
        kpiRow.add(kpiCard("Pending Payrolls", pendingPayrollsLabel, "Awaiting processing", AdminDashboard.C_ORANGE, "⏳"));
        kpiRow.add(kpiCard("Attendance Rate", attendanceRateLabel, "Current month", AdminDashboard.C_PURPLE, "📊"));
        scroll.add(kpiRow);
        scroll.add(Box.createVerticalStrut(20));

        JPanel row2 = new JPanel(new GridLayout(1, 2, 16, 0));
row2.setOpaque(false);
row2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 350)); // slightly tighter height
row2.add(buildPayrollChart());
row2.add(buildRecentActivityPanel());

// ✅ wrap to prevent vertical stretching
JPanel wrapper = new JPanel(new BorderLayout());
wrapper.setOpaque(false);
wrapper.add(row2, BorderLayout.NORTH);

scroll.add(wrapper);

        add(AdminDashboard.styledScroll(scroll), BorderLayout.CENTER);
    }

    private JPanel buildRecentActivityPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AdminDashboard.C_BORDER, 1),
                BorderFactory.createEmptyBorder(0, 0, 0, 0)));

        // Header with title and refresh button
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(true);
        headerPanel.setBackground(new Color(0xF8F9FB));
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, AdminDashboard.C_BORDER),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));

        JLabel title = new JLabel("Recent Activity");
        title.setFont(new Font("Segoe UI", Font.BOLD, 14));
        title.setForeground(AdminDashboard.C_TEXT);
        headerPanel.add(title, BorderLayout.WEST);

        JButton refreshBtn = new JButton("⟳ Refresh");
        refreshBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        refreshBtn.setForeground(AdminDashboard.C_BLUE);
        refreshBtn.setBackground(new Color(0xF0F4F8));
        refreshBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AdminDashboard.C_BORDER, 1),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        refreshBtn.setFocusPainted(false);
        refreshBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        refreshBtn.addActionListener(e -> {
            loadRecentActivity();
            refreshBtn.setText("✓ Refreshed!");
            Timer timer = new Timer(1500, ev -> refreshBtn.setText("⟳ Refresh"));
            timer.setRepeats(false);
            timer.start();
        });
        headerPanel.add(refreshBtn, BorderLayout.EAST);

        p.add(headerPanel, BorderLayout.NORTH);

        // Activities panel with scroll
        activitiesPanel = new JPanel();
        activitiesPanel.setLayout(new BoxLayout(activitiesPanel, BoxLayout.Y_AXIS));
        activitiesPanel.setOpaque(false);
        activitiesPanel.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));

        JScrollPane scrollPane = new JScrollPane(activitiesPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setPreferredSize(new Dimension(0, 320));
        scrollPane.getViewport().setBackground(Color.WHITE);

        p.add(scrollPane, BorderLayout.CENTER);
        return p;
    }

    private void loadRecentActivity() {
        if (activitiesPanel == null) {
            return;
        }

        activitiesPanel.removeAll();

        try {
            ResultSet rs = ActivityLogger.getRecentActivities(10);
            boolean hasActivities = false;

            while (rs.next()) {
                hasActivities = true;
                String actionType = rs.getString("action_type");
                String description = rs.getString("action_description");
                String employeeName = rs.getString("employee_name");
                Timestamp createdAt = rs.getTimestamp("created_at");

                String timeAgo = getTimeAgo(createdAt);

                activitiesPanel.add(createActivityItem(actionType, description, employeeName, timeAgo, createdAt));
                activitiesPanel.add(Box.createVerticalStrut(4));
            }
            rs.close();

            if (!hasActivities) {
                JPanel emptyPanel = new JPanel(new GridBagLayout());
                emptyPanel.setBackground(Color.WHITE);
                emptyPanel.setPreferredSize(new Dimension(0, 200));

                JLabel emptyLabel = new JLabel("📭 No recent activities yet");
                emptyLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                emptyLabel.setForeground(AdminDashboard.C_MUTED);
                emptyPanel.add(emptyLabel);
                activitiesPanel.add(emptyPanel);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            JPanel errorPanel = new JPanel();
            errorPanel.setBackground(Color.WHITE);
            JLabel errorLabel = new JLabel("⚠️ Error loading activities: " + e.getMessage());
            errorLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            errorLabel.setForeground(Color.RED);
            errorPanel.add(errorLabel);
            activitiesPanel.add(errorPanel);
        }

        activitiesPanel.revalidate();
        activitiesPanel.repaint();
    }

    private String getTimeAgo(Timestamp timestamp) {
        long now = System.currentTimeMillis();
        long then = timestamp.getTime();
        long diffMinutes = (now - then) / (60 * 1000);

        if (diffMinutes < 1) {
            return "Just now";
        }
        if (diffMinutes < 60) {
            return diffMinutes + " min" + (diffMinutes == 1 ? "" : "s") + " ago";
        }

        long diffHours = diffMinutes / 60;
        if (diffHours < 24) {
            return diffHours + " hour" + (diffHours == 1 ? "" : "s") + " ago";
        }

        long diffDays = diffHours / 24;
        if (diffDays < 7) {
            return diffDays + " day" + (diffDays == 1 ? "" : "s") + " ago";
        }

        long diffWeeks = diffDays / 7;
        if (diffWeeks < 4) {
            return diffWeeks + " week" + (diffWeeks == 1 ? "" : "s") + " ago";
        }

        return new SimpleDateFormat("MMM dd, yyyy").format(timestamp);
    }

    private JPanel createActivityItem(String actionType, String description, String employeeName, String timeAgo, Timestamp timestamp) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xF0F0F0)),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));

        // Left side - Icon based on action type
        JPanel iconPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        iconPanel.setOpaque(false);
        iconPanel.setPreferredSize(new Dimension(36, 36));

        JLabel iconLabel = getActionIcon(actionType);
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        iconPanel.add(iconLabel);

        // Center - Action text
        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false);

        String mainText = (description != null && !description.isEmpty()) ? description : actionType.replace("_", " ");
        JLabel actionLbl = new JLabel(mainText);
        actionLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        actionLbl.setForeground(AdminDashboard.C_TEXT);
        actionLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        String personName = employeeName != null ? employeeName : "System";
        JLabel personLbl = new JLabel(personName);
        personLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        personLbl.setForeground(AdminDashboard.C_MUTED);
        personLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        textPanel.add(actionLbl);
        textPanel.add(Box.createVerticalStrut(4));
        textPanel.add(personLbl);

        // Right side - Time
        JPanel timePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        timePanel.setOpaque(false);
        timePanel.setPreferredSize(new Dimension(100, 36));

        JLabel timeLbl = new JLabel(timeAgo);
        timeLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        timeLbl.setForeground(AdminDashboard.C_MUTED);
        timePanel.add(timeLbl);

        row.add(iconPanel, BorderLayout.WEST);
        row.add(textPanel, BorderLayout.CENTER);
        row.add(timePanel, BorderLayout.EAST);

        return row;
    }

    private JLabel getActionIcon(String actionType) {
        JLabel icon = new JLabel();
        if (actionType == null) {
            icon.setText("📋");
        } else {
            switch (actionType) {
                case "EMPLOYEE_ADDED":
                    icon.setText("👤");
                    break;
                case "PAYROLL_PROCESSED":
                    icon.setText("💰");
                    break;
                case "LEAVE_APPROVED":
                    icon.setText("✅");
                    break;
                case "PROFILE_UPDATED":
                    icon.setText("✏️");
                    break;
                case "TIME_IN":
                    icon.setText("⏰");
                    break;
                case "TIME_OUT":
                    icon.setText("🏁");
                    break;
                case "OVERTIME_LOGGED":
                    icon.setText("⚡");
                    break;
                default:
                    icon.setText("📋");
                    break;
            }
        }
        return icon;
    }

    private void loadDashboardStats() {
        try {
            ResultSet rs1 = DatabaseConnection.executeQuery("SELECT COUNT(*) as total FROM employees WHERE status = 'active'");
            if (rs1.next()) {
                totalEmployeesLabel.setText(String.valueOf(rs1.getInt("total")));
            }
            rs1.close();

            ResultSet rs2 = DatabaseConnection.executeQuery("SELECT COUNT(*) as total FROM employees WHERE status = 'on_leave'");
            if (rs2.next()) {
                onLeaveLabel.setText(rs2.getInt("total") + " on leave");
            }
            rs2.close();

            Calendar now = Calendar.getInstance();
            int currentMonth = now.get(Calendar.MONTH) + 1;
            int currentYear = now.get(Calendar.YEAR);

            ResultSet rs3 = DatabaseConnection.executeQuery(
                    "SELECT SUM(net_pay) as total FROM payroll "
                    + "WHERE period_month = ? AND period_year = ? AND status = 'processed'",
                    currentMonth, currentYear);
            if (rs3.next()) {
                double total = rs3.getDouble("total");
                monthlyPayrollLabel.setText("$" + String.format("%,.0f", total));
            }
            rs3.close();

            ResultSet rs4 = DatabaseConnection.executeQuery("SELECT COUNT(*) as total FROM payroll WHERE status = 'pending'");
            if (rs4.next()) {
                pendingPayrollsLabel.setText(String.valueOf(rs4.getInt("total")));
            }
            rs4.close();

            ResultSet rs5 = DatabaseConnection.executeQuery(
                    "SELECT "
                    + "  COUNT(*) AS total_employees, "
                    + "  SUM(CASE WHEN status = 'active' THEN 1 ELSE 0 END) AS present_employees "
                    + "FROM employees "
                    + "WHERE status != 'terminated'"
            );
            if (rs5.next()) {
                int total = rs5.getInt("total_employees");
                int present = rs5.getInt("present_employees");
                if (total > 0) {
                    double rate = (present * 100.0) / total;
                    attendanceRateLabel.setText(String.format("%.1f%%", rate));
                } else {
                    attendanceRateLabel.setText("N/A");
                }
            }
            rs5.close();

            loadChartData();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadChartData() throws SQLException {
        Calendar cal = Calendar.getInstance();
        int[] months = new int[6];
        int[] years = new int[6];
        String[] labels = new String[6];
        String[] abbrev = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

        for (int i = 5; i >= 0; i--) {
            months[5 - i] = cal.get(Calendar.MONTH) + 1;
            years[5 - i] = cal.get(Calendar.YEAR);
            labels[5 - i] = abbrev[cal.get(Calendar.MONTH)];
            cal.add(Calendar.MONTH, -1);
        }

        int[] values = new int[6];

        for (int i = 0; i < 6; i++) {
            ResultSet rs = DatabaseConnection.executeQuery(
                    "SELECT COALESCE(SUM(net_pay), 0) as total FROM payroll "
                    + "WHERE period_month = " + months[i]
                    + " AND period_year = " + years[i]
                    + " AND status = 'processed'");
            if (rs.next()) {
                values[i] = (int) rs.getDouble("total");
            }
            rs.close();
        }

        chartMonths = labels;
        chartValues = values;
        repaint();
    }

    private JPanel kpiCard(String label, JLabel valueLabel, String sub, Color accent, String icon) {
    JPanel p = new JPanel(new BorderLayout());
    p.setBackground(Color.WHITE);
    p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(AdminDashboard.C_BORDER, 1),
            BorderFactory.createEmptyBorder(12, 16, 12, 16)));

    // Left accent strip
    JPanel strip = new JPanel();
    strip.setBackground(accent);
    strip.setPreferredSize(new Dimension(5, 0));
    p.add(strip, BorderLayout.WEST);

    // Main content
    JPanel content = new JPanel(new BorderLayout());
    content.setOpaque(false);
    content.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
    p.add(content, BorderLayout.CENTER);

    // Top row (label + icon)
    JPanel top = new JPanel(new BorderLayout());
    top.setOpaque(false);

    JLabel lbl = new JLabel(label);
    lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    lbl.setForeground(AdminDashboard.C_MUTED);

    JLabel ico = new JLabel(icon);
    ico.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20)); // slightly smaller = cleaner

    top.add(lbl, BorderLayout.WEST);
    top.add(ico, BorderLayout.EAST);

    content.add(top, BorderLayout.NORTH);

    // Center value
    valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
    valueLabel.setForeground(AdminDashboard.C_TEXT);
    content.add(valueLabel, BorderLayout.CENTER);

    // Bottom text
    JLabel s = new JLabel(sub);
    s.setFont(new Font("Segoe UI", Font.PLAIN, 11));
    s.setForeground(accent);
    content.add(s, BorderLayout.SOUTH);

    return p;

    }

    private JPanel buildPayrollChart() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AdminDashboard.C_BORDER, 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));

        JLabel title = new JLabel("Monthly Payroll Total");
        title.setFont(new Font("Segoe UI", Font.BOLD, 14));
        p.add(title, BorderLayout.NORTH);

        JPanel chart = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int n = chartMonths.length;
                int padLeft = 50;
                int padBot = 50;
                int padTop = 30;
                int padRight = 20;
                int chartW = getWidth() - padLeft - padRight;
                int chartH = getHeight() - padBot - padTop;

                int maxVal = 1;
                for (int v : chartValues) {
                    if (v > maxVal) {
                        maxVal = v;
                    }
                }
                int niceMax = maxVal == 0 ? 1000 : ((maxVal / 1000) + 1) * 1000;

                int gridLines = 5;
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                for (int gi = 0; gi <= gridLines; gi++) {
                    int yVal = niceMax * gi / gridLines;
                    int yPx = padTop + chartH - (int) ((double) yVal / niceMax * chartH);
                    g2.setColor(new Color(0xEEEEEE));
                    g2.drawLine(padLeft, yPx, padLeft + chartW, yPx);
                    g2.setColor(AdminDashboard.C_MUTED);
                    String yLbl = yVal >= 1000 ? "$" + (yVal / 1000) + "k" : "$" + yVal;
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(yLbl, padLeft - fm.stringWidth(yLbl) - 4, yPx + fm.getAscent() / 2 - 2);
                }

                int gap = 12;
                int barWidth = (chartW / n) - gap;
                if (barWidth < 8) {
                    barWidth = 8;
                }

                for (int i = 0; i < n; i++) {
                    int barH = (niceMax == 0) ? 0 : (int) ((double) chartValues[i] / niceMax * chartH);
                    int x = padLeft + i * (chartW / n) + gap / 2;
                    int y = padTop + chartH - barH;

                    g2.setColor(new Color(0x2196F3));
                    if (barH > 0) {
                        g2.fillRoundRect(x, y, barWidth, barH, 6, 6);
                    }

                    g2.setColor(AdminDashboard.C_MUTED);
                    g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                    FontMetrics fm = g2.getFontMetrics();
                    int lx = x + (barWidth - fm.stringWidth(chartMonths[i])) / 2;
                    g2.drawString(chartMonths[i], lx, padTop + chartH + 18);

                    if (chartValues[i] > 0) {
                        g2.setColor(AdminDashboard.C_TEXT);
                        g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                        fm = g2.getFontMetrics();
                        String vLbl = "$" + (chartValues[i] / 1000) + "k";
                        int vlx = x + (barWidth - fm.stringWidth(vLbl)) / 2;
                        g2.drawString(vLbl, vlx, y - 5);
                    }
                }

                g2.setColor(AdminDashboard.C_BORDER);
                g2.drawLine(padLeft, padTop + chartH, padLeft + chartW, padTop + chartH);
                g2.dispose();
            }
        };
        chart.setBackground(Color.WHITE);
        chart.setPreferredSize(new Dimension(0, 280));
        p.add(chart, BorderLayout.CENTER);
        return p;
    }
}
