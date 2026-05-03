package cc103.payrollsystem;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.Color;
import java.awt.Font;
import java.sql.*;
import java.io.FileOutputStream;
import java.time.LocalDate;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class AdminPayroll extends JPanel {

    private DefaultTableModel model;
    private JTable table;
    private JScrollPane scrollPane;
    private JPanel emptyStatePanel;
    private JPanel tableWrapper;
    private JComboBox<String> monthCombo;
    private JComboBox<String> yearCombo;
    private int currentMonth;
    private int currentYear;
    private JLabel totalGrossLabel, totalDeductionsLabel, totalNetLabel;
    private JComboBox<String> departmentFilter;
    private JTextField searchField;
    private Timer searchTimer;
    private JLabel emptyPeriodLabel;
    private JPanel searchWrap; // Added for border styling

    private static final String[] COLS = {"ID", "Employee", "Department", "Gross Pay", "Deductions", "Net Pay", "Status"};

    private static final Color BG = new Color(0xF4F5F7);
    private static final Color SURFACE = Color.WHITE;
    private static final Color SURFACE2 = new Color(0xF8F9FD);
    private static final Color BORDER = new Color(0xE2E5EC);
    private static final Color BORDER_FOCUS = new Color(0x6366F1);
    private static final Color TEXT_PRI = new Color(0x0F1117);
    private static final Color TEXT_SEC = new Color(0x5C6370);
    private static final Color TEXT_MUT = new Color(0x9CA3AF);
    private static final Color ACCENT = new Color(0x4F46E5);
    private static final Color ROW_ALT = new Color(0xFAFAFC);
    private static final Color ROW_SEL = new Color(0xEEF2FF);
    private static final Color HDR_BG = new Color(0xF8F9FB);

    public AdminPayroll() {
        LocalDate now = LocalDate.now();
        currentMonth = now.getMonthValue();
        currentYear = now.getYear();

        setLayout(new BorderLayout());
        setBackground(BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        build();
        loadPayrollData();
    }

    private void build() {
        // ── Header ───────────────────────────────────────────────────────────
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));

        JLabel title = new JLabel("Payroll Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(TEXT_PRI);

        JLabel sub = new JLabel("Process and manage employee payroll for each period");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(TEXT_SEC);

        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(sub);

        // ── Control Card ─────────────────────────────────────────────────────
        JPanel controlCard = new JPanel(new BorderLayout());
        controlCard.setBackground(SURFACE);
        controlCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));

        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        controlPanel.setOpaque(false);

        String[] months = {"January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"};
        monthCombo = new JComboBox<>(months);
        monthCombo.setSelectedIndex(currentMonth - 1);
        styleComboBox(monthCombo, 130);

        String[] years = {"2020", "2021", "2022", "2023", "2024", "2025", "2026", "2027", "2028", "2029", "2030"};
        yearCombo = new JComboBox<>(years);
        yearCombo.setSelectedItem(String.valueOf(currentYear));
        styleComboBox(yearCombo, 90);

        // Detach-safe period listeners
        monthCombo.addActionListener(e -> {
            currentMonth = monthCombo.getSelectedIndex() + 1;
            loadPayrollData();
        });
        yearCombo.addActionListener(e -> {
            currentYear = Integer.parseInt((String) yearCombo.getSelectedItem());
            loadPayrollData();
        });

        JButton calculateAllBtn = createButton("Calculate All", new Color(0x4CAF50));
        JButton processAllBtn = createButton("Process All Pending", new Color(0xFF9800));
        JButton exportBtn = createButton("📎 Export to Excel", new Color(0x9B59B6));

        calculateAllBtn.addActionListener(e -> calculateAllPayroll());
        processAllBtn.addActionListener(e -> processAllPending());
        exportBtn.addActionListener(e -> exportToExcel());

        JLabel periodLabel = new JLabel("Period:");
        periodLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        periodLabel.setForeground(TEXT_SEC);

        controlPanel.add(periodLabel);
        controlPanel.add(monthCombo);
        controlPanel.add(yearCombo);
        controlPanel.add(Box.createHorizontalStrut(20));
        controlPanel.add(calculateAllBtn);
        controlPanel.add(processAllBtn);
        controlPanel.add(Box.createHorizontalStrut(20));
        controlPanel.add(exportBtn);

        controlCard.add(controlPanel, BorderLayout.CENTER);

        JPanel northPanel = new JPanel(new BorderLayout(0, 12));
        northPanel.setOpaque(false);
        northPanel.add(header, BorderLayout.NORTH);
        northPanel.add(controlCard, BorderLayout.SOUTH);
        add(northPanel, BorderLayout.NORTH);

        // ── Stats Cards ───────────────────────────────────────────────────────
        totalGrossLabel = new JLabel("$0");
        totalDeductionsLabel = new JLabel("$0");
        totalNetLabel = new JLabel("$0");

        JPanel statsPanel = new JPanel(new GridLayout(1, 3, 16, 0));
        statsPanel.setOpaque(false);
        statsPanel.setBorder(BorderFactory.createEmptyBorder(16, 0, 16, 0));
        statsPanel.add(createStatCard("Total Gross Pay", totalGrossLabel, new Color(0x2196F3), "💰"));
        statsPanel.add(createStatCard("Total Deductions", totalDeductionsLabel, new Color(0xF44336), "📉"));
        statsPanel.add(createStatCard("Total Net Pay", totalNetLabel, new Color(0x4CAF50), "💵"));

        // ── Search + Filter Bar (UPDATED with placeholder) ───────────────────
        // Search wrap (border container only)
        searchWrap = new JPanel(new BorderLayout());
        searchWrap.setBackground(SURFACE2);
        searchWrap.setBorder(BorderFactory.createLineBorder(BORDER, 1));

        // Create search field with placeholder text (no separate label)
        searchField = new JTextField();
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        searchField.setBackground(SURFACE2);
        searchField.setForeground(Color.GRAY);
        searchField.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 10));
        
        // Set placeholder text
        String placeholder = "🔍 Search by employee name or ID...";
        searchField.setText(placeholder);
        
        // Add focus listener for placeholder behavior
        searchField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                searchWrap.setBorder(BorderFactory.createLineBorder(BORDER_FOCUS, 2));
                if (searchField.getText().equals(placeholder)) {
                    searchField.setText("");
                    searchField.setForeground(TEXT_PRI);
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                searchWrap.setBorder(BorderFactory.createLineBorder(BORDER, 1));
                if (searchField.getText().isEmpty()) {
                    searchField.setText(placeholder);
                    searchField.setForeground(Color.GRAY);
                }
            }
        });

        searchTimer = new Timer(300, e -> loadPayrollData());
        searchTimer.setRepeats(false);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                if (!searchField.getText().equals(placeholder)) {
                    searchTimer.restart();
                }
            }

            public void removeUpdate(DocumentEvent e) {
                if (!searchField.getText().equals(placeholder)) {
                    searchTimer.restart();
                }
            }

            public void changedUpdate(DocumentEvent e) {
                if (!searchField.getText().equals(placeholder)) {
                    searchTimer.restart();
                }
            }
        });

        searchWrap.add(searchField, BorderLayout.CENTER);

        // Clear button
        JButton clearBtn = new JButton("✕  Clear");
        clearBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        clearBtn.setForeground(Color.WHITE);
        clearBtn.setBackground(new Color(0xE53935));
        clearBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xC62828), 1),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)));
        clearBtn.setFocusPainted(false);
        clearBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        clearBtn.setOpaque(true);
        clearBtn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                clearBtn.setBackground(new Color(0xC62828));
            }

            public void mouseExited(MouseEvent e) {
                clearBtn.setBackground(new Color(0xE53935));
            }
        });
        clearBtn.addActionListener(e -> {
            searchField.setText(placeholder);
            searchField.setForeground(Color.GRAY);
            loadPayrollData();
        });

        // Right side — department filter
        JPanel rightFilters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightFilters.setOpaque(false);

        JLabel deptLabel = new JLabel("Department:");
        deptLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        deptLabel.setForeground(TEXT_SEC);
        rightFilters.add(deptLabel);

        String[] departments = {"All Departments", "Engineering", "Design", "Marketing",
            "Finance", "HR", "Operations", "IT", "Sales"};
        departmentFilter = new JComboBox<>(departments);
        styleComboBox(departmentFilter, 140);
        departmentFilter.addActionListener(e -> loadPayrollData());
        rightFilters.add(departmentFilter);

        // Layout: search field on left, clear button in middle, dept filter on right
        JPanel searchAndClear = new JPanel(new BorderLayout(6, 0));
        searchAndClear.setOpaque(false);
        searchAndClear.add(searchWrap, BorderLayout.CENTER);
        searchAndClear.add(clearBtn, BorderLayout.EAST);

        JPanel filterPanel = new JPanel(new BorderLayout(8, 0));
        filterPanel.setOpaque(false);
        filterPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        filterPanel.add(searchAndClear, BorderLayout.CENTER);
        filterPanel.add(rightFilters, BorderLayout.EAST);

        // ── Table ─────────────────────────────────────────────────────────────
        model = new DefaultTableModel(COLS, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        table = new JTable(model);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(48);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER);
        table.setSelectionBackground(ROW_SEL);
        table.setSelectionForeground(TEXT_PRI);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);

        JTableHeader tableHeader = table.getTableHeader();
        tableHeader.setFont(new Font("Segoe UI", Font.BOLD, 12));
        tableHeader.setForeground(TEXT_MUT);
        tableHeader.setBackground(HDR_BG);
        tableHeader.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        tableHeader.setReorderingAllowed(false);
        tableHeader.setPreferredSize(new Dimension(0, 42));

        int[] widths = {70, 180, 130, 130, 130, 130, 110};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        // General renderer
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object v, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                setHorizontalAlignment(col == 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
                setBorder(col == 1
                        ? BorderFactory.createEmptyBorder(0, 14, 0, 8)
                        : BorderFactory.createEmptyBorder(0, 8, 0, 8));
                setBackground(sel ? ROW_SEL : (row % 2 == 0 ? SURFACE : ROW_ALT));
                setForeground(TEXT_PRI);
                return this;
            }
        };
        for (int i = 0; i < COLS.length; i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        // Currency renderer
        DefaultTableCellRenderer currencyRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object v, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                setHorizontalAlignment(SwingConstants.CENTER);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                setBackground(sel ? ROW_SEL : (row % 2 == 0 ? SURFACE : ROW_ALT));
                setForeground(col == 3 ? new Color(0x2196F3)
                        : col == 4 ? new Color(0xF44336)
                                : new Color(0x4CAF50));
                return this;
            }
        };
        table.getColumnModel().getColumn(3).setCellRenderer(currencyRenderer);
        table.getColumnModel().getColumn(4).setCellRenderer(currencyRenderer);
        table.getColumnModel().getColumn(5).setCellRenderer(currencyRenderer);

        // Status renderer
        table.getColumn("Status").setCellRenderer((t, value, sel, foc, row, col) -> {
            String status = value == null ? "" : value.toString();
            JLabel lbl = new JLabel(formatStatus(status));
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lbl.setOpaque(true);
            lbl.setBorder(BorderFactory.createEmptyBorder(5, 14, 5, 14));
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            if (status.equals("paid") || status.equals("processed")) {
                lbl.setBackground(new Color(0xC8E6C9));
                lbl.setForeground(new Color(0x2E7D32));
            } else {
                lbl.setBackground(new Color(0xFFECB3));
                lbl.setForeground(new Color(0xF57C00));
            }
            JPanel wrap = new JPanel(new GridBagLayout());
            wrap.setBackground(sel ? ROW_SEL : (row % 2 == 0 ? SURFACE : ROW_ALT));
            wrap.add(lbl);
            return wrap;
        });

        // Right-click menu
        JPopupMenu popupMenu = new JPopupMenu();
        JMenuItem changeStatusItem = new JMenuItem("Change Status");
        JMenuItem refreshItem = new JMenuItem("Refresh");
        changeStatusItem.addActionListener(e -> changePayrollStatus());
        refreshItem.addActionListener(e -> loadPayrollData());
        popupMenu.add(changeStatusItem);
        popupMenu.add(refreshItem);
        table.setComponentPopupMenu(popupMenu);

        scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER, 1));
        scrollPane.getViewport().setBackground(SURFACE);

        // ── Empty State Panel ─────────────────────────────────────────────────
        emptyStatePanel = new JPanel(new GridBagLayout());
        emptyStatePanel.setOpaque(false);
        emptyStatePanel.setBorder(null);

        JPanel emptyContent = new JPanel();
        emptyContent.setLayout(new BoxLayout(emptyContent, BoxLayout.Y_AXIS));
        emptyContent.setOpaque(false);

        JLabel emptyIcon = new JLabel("📭");
        emptyIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
        emptyIcon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel emptyTitle = new JLabel("No payroll data for this period");
        emptyTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        emptyTitle.setForeground(TEXT_PRI);
        emptyTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel emptySubA = new JLabel("There are no payroll records for");
        emptySubA.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        emptySubA.setForeground(TEXT_MUT);
        emptySubA.setAlignmentX(Component.CENTER_ALIGNMENT);

        emptyPeriodLabel = new JLabel("");
        emptyPeriodLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        emptyPeriodLabel.setForeground(ACCENT);
        emptyPeriodLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel emptyHint = new JLabel("Click \"Calculate All\" to generate payroll for this period.");
        emptyHint.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        emptyHint.setForeground(TEXT_MUT);
        emptyHint.setAlignmentX(Component.CENTER_ALIGNMENT);

        emptyContent.add(emptyIcon);
        emptyContent.add(Box.createVerticalStrut(12));
        emptyContent.add(emptyTitle);
        emptyContent.add(Box.createVerticalStrut(6));
        emptyContent.add(emptySubA);
        emptyContent.add(Box.createVerticalStrut(2));
        emptyContent.add(emptyPeriodLabel);
        emptyContent.add(Box.createVerticalStrut(12));
        emptyContent.add(emptyHint);

        emptyStatePanel.add(emptyContent);

        // ── Table wrapper (swaps between table and empty state) ───────────────
        CardLayout cardLayout = new CardLayout();
        tableWrapper = new JPanel(cardLayout);
        tableWrapper.setOpaque(false);
        tableWrapper.add(scrollPane, "table");
        tableWrapper.add(emptyStatePanel, "empty");

        // ── Stack everything ──────────────────────────────────────────────────
        JPanel aboveTable = new JPanel(new BorderLayout(0, 0));
        aboveTable.setOpaque(false);
        aboveTable.add(statsPanel, BorderLayout.NORTH);
        aboveTable.add(filterPanel, BorderLayout.SOUTH);

        JPanel contentPanel = new JPanel(new BorderLayout(0, 0));
        contentPanel.setOpaque(false);
        contentPanel.add(aboveTable, BorderLayout.NORTH);
        contentPanel.add(tableWrapper, BorderLayout.CENTER);

        add(contentPanel, BorderLayout.CENTER);
    }

    // ── Data Loading ──────────────────────────────────────────────────────────
    private void loadPayrollData() {
        model.setRowCount(0);

        double totalGross = 0, totalDeductions = 0, totalNet = 0;
        String searchText = searchField != null ? searchField.getText().trim() : "";
        String placeholder = "🔍 Search by employee name or ID...";
        
        // Don't search if it's just the placeholder text
        if (searchText.equals(placeholder) || searchText.isEmpty()) {
            searchText = "";
        }
        
        String department = departmentFilter != null
                ? (String) departmentFilter.getSelectedItem() : "All Departments";

        try {
            StringBuilder query = new StringBuilder(
                    "SELECT e.employee_id, CONCAT(e.first_name,' ',e.last_name) AS name, "
                    + "e.department, "
                    + "p.gross_pay, p.deductions, p.net_pay, p.status "
                    + "FROM employees e "
                    + "JOIN payroll p ON e.employee_id = p.employee_id "
                    + "  AND p.period_month = ? AND p.period_year = ? "
                    + "WHERE e.status = 'active'");

            java.util.ArrayList<Object> params = new java.util.ArrayList<>();
            params.add(currentMonth);
            params.add(currentYear);

            if (!searchText.isEmpty()) {
                query.append(" AND (CONCAT(e.first_name,' ',e.last_name) LIKE ? OR CAST(e.employee_id AS CHAR) LIKE ?)");
                params.add("%" + searchText + "%");
                params.add("%" + searchText + "%");
            }

            if (department != null && !department.equals("All Departments")) {
                query.append(" AND e.department = ?");
                params.add(department);
            }

            query.append(" ORDER BY e.employee_id");

            PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(query.toString());
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            ResultSet rs = ps.executeQuery();
            int count = 0;
            while (rs.next()) {
                double gross = rs.getDouble("gross_pay");
                double deductions = rs.getDouble("deductions");
                double net = rs.getDouble("net_pay");
                String status = rs.getString("status");

                totalGross += gross;
                totalDeductions += deductions;
                totalNet += net;

                model.addRow(new Object[]{
                    rs.getInt("employee_id"),
                    rs.getString("name"),
                    rs.getString("department"),
                    String.format("$%,.2f", gross),
                    String.format("$%,.2f", deductions),
                    String.format("$%,.2f", net),
                    status
                });
                count++;
            }
            rs.close();
            ps.close();

            totalGrossLabel.setText(String.format("$%,.0f", totalGross));
            totalDeductionsLabel.setText(String.format("$%,.0f", totalDeductions));
            totalNetLabel.setText(String.format("$%,.0f", totalNet));

            // Toggle empty state
            CardLayout cl = (CardLayout) tableWrapper.getLayout();
            if (count == 0) {
                cl.show(tableWrapper, "empty");
            } else {
                cl.show(tableWrapper, "table");
            }

            if (count == 0) {
                emptyPeriodLabel.setText(getMonthName(currentMonth) + " " + currentYear);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading payroll: " + e.getMessage());
        }
    }

    // ── Actions ───────────────────────────────────────────────────────────────
    private void calculateAllPayroll() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Calculate payroll for all active employees for "
                + getMonthName(currentMonth) + " " + currentYear + "?\n\n"
                + "This will:\n• Calculate base salary\n• Add overtime pay (if any)"
                + "\n• Apply 12% deductions\n• Create/update payroll records",
                "Calculate Payroll", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                try {
                    // Pull all active employees directly from DB (not just current table rows)
                    ResultSet empRs = DatabaseConnection.executeQuery(
                            "SELECT employee_id, salary FROM employees WHERE status = 'active'");
                    while (empRs.next()) {
                        int empId = empRs.getInt("employee_id");
                        double salary = empRs.getDouble("salary");
                        double overtime = getOvertimeHours(empId);
                        double otPay = (salary / 160) * overtime * 1.25;
                        double gross = salary + otPay;
                        double deductions = gross * 0.12;
                        double net = gross - deductions;

                        DatabaseConnection.executeUpdate(
                                "INSERT INTO payroll "
                                + "(employee_id,period_month,period_year,gross_pay,deductions,net_pay,status) "
                                + "VALUES (?,?,?,?,?,?,'pending') "
                                + "ON DUPLICATE KEY UPDATE gross_pay=VALUES(gross_pay), "
                                + "deductions=VALUES(deductions), net_pay=VALUES(net_pay), status='pending'",
                                empId, currentMonth, currentYear, gross, deductions, net);
                    }
                    empRs.close();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
                return null;
            }

            @Override
            protected void done() {
                JOptionPane.showMessageDialog(AdminPayroll.this,
                        "Payroll calculated for all active employees!\n\n"
                        + "• Base salary + overtime calculated\n"
                        + "• 12% deductions applied\n• Status set to Pending",
                        "Calculation Complete", JOptionPane.INFORMATION_MESSAGE);
                loadPayrollData();
            }
        };
        worker.execute();
    }

    private double getOvertimeHours(int empId) {
        try {
            ResultSet rs = DatabaseConnection.executeQuery(
                    "SELECT COALESCE(SUM(overtime),0) AS total FROM attendance "
                    + "WHERE employee_id=? AND MONTH(date)=? AND YEAR(date)=?",
                    empId, currentMonth, currentYear);
            if (rs.next()) {
                return rs.getDouble("total");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private void changePayrollStatus() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a payroll record first.",
                    "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String employeeName = (String) model.getValueAt(row, 1);
        String currentStatus = (String) model.getValueAt(row, 6);
        String[] displayOptions = {"Pending", "Processed", "Paid"};

        String newStatus = (String) JOptionPane.showInputDialog(this,
                "Employee: " + employeeName + "\nCurrent Status: " + formatStatus(currentStatus)
                + "\n\nSelect new status:",
                "Change Payroll Status", JOptionPane.QUESTION_MESSAGE,
                null, displayOptions, displayOptions[0]);

        if (newStatus != null) {
            String dbStatus = newStatus.toLowerCase();
            if (!dbStatus.equals(currentStatus)) {
                try {
                    DatabaseConnection.executeUpdate(
                            "UPDATE payroll SET status=?, processed_date=CURDATE() "
                            + "WHERE employee_id=? AND period_month=? AND period_year=?",
                            dbStatus, (int) model.getValueAt(row, 0), currentMonth, currentYear);
                    JOptionPane.showMessageDialog(this,
                            "Status changed to " + newStatus + " for " + employeeName,
                            "Status Updated", JOptionPane.INFORMATION_MESSAGE);
                    loadPayrollData();
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    private void processAllPending() {
        int pendingCount = 0;
        for (int i = 0; i < model.getRowCount(); i++) {
            if ("pending".equals(model.getValueAt(i, 6))) {
                pendingCount++;
            }
        }

        if (pendingCount == 0) {
            JOptionPane.showMessageDialog(this,
                    "No pending payroll records found for this period.",
                    "No Records", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Process all pending payroll records for "
                + getMonthName(currentMonth) + " " + currentYear + "?\n\n"
                + "Records to process: " + pendingCount
                + "\n\nThis will change status from 'Pending' to 'Processed'.",
                "Process Payroll", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                int updated = DatabaseConnection.executeUpdate(
                        "UPDATE payroll SET status='processed', processed_date=CURDATE() "
                        + "WHERE period_month=? AND period_year=? AND status='pending'",
                        currentMonth, currentYear);
                JOptionPane.showMessageDialog(this,
                        updated + " payroll record(s) processed!\nStatus: Pending → Processed.",
                        "Processing Complete", JOptionPane.INFORMATION_MESSAGE);
                loadPayrollData();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private String getMonthName(int month) {
        String[] months = {"January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"};
        return months[month - 1];
    }

    private String formatStatus(String status) {
        if (status == null) {
            return "Pending";
        }
        return switch (status.toLowerCase()) {
            case "pending" ->
                "Pending";
            case "processed" ->
                "Processed";
            case "paid" ->
                "Paid";
            default ->
                status;
        };
    }

    private void styleComboBox(JComboBox<String> combo, int width) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        combo.setPreferredSize(new Dimension(width, 32));
        combo.setBackground(SURFACE);
        combo.setBorder(BorderFactory.createLineBorder(BORDER, 1));
    }

    private JButton createButton(String text, Color bgColor) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(Color.WHITE);
        btn.setBackground(bgColor);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        return btn;
    }

    private JPanel createStatCard(String title, JLabel valueLabel, Color accent, String icon) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(15, 20, 15, 20)));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        titleLbl.setForeground(TEXT_MUT);
        top.add(titleLbl, BorderLayout.WEST);

        JLabel iconLbl = new JLabel(icon);
        iconLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
        top.add(iconLbl, BorderLayout.EAST);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        valueLabel.setForeground(accent);
        valueLabel.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        card.add(top, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    // ── Excel Export ──────────────────────────────────────────────────────────
    private void exportToExcel() {
        try {
            JFileChooser fc = new JFileChooser();
            fc.setDialogTitle("Save Payroll Export");
            fc.setSelectedFile(new java.io.File(
                    "Payroll_" + getMonthName(currentMonth) + "_" + currentYear + ".xlsx"));

            if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }

            String filePath = fc.getSelectedFile().getAbsolutePath();
            if (!filePath.endsWith(".xlsx")) {
                filePath += ".xlsx";
            }

            Workbook workbook = new XSSFWorkbook();
            Sheet sheet = workbook.createSheet("Payroll - " + getMonthName(currentMonth) + " " + currentYear);

            CellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font hf = workbook.createFont();
            hf.setBold(true);
            hf.setFontHeightInPoints((short) 11);
            headerStyle.setFont(hf);
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);

            CellStyle currencyStyle = workbook.createCellStyle();
            currencyStyle.setDataFormat(workbook.createDataFormat().getFormat("$#,##0.00"));
            currencyStyle.setBorderBottom(BorderStyle.THIN);
            currencyStyle.setBorderTop(BorderStyle.THIN);
            currencyStyle.setBorderLeft(BorderStyle.THIN);
            currencyStyle.setBorderRight(BorderStyle.THIN);
            currencyStyle.setAlignment(HorizontalAlignment.RIGHT);

            Row headerRow = sheet.createRow(0);
            String[] columns = {"Employee ID", "Employee Name", "Department", "Gross Pay", "Deductions", "Net Pay", "Status"};
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            for (int i = 0; i < model.getRowCount(); i++) {
                Row row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(((Number) model.getValueAt(i, 0)).intValue());
                row.createCell(1).setCellValue((String) model.getValueAt(i, 1));
                row.createCell(2).setCellValue((String) model.getValueAt(i, 2));

                double gross = Double.parseDouble(model.getValueAt(i, 3).toString().replace("$", "").replace(",", ""));
                double deductions = Double.parseDouble(model.getValueAt(i, 4).toString().replace("$", "").replace(",", "").replace("-", ""));
                double net = Double.parseDouble(model.getValueAt(i, 5).toString().replace("$", "").replace(",", ""));

                Cell gc = row.createCell(3);
                gc.setCellValue(gross);
                gc.setCellStyle(currencyStyle);
                Cell dc = row.createCell(4);
                dc.setCellValue(deductions);
                dc.setCellStyle(currencyStyle);
                Cell nc = row.createCell(5);
                nc.setCellValue(net);
                nc.setCellStyle(currencyStyle);
                row.createCell(6).setCellValue((String) model.getValueAt(i, 6));
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            try (FileOutputStream out = new FileOutputStream(filePath)) {
                workbook.write(out);
            }
            workbook.close();

            JOptionPane.showMessageDialog(this,
                    "Payroll exported successfully!\nSaved to:\n" + filePath,
                    "Export Complete", JOptionPane.INFORMATION_MESSAGE);

        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error exporting: " + ex.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}