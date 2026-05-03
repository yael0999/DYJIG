package cc103.payrollsystem;

import static cc103.payrollsystem.AdminEmployees.BORDER;
import static cc103.payrollsystem.AdminEmployees.SURFACE2;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class AdminAttendance extends JPanel {

    private DefaultTableModel model;
    private JTable table;
    private JTextField searchField;
    private JComboBox<String> statusFilter;
    private JComboBox<String> monthFilter;
    private JLabel resultCountLabel;
    private Timer searchTimer;

    private static final String[] COLS
            = {"Employee", "Date", "Time In", "Time Out", "Hours", "OT", "Status"};

    // ── Design tokens ─────────────────────────────────────────────────────
    static final Color BG = new Color(0xF4F5F7);
    static final Color SURFACE = Color.WHITE;
    static final Color BORDER = new Color(0xE2E5EC);
    static final Color TEXT_PRI = new Color(0x0F1117);
    static final Color TEXT_SEC = new Color(0x5C6370);
    static final Color TEXT_MUT = new Color(0x9CA3AF);
    static final Color ACCENT = new Color(0x4F46E5);
    static final Color ACCENT_HOVER = new Color(0x4338CA);
    static final Color ACCENT_SOFT = new Color(0xEEF2FF);
    static final Color ROW_ALT = new Color(0xFAFAFC);
    static final Color ROW_SEL = new Color(0xEEF2FF);
    static final Color HDR_BG = new Color(0xF8F9FB);

    // Status colours
    static final Color ST_PRESENT_BG = new Color(0xD1FAE5);
    static final Color ST_PRESENT_FG = new Color(0x065F46);
    static final Color ST_LATE_BG = new Color(0xFEF3C7);
    static final Color ST_LATE_FG = new Color(0x92400E);
    static final Color ST_ABSENT_BG = new Color(0xFEE2E2);
    static final Color ST_ABSENT_FG = new Color(0x991B1B);
    static final Color ST_HALFDAY_BG = new Color(0xEDE9FE);
    static final Color ST_HALFDAY_FG = new Color(0x4C1D95);

    static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 22);
    static final Font FONT_SUB = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font FONT_LABEL = new Font("Segoe UI", Font.BOLD, 11);
    static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font FONT_BTN = new Font("Segoe UI", Font.BOLD, 13);
    static final Font FONT_TH = new Font("Segoe UI", Font.BOLD, 11);
    static final Font FONT_BADGE = new Font("Segoe UI", Font.BOLD, 11);
    static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 13);
    static final Font FONT_COUNT = new Font("Segoe UI", Font.PLAIN, 12);

    public AdminAttendance() {
        setLayout(new BorderLayout());
        setBackground(BG);
        setBorder(BorderFactory.createEmptyBorder(32, 32, 32, 32));
        build();
        loadAttendanceData();
    }

    // ── Layout ─────────────────────────────────────────────────────────────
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

        JLabel title = new JLabel("Attendance");
        title.setFont(FONT_TITLE);
        title.setForeground(TEXT_PRI);

        JLabel sub = new JLabel("Track and manage employee attendance records");
        sub.setFont(FONT_SUB);
        sub.setForeground(TEXT_SEC);

        titles.add(title);
        titles.add(Box.createVerticalStrut(4));
        titles.add(sub);
        p.add(titles, BorderLayout.WEST);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightPanel.setOpaque(false);

        JButton refreshBtn = primaryButton("Refresh", e -> loadAttendanceData());
        rightPanel.add(refreshBtn);
        p.add(rightPanel, BorderLayout.EAST);
        return p;
    }

    private JPanel buildCenter() {
        JPanel centerPanel = new JPanel(new BorderLayout(0, 12));
        centerPanel.setOpaque(false);

        // ── Top Panel with Search and Filters ─────────────────────────────────
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));
        topPanel.setOpaque(false);

        // Search row
        JPanel searchRow = new JPanel(new BorderLayout(10, 0));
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
        searchField.setBorder(BorderFactory.createEmptyBorder(10, 4, 10, 10));
        searchField.setForeground(TEXT_PRI);
        searchField.setBackground(SURFACE);
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        searchField.putClientProperty("JTextField.placeholderText", "🔍 Search by employee name...");

        // Search with debounce
        searchTimer = new Timer(300, e -> filterTable());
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

        JButton clearSearchBtn = new JButton(" Clear Search");
        clearSearchBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));

        Color RED = new Color(0xE53935);
        Color RED_HOVER = new Color(0xC62828);

        clearSearchBtn.setForeground(Color.WHITE);
        clearSearchBtn.setBackground(RED);

        clearSearchBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(RED_HOVER, 1),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        clearSearchBtn.setFocusPainted(false);
        clearSearchBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        clearSearchBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                clearSearchBtn.setBackground(RED_HOVER);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent evt) {
                clearSearchBtn.setBackground(RED);
            }
        });

        clearSearchBtn.addActionListener(e -> {
            searchField.setText("");
            filterTable();
        });

