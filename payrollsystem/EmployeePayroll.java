package cc103.payrollsystem;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;

public class EmployeePayroll extends JPanel {

    private final String employeeName;
    private DefaultTableModel model;
    private JLabel totalNetLabel;
    private JLabel totalGrossLabel;
    private JLabel totalDeductionsLabel;
    private JLabel totalPayslipsLabel;

    public EmployeePayroll(String employeeName) {
        this.employeeName = employeeName;
        setLayout(new BorderLayout());
        setBackground(EmployeeDashboard.C_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        build();
        loadPayrollData();
    }

    private void build() {
        // ── Header ───────────────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 24, 0));

        JPanel titleGroup = new JPanel();
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));
        titleGroup.setOpaque(false);

        JLabel title = new JLabel("Payroll");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(EmployeeDashboard.C_TEXT);

        JLabel sub = new JLabel("View your payslips and salary details");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(EmployeeDashboard.C_MUTED);

        titleGroup.add(title);
        titleGroup.add(Box.createVerticalStrut(4));
        titleGroup.add(sub);
        header.add(titleGroup, BorderLayout.WEST);

        JButton refreshBtn = makeIconBtn("🔄 Refresh");
        refreshBtn.addActionListener(e -> loadPayrollData());
        header.add(refreshBtn, BorderLayout.EAST);

