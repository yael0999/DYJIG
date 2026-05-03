package cc103.payrollsystem;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class AdminEmployees extends JPanel {

    private DefaultTableModel model;
    private JTable table;
    private JTextField searchField;
    private JComboBox<String> departmentFilter;
    private JComboBox<String> statusFilter;
    private JComboBox<String> shiftFilter;
    private JLabel resultCountLabel;
    private Timer searchTimer;

    private static final String[] COLS
            = {"ID", "Employee", "Department", "Position", "Email", "Phone", "Shift", "Status"};

    // ── Palette ───────────────────────────────────────────────────────────────
    static final Color BG = new Color(0xF0F2F8);
    static final Color SURFACE = Color.WHITE;
    static final Color SURFACE2 = new Color(0xF8F9FD);
    static final Color BORDER = new Color(0xE0E4EF);
    static final Color BORDER_FOCUS = new Color(0x6366F1);
    static final Color TEXT_PRI = new Color(0x0D0F1A);
    static final Color TEXT_SEC = new Color(0x4B5068);
    static final Color TEXT_MUT = new Color(0x9299B0);
    static final Color ACCENT = new Color(0x4F46E5);
    static final Color ACCENT_DARK = new Color(0x3730A3);
    static final Color ACCENT_HOVER = new Color(0x4338CA);
    static final Color ACCENT_SOFT = new Color(0xEEF2FF);
    static final Color ACCENT_TEXT = new Color(0x3730A3);
    static final Color ROW_ALT = new Color(0xFAFBFF);
    static final Color ROW_SEL = new Color(0xEEF2FF);
    static final Color HDR_BG = new Color(0xF4F6FB);

    // Status colors
    static final Color ST_ACTIVE_BG = new Color(0xD1FAE5);
    static final Color ST_ACTIVE_FG = new Color(0x065F46);
    static final Color ST_LEAVE_BG = new Color(0xFEF3C7);
    static final Color ST_LEAVE_FG = new Color(0x92400E);
    static final Color ST_INACT_BG = new Color(0xFEE2E2);
    static final Color ST_INACT_FG = new Color(0x991B1B);

    // Shift colors
    static final Color SH_MORN_BG = new Color(0xFFF7ED);
    static final Color SH_MORN_FG = new Color(0xC2410C);
    static final Color SH_AFT_BG = new Color(0xEFF6FF);
    static final Color SH_AFT_FG = new Color(0x1D4ED8);
    static final Color SH_MID_BG = new Color(0xF0FDF4);
    static final Color SH_MID_FG = new Color(0x15803D);
    static final Color SH_EVE_BG = new Color(0xF5F3FF);
    static final Color SH_EVE_FG = new Color(0x6D28D9);

    // Fonts
    static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 24);
    static final Font FONT_SUB = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font FONT_LABEL = new Font("Segoe UI", Font.BOLD, 11);
    static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font FONT_BTN = new Font("Segoe UI", Font.BOLD, 13);
    static final Font FONT_TH = new Font("Segoe UI", Font.BOLD, 11);
    static final Font FONT_BADGE = new Font("Segoe UI", Font.BOLD, 11);
    static final Font FONT_COUNT = new Font("Segoe UI", Font.PLAIN, 12);

    // Shift options
    private static final String[] SHIFT_VALUES = {"morning", "afternoon", "mid_shift", "evening"};
    private static final String[] SHIFT_DISPLAY = {"☀️ Morning", "🌤 Afternoon", "🌿 Mid-Shift", "🌙 Evening"};

    public AdminEmployees() {
        setLayout(new BorderLayout());
        setBackground(BG);
        setBorder(BorderFactory.createEmptyBorder(32, 32, 32, 32));
        build();
        loadEmployeesFromDatabase();
    }

    // ── Build ─────────────────────────────────────────────────────────────────
    private void build() {
        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 24, 0));

        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);

        JLabel title = new JLabel("Employees");
        title.setFont(FONT_TITLE);
        title.setForeground(TEXT_PRI);

        JLabel sub = new JLabel("Manage all employees in your organization");
        sub.setFont(FONT_SUB);
        sub.setForeground(TEXT_SEC);

        titles.add(title);
        titles.add(Box.createVerticalStrut(4));
        titles.add(sub);
        p.add(titles, BorderLayout.WEST);

        JButton addBtn = primaryButton("＋  Add Employee", e -> openAddDialog());
        p.add(addBtn, BorderLayout.EAST);
        return p;
    }

    private JPanel buildCenter() {
        JPanel centerPanel = new JPanel(new BorderLayout(0, 12));
        centerPanel.setOpaque(false);

        // ── Filter card ───────────────────────────────────────────────────────
        JPanel filterCard = new JPanel();
        filterCard.setLayout(new BoxLayout(filterCard, BoxLayout.Y_AXIS));
        filterCard.setBackground(SURFACE);
        filterCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(16, 16, 12, 16)));

        // Search row
        JPanel searchRow = new JPanel(new BorderLayout(8, 0));
        searchRow.setOpaque(false);
        searchRow.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        JPanel searchWrap = new JPanel(new BorderLayout());
        searchWrap.setBackground(SURFACE2);
        searchWrap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(0, 0, 0, 0)));

        JLabel searchIcon = new JLabel("  🔍  Search");
        searchIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
        searchIcon.setBackground(SURFACE2);
        searchIcon.setOpaque(true);

        searchField = new JTextField();
        searchField.setFont(FONT_BODY);
        searchField.setForeground(TEXT_PRI);
        searchField.setBackground(SURFACE);
        searchField.setBorder(BorderFactory.createEmptyBorder(10, 4, 10, 10));
        searchField.putClientProperty("JTextField.placeholderText",
                "Search by ID, name, email, position or phone…");

        searchTimer = new Timer(300, e -> filterEmployees());
        searchTimer.setRepeats(false);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                searchTimer.restart();
            }

            public void removeUpdate(DocumentEvent e) {
                searchTimer.restart();
            }

            public void changedUpdate(DocumentEvent e) {
                searchTimer.restart();
            }
        });

        searchWrap.add(searchIcon, BorderLayout.WEST);
        searchWrap.add(searchField, BorderLayout.CENTER);

        JButton clearBtn = new JButton(" Clear Search");
        clearBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));

        Color RED = new Color(0xE53935);
        Color RED_HOVER = new Color(0xC62828);

        clearBtn.setForeground(Color.WHITE);
        clearBtn.setBackground(RED);

        clearBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(RED_HOVER, 1),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        clearBtn.setFocusPainted(false);
        clearBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        clearBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                clearBtn.setBackground(RED_HOVER);
            }

            public void mouseExited(java.awt.event.MouseEvent evt) {
                clearBtn.setBackground(RED);
            }
        });

        clearBtn.addActionListener(e -> {
            searchField.setText("");
            filterEmployees();
        });

        searchRow.add(searchWrap, BorderLayout.CENTER);
        searchRow.add(clearBtn, BorderLayout.EAST);
        filterCard.add(searchRow);

        // Filter chips row
        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterRow.setOpaque(false);

        filterRow.add(filterLabel("Department"));
        String[] departments = {"All Departments", "Engineering", "Design", "Marketing",
            "Finance", "HR", "Operations", "IT", "Sales"};
        departmentFilter = styledCombo(departments, 155);
        departmentFilter.addActionListener(e -> filterEmployees());
        filterRow.add(departmentFilter);

        filterRow.add(filterLabel("Status"));
        statusFilter = styledCombo(new String[]{"All Status", "Active", "On Leave", "Inactive"}, 120);
        statusFilter.addActionListener(e -> filterEmployees());
        filterRow.add(statusFilter);

        filterRow.add(filterLabel("Shift"));
        shiftFilter = styledCombo(new String[]{"All Shifts", "Morning", "Afternoon", "Mid-Shift", "Evening"}, 130);
        shiftFilter.addActionListener(e -> filterEmployees());
        filterRow.add(shiftFilter);

        // Separator
        filterRow.add(Box.createHorizontalStrut(8));
        JSeparator sep = new JSeparator(JSeparator.VERTICAL);
        sep.setPreferredSize(new Dimension(1, 24));
        sep.setForeground(BORDER);
        filterRow.add(sep);
        filterRow.add(Box.createHorizontalStrut(8));

        resultCountLabel = new JLabel("Loading…");
        resultCountLabel.setFont(FONT_COUNT);
        resultCountLabel.setForeground(TEXT_MUT);
        filterRow.add(resultCountLabel);

        filterRow.add(Box.createHorizontalStrut(8));
        JButton resetBtn = ghostButton("↺  Reset", e -> resetFilters());
        filterRow.add(resetBtn);

        filterCard.add(filterRow);
        centerPanel.add(filterCard, BorderLayout.NORTH);

        // ── Action toolbar ────────────────────────────────────────────────────
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionPanel.setOpaque(false);
        actionPanel.setBorder(BorderFactory.createEmptyBorder(4, 0, 8, 0));

        actionPanel.add(outlineButton("⟳  Refresh", e -> loadEmployeesFromDatabase()));
        actionPanel.add(outlineButton("✏️  Edit", e -> onEdit()));
        actionPanel.add(outlineButton("🔄  Change Status", e -> onStatus()));
        actionPanel.add(dangerButton("🗑️  Delete", e -> onDelete()));

        centerPanel.add(actionPanel, BorderLayout.NORTH);

        // ── Table ─────────────────────────────────────────────────────────────
        model = new DefaultTableModel(COLS, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        table = new JTable(model);
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRI);
        table.setBackground(SURFACE);
        table.setRowHeight(48);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER);
        table.setSelectionBackground(ROW_SEL);
        table.setSelectionForeground(TEXT_PRI);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);

        // Context menu
        JPopupMenu popup = new JPopupMenu();
        JMenuItem editItem = new JMenuItem("✏️  Edit Employee");
        JMenuItem statusItem = new JMenuItem("🔄  Change Status");
        JMenuItem deleteItem = new JMenuItem("🗑️  Delete Employee");
        editItem.addActionListener(e -> onEdit());
        statusItem.addActionListener(e -> onStatus());
        deleteItem.addActionListener(e -> onDelete());
        popup.add(editItem);
        popup.add(statusItem);
        popup.addSeparator();
        popup.add(deleteItem);
        table.setComponentPopupMenu(popup);
        table.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0) {
                    table.setRowSelectionInterval(row, row);
                }
            }
        });

        // Header styling
        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_TH);
        header.setForeground(TEXT_MUT);
        header.setBackground(HDR_BG);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, BORDER));
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 44));

        // Column widths
        int[] widths = {60, 180, 120, 150, 200, 120, 110, 100};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        // ID — centered
        DefaultTableCellRenderer centerR = new DefaultTableCellRenderer();
        centerR.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(centerR);

        // Employee name — left padded
        DefaultTableCellRenderer leftR = new DefaultTableCellRenderer();
        leftR.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 0));
        table.getColumnModel().getColumn(1).setCellRenderer(leftR);

        // Phone — centered
        table.getColumnModel().getColumn(5).setCellRenderer(centerR);

        // Department badge
        table.getColumn("Department").setCellRenderer((t, val, sel, foc, row, col) -> {
            JLabel lbl = new RoundLabel(val == null ? "" : val.toString(), 8);
            lbl.setFont(FONT_BADGE);
            lbl.setBackground(ACCENT_SOFT);
            lbl.setForeground(ACCENT_TEXT);
            lbl.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            JPanel wrap = centeredWrap(lbl, sel, row);
            return wrap;
        });

        // Shift badge
        table.getColumn("Shift").setCellRenderer((t, val, sel, foc, row, col) -> {
            String s = val == null ? "" : val.toString();
            JLabel lbl = new RoundLabel(formatShiftDisplay(s), 999);
            lbl.setFont(FONT_BADGE);
            lbl.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            applyShiftColors(lbl, s);
            return centeredWrap(lbl, sel, row);
        });

        // Status badge
        table.getColumn("Status").setCellRenderer((t, val, sel, foc, row, col) -> {
            String s = val == null ? "" : val.toString();
            JLabel lbl = new RoundLabel(formatStatus(s), 999);
            lbl.setFont(FONT_BADGE);
            lbl.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            if (s.equalsIgnoreCase("active")) {
                lbl.setBackground(ST_ACTIVE_BG);
                lbl.setForeground(ST_ACTIVE_FG);
            } else if (s.equalsIgnoreCase("on_leave")) {
                lbl.setBackground(ST_LEAVE_BG);
                lbl.setForeground(ST_LEAVE_FG);
            } else {
                lbl.setBackground(ST_INACT_BG);
                lbl.setForeground(ST_INACT_FG);
            }
            return centeredWrap(lbl, sel, row);
        });

        // Alternating row renderer for plain text columns
        DefaultTableCellRenderer altR = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                setBackground(sel ? ROW_SEL : (row % 2 == 0 ? SURFACE : ROW_ALT));
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return this;
            }
        };
        table.getColumnModel().getColumn(3).setCellRenderer(altR);
        table.getColumnModel().getColumn(4).setCellRenderer(altR);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER, 1));
        scroll.getViewport().setBackground(SURFACE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        centerPanel.add(scroll, BorderLayout.CENTER);
        return centerPanel;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private JPanel centeredWrap(JLabel lbl, boolean sel, int row) {
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setBackground(sel ? ROW_SEL : (row % 2 == 0 ? SURFACE : ROW_ALT));
        wrap.add(lbl);
        return wrap;
    }

    private void applyShiftColors(JLabel lbl, String shift) {
        switch (shift.toLowerCase()) {
            case "morning" -> {
                lbl.setBackground(SH_MORN_BG);
                lbl.setForeground(SH_MORN_FG);
            }
            case "afternoon" -> {
                lbl.setBackground(SH_AFT_BG);
                lbl.setForeground(SH_AFT_FG);
            }
            case "mid_shift" -> {
                lbl.setBackground(SH_MID_BG);
                lbl.setForeground(SH_MID_FG);
            }
            case "evening" -> {
                lbl.setBackground(SH_EVE_BG);
                lbl.setForeground(SH_EVE_FG);
            }
            default -> {
                lbl.setBackground(new Color(0xF3F4F6));
                lbl.setForeground(TEXT_SEC);
            }
        }
    }

    private String formatShiftDisplay(String s) {
        if (s == null) {
            return "";
        }
        return switch (s.toLowerCase()) {
            case "morning" ->
                "☀️ Morning";
            case "afternoon" ->
                "🌤 Afternoon";
            case "mid_shift" ->
                "🌿 Mid-Shift";
            case "evening" ->
                "🌙 Evening";
            default ->
                s;
        };
    }

    private void resetFilters() {
        ActionListener deptL = departmentFilter.getActionListeners()[0];
        ActionListener statusL = statusFilter.getActionListeners()[0];
        ActionListener shiftL = shiftFilter.getActionListeners()[0];

        departmentFilter.removeActionListener(deptL);
        statusFilter.removeActionListener(statusL);
        shiftFilter.removeActionListener(shiftL);

        searchField.setText("");
        departmentFilter.setSelectedIndex(0);
        statusFilter.setSelectedIndex(0);
        shiftFilter.setSelectedIndex(0);

        departmentFilter.addActionListener(deptL);
        statusFilter.addActionListener(statusL);
        shiftFilter.addActionListener(shiftL);

        filterEmployees();
    }

    private JLabel filterLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lbl.setForeground(TEXT_SEC);
        return lbl;
    }

    private JComboBox<String> styledCombo(String[] items, int width) {
        JComboBox<String> c = new JComboBox<>(items);
        c.setFont(FONT_BODY);
        c.setPreferredSize(new Dimension(width, 34));
        c.setBackground(SURFACE);
        c.setBorder(BorderFactory.createLineBorder(BORDER, 1));
        return c;
    }

    private void filterEmployees() {
        model.setRowCount(0);

        String searchText = searchField.getText().trim();
        String department = (String) departmentFilter.getSelectedItem();
        String status = (String) statusFilter.getSelectedItem();
        String shift = (String) shiftFilter.getSelectedItem();

        SwingWorker<Void, Object[]> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                StringBuilder q = new StringBuilder(
                        "SELECT employee_id, CONCAT(first_name,' ',last_name) AS name, "
                        + "department, position, email, phone, time_shift, status "
                        + "FROM employees WHERE 1=1");

                java.util.ArrayList<Object> params = new java.util.ArrayList<>();

                if (!searchText.isEmpty()) {
                    String sp = "%" + searchText + "%";
                    q.append(" AND (CAST(employee_id AS CHAR) LIKE ?");
                    params.add(sp);
                    q.append(" OR LOWER(first_name) LIKE ?");
                    params.add(sp.toLowerCase());
                    q.append(" OR LOWER(last_name) LIKE ?");
                    params.add(sp.toLowerCase());
                    q.append(" OR LOWER(CONCAT(first_name,' ',last_name)) LIKE ?");
                    params.add(sp.toLowerCase());
                    q.append(" OR LOWER(email) LIKE ?");
                    params.add(sp.toLowerCase());
                    q.append(" OR LOWER(position) LIKE ?");
                    params.add(sp.toLowerCase());
                    q.append(" OR phone LIKE ?)");
                    params.add(sp);
                }

                if (department != null && !department.equals("All Departments")) {
                    q.append(" AND department = ?");
                    params.add(department);
                }
                if (status != null && !status.equals("All Status")) {
                    q.append(" AND status = ?");
                    params.add(status.toLowerCase().replace(" ", "_"));
                }
                if (shift != null && !shift.equals("All Shifts")) {
                    q.append(" AND time_shift = ?");
                    params.add(shift.toLowerCase().replace("-", "_").replace(" ", "_"));
                }

                q.append(" ORDER BY employee_id");

                try {
                    PreparedStatement ps = DatabaseConnection.getConnection()
                            .prepareStatement(q.toString());
                    for (int i = 0; i < params.size(); i++) {
                        ps.setObject(i + 1, params.get(i));
                    }

                    ResultSet rs = ps.executeQuery();
                    int count = 0;
                    while (rs.next()) {
                        publish(new Object[]{
                            rs.getInt("employee_id"),
                            rs.getString("name"),
                            rs.getString("department"),
                            rs.getString("position"),
                            rs.getString("email"),
                            rs.getString("phone"),
                            rs.getString("time_shift"),
                            rs.getString("status")
                        });
                        count++;
                    }
                    rs.close();
                    ps.close();

                    final int finalCount = count;
                    SwingUtilities.invokeLater(() -> {
                        resultCountLabel.setText("Showing " + finalCount
                                + " employee" + (finalCount != 1 ? "s" : ""));
                        resultCountLabel.setForeground(finalCount == 0 ? new Color(0xDC2626) : TEXT_MUT);
                    });
                } catch (SQLException ex) {
                    ex.printStackTrace();
                    SwingUtilities.invokeLater(()
                            -> JOptionPane.showMessageDialog(AdminEmployees.this, "Error filtering: " + ex.getMessage()));
                }
                return null;
            }

            @Override
            protected void process(java.util.List<Object[]> chunks) {
                for (Object[] row : chunks) {
                    model.addRow(row);
                }
            }
        };
        worker.execute();
    }

    private void loadEmployeesFromDatabase() {
        resetFilters();
    }

    // ── CRUD ──────────────────────────────────────────────────────────────────
    private void onEdit() {
        int r = table.getSelectedRow();
        if (r < 0) {
            toast("Select an employee first.");
            return;
        }
        openEditDialog(r);
    }

    private void onStatus() {
        int r = table.getSelectedRow();
        if (r < 0) {
            toast("Select an employee first.");
            return;
        }
        changeStatus(r);
    }

    private void onDelete() {
        int r = table.getSelectedRow();
        if (r < 0) {
            toast("Select an employee first.");
            return;
        }
        deleteEmployee(r);
    }

    private void openAddDialog() {
        JTextField firstName = field(""), lastName = field(""),
                email = field(""), phone = field(""),
                position = field(""), salary = field(""),
                hireDate = field(java.time.LocalDate.now().toString());
        JComboBox<String> deptCombo = deptCombo();
        JComboBox<String> shiftCombo = shiftCombo();

        JPanel form = dialogForm(
                new String[]{"First Name", "Last Name", "Email", "Phone", "Department", "Position", "Time Shift", "Salary", "Hire Date (YYYY-MM-DD)"},
                new JComponent[]{firstName, lastName, email, phone, deptCombo, position, shiftCombo, salary, hireDate}
        );

        if (showDialog(form, "Add New Employee")) {
            try {
                ResultSet chk = DatabaseConnection.executeQuery(
                        "SELECT COUNT(*) FROM employees WHERE email = ?", email.getText());
                chk.next();
                if (chk.getInt(1) > 0) {
                    JOptionPane.showMessageDialog(this, "Email already exists!");
                    return;
                }
                chk.close();

                String selectedShift = SHIFT_VALUES[shiftCombo.getSelectedIndex()];

                PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(
                        "INSERT INTO employees "
                        + "(employee_code,first_name,last_name,email,phone,department,position,time_shift,salary,hire_date,status) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,'active')", Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, "DYJIG-TEMP");
                ps.setString(2, firstName.getText());
                ps.setString(3, lastName.getText());
                ps.setString(4, email.getText());
                ps.setString(5, phone.getText());
                ps.setString(6, (String) deptCombo.getSelectedItem());
                ps.setString(7, position.getText());
                ps.setString(8, selectedShift);
                ps.setDouble(9, Double.parseDouble(salary.getText()));
                ps.setString(10, hireDate.getText());
                ps.executeUpdate();

                ResultSet keys = ps.getGeneratedKeys();
                int empId = keys.next() ? keys.getInt(1) : -1;

                if (empId > 0) {
                    String empCode = "DYJIG-" + (1000 + empId);
                    DatabaseConnection.executeUpdate(
                            "UPDATE employees SET employee_code = ? WHERE employee_id = ?", empCode, empId);

                    PreparedStatement up = DatabaseConnection.getConnection().prepareStatement(
                            "INSERT INTO users (email,password,role,employee_id,employee_code) VALUES (?,'emp123','employee',?,?)");
                    up.setString(1, email.getText());
                    up.setInt(2, empId);
                    up.setString(3, empCode);
                    up.executeUpdate();

                    ActivityLogger.log(empId, "EMPLOYEE_ADDED",
                            "New employee " + firstName.getText() + " " + lastName.getText() + " was added");
                }

                JOptionPane.showMessageDialog(this,
                        "Employee added successfully!\nEmployee ID: DYJIG-" + (1000 + empId)
                        + "\nDefault password: emp123");
                loadEmployeesFromDatabase();

            } catch (SQLException | NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
            }
        }
    }

    private void openEditDialog(int row) {
        int empId = (int) model.getValueAt(row, 0);
        try {
            ResultSet rs = DatabaseConnection.executeQuery(
                    "SELECT * FROM employees WHERE employee_id = ?", empId);
            if (!rs.next()) {
                return;
            }

            JTextField firstName = field(rs.getString("first_name"));
            JTextField lastName = field(rs.getString("last_name"));
            JTextField email = field(rs.getString("email"));
            JTextField phone = field(rs.getString("phone"));
            JComboBox<String> deptCombo = deptCombo();
            deptCombo.setSelectedItem(rs.getString("department"));
            JTextField position = field(rs.getString("position"));
            JTextField salary = field(String.valueOf(rs.getDouble("salary")));

            // Pre-select the current shift
            JComboBox<String> shiftCombo = shiftCombo();
            String currentShift = rs.getString("time_shift");
            for (int i = 0; i < SHIFT_VALUES.length; i++) {
                if (SHIFT_VALUES[i].equals(currentShift)) {
                    shiftCombo.setSelectedIndex(i);
                    break;
                }
            }
            rs.close();

            JPanel form = dialogForm(
                    new String[]{"First Name", "Last Name", "Email", "Phone", "Department", "Position", "Time Shift", "Salary"},
                    new JComponent[]{firstName, lastName, email, phone, deptCombo, position, shiftCombo, salary}
            );

            if (showDialog(form, "Edit Employee")) {
                String selectedShift = SHIFT_VALUES[shiftCombo.getSelectedIndex()];
                PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(
                        "UPDATE employees SET first_name=?,last_name=?,email=?,phone=?,"
                        + "department=?,position=?,time_shift=?,salary=? WHERE employee_id=?");
                ps.setString(1, firstName.getText());
                ps.setString(2, lastName.getText());
                ps.setString(3, email.getText());
                ps.setString(4, phone.getText());
                ps.setString(5, (String) deptCombo.getSelectedItem());
                ps.setString(6, position.getText());
                ps.setString(7, selectedShift);
                ps.setDouble(8, Double.parseDouble(salary.getText()));
                ps.setInt(9, empId);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Employee updated successfully!");
                loadEmployeesFromDatabase();
            }
        } catch (SQLException | NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private void changeStatus(int row) {
        int empId = (int) model.getValueAt(row, 0);
        String current = (String) model.getValueAt(row, 7);
        String[] options = {"active", "on_leave", "inactive"};
        String chosen = (String) JOptionPane.showInputDialog(this,
                "Select new status for employee:", "Change Status",
                JOptionPane.PLAIN_MESSAGE, null, options, current);
        if (chosen != null && !chosen.equals(current)) {
            try {
                DatabaseConnection.executeUpdate(
                        "UPDATE employees SET status=? WHERE employee_id=?", chosen, empId);
                loadEmployeesFromDatabase();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
            }
        }
    }

    private void deleteEmployee(int row) {
        int empId = (int) model.getValueAt(row, 0);
        String name = (String) model.getValueAt(row, 1);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete " + name + "?\n\nThis will also remove their:\n"
                + "• User account\n• Attendance records\n• Payroll records\n"
                + "• Leave requests\n• Time logs\n\nThis action cannot be undone!",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                DatabaseConnection.executeUpdate("DELETE FROM payroll        WHERE employee_id=?", empId);
                DatabaseConnection.executeUpdate("DELETE FROM attendance     WHERE employee_id=?", empId);
                DatabaseConnection.executeUpdate("DELETE FROM leave_requests WHERE employee_id=?", empId);
                DatabaseConnection.executeUpdate("DELETE FROM time_logs      WHERE employee_id=?", empId);
                DatabaseConnection.executeUpdate("DELETE FROM users          WHERE employee_id=?", empId);
                DatabaseConnection.executeUpdate("DELETE FROM employees      WHERE employee_id=?", empId);
                JOptionPane.showMessageDialog(this, "Employee deleted successfully!");
                loadEmployeesFromDatabase();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
            }
        }
    }

    // ── Form helpers ──────────────────────────────────────────────────────────
    private JPanel dialogForm(String[] labels, JComponent[] inputs) {
        JPanel p = new JPanel(new GridLayout(labels.length, 2, 10, 12));
        p.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        p.setBackground(SURFACE);
        for (int i = 0; i < labels.length; i++) {
            JLabel lbl = new JLabel(labels[i] + ":");
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lbl.setForeground(TEXT_SEC);
            p.add(lbl);
            p.add(inputs[i]);
        }
        return p;
    }

    private boolean showDialog(JPanel form, String title) {
        return JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    private JTextField field(String val) {
        JTextField f = new JTextField(val);
        f.setFont(FONT_BODY);
        f.setForeground(TEXT_PRI);
        f.setBackground(SURFACE);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        f.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER_FOCUS, 2),
                        BorderFactory.createEmptyBorder(7, 9, 7, 9)));
            }

            public void focusLost(FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER, 1),
                        BorderFactory.createEmptyBorder(8, 10, 8, 10)));
            }
        });
        return f;
    }

    private JComboBox<String> deptCombo() {
        JComboBox<String> c = new JComboBox<>(new String[]{
            "Engineering", "Design", "Marketing", "Finance", "HR", "Operations", "IT", "Sales"});
        c.setFont(FONT_BODY);
        c.setBackground(SURFACE);
        return c;
    }

    /**
     * Shift combo that shows emoji labels but maps to DB values via
     * SHIFT_VALUES[]
     */
    private JComboBox<String> shiftCombo() {
        JComboBox<String> c = new JComboBox<>(SHIFT_DISPLAY);
        c.setFont(FONT_BODY);
        c.setBackground(SURFACE);
        return c;
    }

    // ── Button factories ──────────────────────────────────────────────────────
    private JButton primaryButton(String text, ActionListener al) {
        JButton b = new JButton(text);
        b.setFont(FONT_BTN);
        b.setForeground(Color.WHITE);
        b.setBackground(ACCENT);
        b.setBorder(BorderFactory.createEmptyBorder(11, 22, 11, 22));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        b.addActionListener(al);
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                b.setBackground(ACCENT_HOVER);
            }

            public void mouseExited(MouseEvent e) {
                b.setBackground(ACCENT);
            }
        });
        return b;
    }

    private JButton outlineButton(String text, ActionListener al) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        b.setForeground(TEXT_SEC);
        b.setBackground(SURFACE);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        b.addActionListener(al);
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                b.setBackground(BG);
            }

            public void mouseExited(MouseEvent e) {
                b.setBackground(SURFACE);
            }
        });
        return b;
    }

    private JButton ghostButton(String text, ActionListener al) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        b.setForeground(ACCENT);
        b.setBackground(ACCENT_SOFT);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xC7D2FE), 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        b.addActionListener(al);
        return b;
    }

    private JButton dangerButton(String text, ActionListener al) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        b.setForeground(new Color(0x991B1B));
        b.setBackground(new Color(0xFEF2F2));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xFECACA), 1),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        b.addActionListener(al);
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                b.setBackground(new Color(0xFEE2E2));
            }

            public void mouseExited(MouseEvent e) {
                b.setBackground(new Color(0xFEF2F2));
            }
        });
        return b;
    }

    // ── Misc ──────────────────────────────────────────────────────────────────
    private String formatStatus(String s) {
        if (s == null) {
            return "";
        }
        return switch (s.toLowerCase()) {
            case "active" ->
                "● Active";
            case "on_leave" ->
                "◐ On Leave";
            case "inactive" ->
                "○ Inactive";
            default ->
                s;
        };
    }

    private void toast(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Notice", JOptionPane.INFORMATION_MESSAGE);
    }

    // ── RoundLabel ────────────────────────────────────────────────────────────
    static class RoundLabel extends JLabel {

        private final int arc;

        RoundLabel(String text, int arc) {
            super(text);
            this.arc = arc;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