// ✅ CORRECT — add searchField INTO searchWrap, then add searchWrap to searchRow
        searchWrap.add(searchField, BorderLayout.CENTER);   // field goes inside the wrap
        searchRow.add(searchWrap, BorderLayout.CENTER);     // wrap (with icon) goes into the row
        topPanel.add(searchRow);

        // Filter controls row
        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        filterRow.setOpaque(false);

        // Status filter - ADD "On Leave" to the list
        String[] statuses = {"All Status", "Present", "Late", "Absent", "Half Day", "On Leave"};
        statusFilter = new JComboBox<>(statuses);
        styleComboBox(statusFilter, 130);  // Slightly wider to fit "On Leave"
        statusFilter.addActionListener(e -> filterTable());
        filterRow.add(statusFilter);

        // Month filter
        filterRow.add(createFilterLabel("Period:"));
        String[] months = {"Last 30 Days", "This Month", "Last Month", "Last 3 Months", "Last 6 Months", "All Time"};
        monthFilter = new JComboBox<>(months);
        styleComboBox(monthFilter, 130);
        monthFilter.addActionListener(e -> filterTable());
        filterRow.add(monthFilter);

        // Result count
        resultCountLabel = new JLabel("Loading...");
        resultCountLabel.setFont(FONT_COUNT);
        resultCountLabel.setForeground(TEXT_MUT);
        filterRow.add(Box.createHorizontalStrut(20));
        filterRow.add(resultCountLabel);

        // Reset button
        JButton resetBtn = new JButton("Reset Filters");
        resetBtn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        resetBtn.setForeground(ACCENT);
        resetBtn.setBackground(SURFACE);
        resetBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(6, 16, 6, 16)));
        resetBtn.setFocusPainted(false);
        resetBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        resetBtn.addActionListener(e -> {
            ActionListener statusL = statusFilter.getActionListeners()[0];
            ActionListener monthL = monthFilter.getActionListeners()[0];

            statusFilter.removeActionListener(statusL);
            monthFilter.removeActionListener(monthL);

            searchField.setText("");
            statusFilter.setSelectedIndex(0);
            monthFilter.setSelectedIndex(0);

            statusFilter.addActionListener(statusL);
            monthFilter.addActionListener(monthL);

            filterTable(); // exactly ONE call
        });
        filterRow.add(resetBtn);

        topPanel.add(filterRow);
        centerPanel.add(topPanel, BorderLayout.NORTH);

        // ── Table ──────────────────────────────────────────────────────────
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

        // Right-click context menu
        JPopupMenu popupMenu = new JPopupMenu();
        JMenuItem refreshItem = new JMenuItem("Refresh");
        refreshItem.addActionListener(e -> loadAttendanceData());
        popupMenu.add(refreshItem);
        table.setComponentPopupMenu(popupMenu);

        // Header styling
        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_TH);
        header.setForeground(TEXT_MUT);
        header.setBackground(HDR_BG);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 42));

        // Column widths
        int[] widths = {180, 110, 100, 100, 80, 80, 110};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        // Center-aligned renderer with proper vertical centering
        DefaultTableCellRenderer centerPadded = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                setHorizontalAlignment(SwingConstants.CENTER);
                setVerticalAlignment(SwingConstants.CENTER);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                setBackground(sel ? ROW_SEL : (row % 2 == 0 ? SURFACE : ROW_ALT));
                if (col == 0) {
                    setHorizontalAlignment(SwingConstants.LEFT);
                    setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 8));
                }
                return this;
            }
        };

        // Apply center alignment to all columns initially
        for (int i = 0; i < COLS.length; i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(centerPadded);
        }

        // Monospace renderer for time/hours columns with center alignment
        DefaultTableCellRenderer monoCenter = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                setFont(FONT_MONO);
                setHorizontalAlignment(SwingConstants.CENTER);
                setVerticalAlignment(SwingConstants.CENTER);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                setBackground(sel ? ROW_SEL : (row % 2 == 0 ? SURFACE : ROW_ALT));
                setForeground(TEXT_SEC);
                return this;
            }
        };

        // OT renderer with center alignment
        DefaultTableCellRenderer otCenter = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                String s = v == null ? "" : v.toString();
                setFont(FONT_MONO);
                setHorizontalAlignment(SwingConstants.CENTER);
                setVerticalAlignment(SwingConstants.CENTER);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                setBackground(sel ? ROW_SEL : (row % 2 == 0 ? SURFACE : ROW_ALT));
                setForeground(s.startsWith("+") ? new Color(0x059669) : TEXT_MUT);
                return this;
            }
        };

        // Apply specific renderers
        table.getColumn("Time In").setCellRenderer(monoCenter);
        table.getColumn("Time Out").setCellRenderer(monoCenter);
        table.getColumn("Hours").setCellRenderer(monoCenter);
        table.getColumn("OT").setCellRenderer(otCenter);

        // Status badge renderer with proper centering
        table.getColumn("Status").setCellRenderer((t, value, sel, foc, row, col) -> {
            String s = value == null ? "" : value.toString();
            JLabel lbl = new RoundLabel(formatStatus(s), 999);
            lbl.setFont(FONT_BADGE);
            lbl.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setVerticalAlignment(SwingConstants.CENTER);
            Color[] colors = statusColors(s);
            lbl.setBackground(colors[0]);
            lbl.setForeground(colors[1]);
            JPanel wrap = new JPanel(new GridBagLayout());
            wrap.setBackground(sel ? ROW_SEL : (row % 2 == 0 ? SURFACE : ROW_ALT));
            wrap.add(lbl);
            return wrap;
        });

        // Date renderer with center alignment
        table.getColumn("Date").setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                setHorizontalAlignment(SwingConstants.CENTER);
                setVerticalAlignment(SwingConstants.CENTER);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                setBackground(sel ? ROW_SEL : (row % 2 == 0 ? SURFACE : ROW_ALT));
                return this;
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER, 1));
        scroll.getViewport().setBackground(SURFACE);

        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(SURFACE);
        card.setBorder(BorderFactory.createLineBorder(BORDER, 1));
        card.add(scroll, BorderLayout.CENTER);

        centerPanel.add(card, BorderLayout.CENTER);
        return centerPanel;
    }

    private JLabel createFilterLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        label.setForeground(TEXT_SEC);
        return label;
    }

    private void styleComboBox(JComboBox<String> combo, int width) {
        combo.setFont(FONT_BODY);
        combo.setPreferredSize(new Dimension(width, 32));
        combo.setBackground(SURFACE);
        combo.setBorder(BorderFactory.createLineBorder(BORDER, 1));
    }

    // ── DB: load with filters ───────────────────────────────────────────
    private void loadAttendanceData() {
        filterTable();
    }

    private void filterTable() {
        model.setRowCount(0); // ← add this

        String searchText = searchField.getText().trim();
        String status = (String) statusFilter.getSelectedItem();
        String period = (String) monthFilter.getSelectedItem();

        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                model.setRowCount(0);

                StringBuilder query = new StringBuilder(
                        "SELECT CONCAT(e.first_name,' ',e.last_name) AS employee, "
                        + "a.date, a.time_in, a.time_out, a.hours_worked, a.overtime, a.status "
                        + "FROM attendance a JOIN employees e ON a.employee_id = e.employee_id WHERE 1=1");

                java.util.ArrayList<Object> params = new java.util.ArrayList<>();

                // Search filter
                if (!searchText.isEmpty()) {
                    query.append(" AND LOWER(CONCAT(e.first_name,' ',e.last_name)) LIKE ?");
                    params.add("%" + searchText.toLowerCase() + "%");
                }

                // Status filter
                if (status != null && !status.equals("All Status")) {
                    String dbStatus;
                    switch (status) {
                        case "On Leave":
                            dbStatus = "on_leave";
                            break;
                        case "Half Day":
                            dbStatus = "half_day";
                            break;
                        default:
                            dbStatus = status.toLowerCase();
                            break;
                    }
                    query.append(" AND a.status = ?");
                    params.add(dbStatus);
                }

                // Period filter
                if (period != null) {
                    switch (period) {
                        case "This Month":
                            query.append(" AND YEAR(a.date) = YEAR(CURDATE()) AND MONTH(a.date) = MONTH(CURDATE())");
                            break;
                        case "Last Month":
                            query.append(" AND YEAR(a.date) = YEAR(CURDATE() - INTERVAL 1 MONTH) AND MONTH(a.date) = MONTH(CURDATE() - INTERVAL 1 MONTH)");
                            break;
                        case "Last 3 Months":
                            query.append(" AND a.date >= DATE_SUB(CURDATE(), INTERVAL 3 MONTH)");
                            break;
                        case "Last 6 Months":
                            query.append(" AND a.date >= DATE_SUB(CURDATE(), INTERVAL 6 MONTH)");
                            break;
                        case "All Time":
                            // No date filter
                            break;
                        default: // Last 30 Days
                            query.append(" AND a.date >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)");
                            break;
                    }
                } else {
                    query.append(" AND a.date >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)");
                }

                query.append(" ORDER BY a.date DESC");

                try {
                    PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(query.toString());
                    for (int i = 0; i < params.size(); i++) {
                        ps.setObject(i + 1, params.get(i));
                    }

                    ResultSet rs = ps.executeQuery();
                    int count = 0;
                    while (rs.next()) {
                        String ot = rs.getString("overtime");
                        model.addRow(new Object[]{
                            rs.getString("employee"),
                            rs.getDate("date"),
                            rs.getTime("time_in") != null ? rs.getTime("time_in").toString().substring(0, 5) : "--:--",
                            rs.getTime("time_out") != null ? rs.getTime("time_out").toString().substring(0, 5) : "--:--",
                            rs.getDouble("hours_worked") > 0 ? rs.getString("hours_worked") + "h" : "—",
                            ot != null && Double.parseDouble(ot) > 0 ? "+" + ot + "h" : "—",
                            rs.getString("status")
                        });
                        count++;
                    }
                    rs.close();
                    ps.close();

                    final int finalCount = count;
                    SwingUtilities.invokeLater(() -> {
                        resultCountLabel.setText("Showing " + finalCount + " record" + (finalCount != 1 ? "s" : ""));
                        if (finalCount == 0) {
                            resultCountLabel.setForeground(new Color(0xDC2626));
                        } else {
                            resultCountLabel.setForeground(TEXT_MUT);
                        }
                    });

                } catch (SQLException e) {
                    e.printStackTrace();
                    SwingUtilities.invokeLater(()
                            -> JOptionPane.showMessageDialog(AdminAttendance.this, "Error loading attendance: " + e.getMessage())
                    );
                }
                return null;
            }
        };
        worker.execute();
    }

    // ── Helpers ────────────────────────────────────────────────────────────
    private String formatStatus(String s) {
        if (s == null) {
            return "";
        }
        return switch (s.toLowerCase()) {
            case "present" ->
                "Present";
            case "late" ->
                "Late";
            case "absent" ->
                "Absent";
            case "half_day" ->
                "Half Day";
            case "on_leave" ->
                "On Leave";  // ADD THIS LINE
            default ->
                s;
        };
    }

    private Color[] statusColors(String s) {
        if (s == null) {
            return new Color[]{ST_ABSENT_BG, ST_ABSENT_FG};
        }
        return switch (s.toLowerCase()) {
            case "present" ->
                new Color[]{ST_PRESENT_BG, ST_PRESENT_FG};
            case "late" ->
                new Color[]{ST_LATE_BG, ST_LATE_FG};
            case "half_day" ->
                new Color[]{ST_HALFDAY_BG, ST_HALFDAY_FG};
            case "on_leave" ->
                new Color[]{new Color(0xFEF3C7), new Color(0x92400E)};  // ADD THIS LINE (yellow/orange)
            default ->
                new Color[]{ST_ABSENT_BG, ST_ABSENT_FG};
        };
    }

    private JButton primaryButton(String text, ActionListener al) {
        JButton b = new JButton(text);
        b.setFont(FONT_BTN);
        b.setForeground(Color.WHITE);
        b.setBackground(ACCENT);
        b.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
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

    // ── Inner: pill / badge label ──────────────────────────────────────────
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