        // ── KPI cards ─────────────────────────────────────────────────────────
        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 14, 0));
        kpiRow.setOpaque(false);

        totalNetLabel        = new JLabel("$0");
        totalGrossLabel      = new JLabel("$0");
        totalDeductionsLabel = new JLabel("$0");
        totalPayslipsLabel   = new JLabel("0");

        kpiRow.add(kpiCard("Total Net Pay",    totalNetLabel,        new Color(0x2ECC71), "💰"));
        kpiRow.add(kpiCard("Total Gross Pay",  totalGrossLabel,      new Color(0x2196F3), "📈"));
        kpiRow.add(kpiCard("Total Deductions", totalDeductionsLabel, new Color(0xE74C3C), "📉"));
        kpiRow.add(kpiCard("Total Payslips",   totalPayslipsLabel,   new Color(0x9B59B6), "🧾"));

        // ── Single NORTH wrapper ──────────────────────────────────────────────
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

        // Table card header bar
        JPanel tableHeader = new JPanel(new BorderLayout());
        tableHeader.setBackground(Color.WHITE);
        tableHeader.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, EmployeeDashboard.C_BORDER),
                BorderFactory.createEmptyBorder(14, 20, 14, 20)));

        JLabel tableTitle = new JLabel("Payslip History");
        tableTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tableTitle.setForeground(EmployeeDashboard.C_TEXT);
        tableHeader.add(tableTitle, BorderLayout.WEST);

        JLabel allTimeBadge = new JLabel("All Time");
        allTimeBadge.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        allTimeBadge.setForeground(Color.WHITE);
        allTimeBadge.setBackground(new Color(0x2ECC71));
        allTimeBadge.setOpaque(true);
        allTimeBadge.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        tableHeader.add(allTimeBadge, BorderLayout.EAST);

        tableCard.add(tableHeader, BorderLayout.NORTH);

        // ── Table ─────────────────────────────────────────────────────────────
        String[] cols = {"Period", "Processed Date", "Gross Pay", "Deductions", "Net Pay", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        JTable table = new JTable(model) {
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
        th.setPreferredSize(new Dimension(0, 40));
        th.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, EmployeeDashboard.C_BORDER));
        th.setReorderingAllowed(false);

        // Column widths
        int[] widths = {140, 130, 120, 120, 120, 100};
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        // Center renderer
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < cols.length - 1; i++)
            table.getColumnModel().getColumn(i).setCellRenderer(center);

        // Gross pay — blue text
        table.getColumnModel().getColumn(2).setCellRenderer((t, value, isSel, hasFocus, row, col) -> {
            JLabel lbl = new JLabel(value == null ? "" : value.toString(), SwingConstants.CENTER);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
            lbl.setOpaque(true);
            lbl.setForeground(new Color(0x2196F3));
            lbl.setBackground(isSel ? new Color(0xE3F2FD)
                    : (row % 2 == 0 ? Color.WHITE : new Color(0xF8FAFC)));
            return lbl;
        });

        // Deductions — red text
        table.getColumnModel().getColumn(3).setCellRenderer((t, value, isSel, hasFocus, row, col) -> {
            JLabel lbl = new JLabel(value == null ? "" : value.toString(), SwingConstants.CENTER);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
            lbl.setOpaque(true);
            lbl.setForeground(new Color(0xE74C3C));
            lbl.setBackground(isSel ? new Color(0xE3F2FD)
                    : (row % 2 == 0 ? Color.WHITE : new Color(0xF8FAFC)));
            return lbl;
        });

        // Net pay — green text
        table.getColumnModel().getColumn(4).setCellRenderer((t, value, isSel, hasFocus, row, col) -> {
            JLabel lbl = new JLabel(value == null ? "" : value.toString(), SwingConstants.CENTER);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
            lbl.setOpaque(true);
            lbl.setForeground(new Color(0x2ECC71));
            lbl.setBackground(isSel ? new Color(0xE3F2FD)
                    : (row % 2 == 0 ? Color.WHITE : new Color(0xF8FAFC)));
            return lbl;
        });

        // Status badge renderer
        table.getColumnModel().getColumn(5).setCellRenderer((t, value, isSel, hasFocus, row, col) -> {
            String status = value == null ? "" : value.toString();
            JLabel badge = new JLabel(status, SwingConstants.CENTER);
            badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
            badge.setOpaque(true);
            badge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            switch (status.toLowerCase()) {
                case "paid"      -> { badge.setBackground(new Color(0xE8F5E9)); badge.setForeground(new Color(0x2E7D32)); }
                case "processed" -> { badge.setBackground(new Color(0xE3F2FD)); badge.setForeground(new Color(0x1565C0)); }
                case "pending"   -> { badge.setBackground(new Color(0xFFF3E0)); badge.setForeground(new Color(0xE65100)); }
                default          -> { badge.setBackground(new Color(0xF5F5F5)); badge.setForeground(EmployeeDashboard.C_MUTED); }
            }
            JPanel wrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 8));
            wrap.setBackground(isSel ? new Color(0xE3F2FD)
                    : (row % 2 == 0 ? Color.WHITE : new Color(0xF8FAFC)));
            wrap.add(badge);
            return wrap;
        });

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(Color.WHITE);
        tableCard.add(scrollPane, BorderLayout.CENTER);

        add(tableCard, BorderLayout.CENTER);
    }

    private void loadPayrollData() {
        try {
            String empQuery = "SELECT employee_id FROM employees " +
                              "WHERE CONCAT(first_name, ' ', last_name) = ?";
            ResultSet empRs = DatabaseConnection.executeQuery(empQuery, employeeName);
            if (!empRs.next()) return;
            int empId = empRs.getInt("employee_id");
            empRs.close();

            String query = "SELECT * FROM payroll WHERE employee_id = ? " +
                           "ORDER BY period_year DESC, period_month DESC";
            ResultSet rs = DatabaseConnection.executeQuery(query, empId);

            model.setRowCount(0);

            String[] months = {"January","February","March","April","May","June",
                               "July","August","September","October","November","December"};

            double sumNet = 0, sumGross = 0, sumDed = 0;
            int count = 0;

            while (rs.next()) {
                int month = rs.getInt("period_month");
                int year  = rs.getInt("period_year");
                String period = months[month - 1] + " " + year;

                double gross = rs.getDouble("gross_pay");
                double ded   = rs.getDouble("deductions");
                double net   = rs.getDouble("net_pay");

                sumGross += gross;
                sumDed   += ded;
                sumNet   += net;
                count++;

                model.addRow(new Object[]{
                    period,
                    rs.getDate("processed_date") != null
                        ? new java.text.SimpleDateFormat("MMM dd, yyyy")
                            .format(rs.getDate("processed_date"))
                        : "—",
                    String.format("$%,.2f", gross),
                    String.format("-$%,.2f", ded),
                    String.format("$%,.2f", net),
                    rs.getString("status")
                });
            }
            rs.close();

            // Update KPI cards
            totalNetLabel.setText(String.format("$%,.0f", sumNet));
            totalGrossLabel.setText(String.format("$%,.0f", sumGross));
            totalDeductionsLabel.setText(String.format("$%,.0f", sumDed));
            totalPayslipsLabel.setText(String.valueOf(count));

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading payroll: " + e.getMessage());
        }
    }

    // ── UI helpers ────────────────────────────────────────────────────────────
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
        ico.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        top.add(ico, BorderLayout.EAST);

        card.add(top, BorderLayout.NORTH);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        valueLabel.setForeground(accent);
        valueLabel.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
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