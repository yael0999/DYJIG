package cc103.payrollsystem;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

public class EmployeeDashboard extends JFrame {

    static final Color C_DARK = new Color(0x1A2535);
    static final Color C_DARK2 = new Color(0x223040);
    static final Color C_CYAN = new Color(0x00C8D4);
    static final Color C_BLUE = new Color(0x2196F3);
    static final Color C_SIDEBAR_H = new Color(0x253650);
    static final Color C_BG = new Color(0xF4F6F9);
    static final Color C_WHITE = Color.WHITE;
    static final Color C_TEXT = new Color(0x1A2535);
    static final Color C_MUTED = new Color(0x6B7A8D);
    static final Color C_BORDER = new Color(0xDDE2EA);
    static final Color C_GREEN = new Color(0x2ECC71);
    static final Color C_RED = new Color(0xE74C3C);
    static final Color C_ORANGE = new Color(0xF39C12);
    static final Color C_PURPLE = new Color(0x9B59B6);

    private static final int SIDEBAR_W = 240;
    private JPanel contentArea;
    private final CardLayout cards = new CardLayout();
    private final String employeeName;
    private final String employeeEmail;
    private JPanel activeNavLbl = null;

    public EmployeeDashboard(String employeeName, String employeeEmail) {
        this.employeeName = employeeName;
        this.employeeEmail = employeeEmail;
        setTitle("Dyjig Payroll System - Employee Portal");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1400, 800);
        setLocationRelativeTo(null);
        setResizable(true);

        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(BorderFactory.createLineBorder(new Color(0x888888), 1));

        JPanel body = new JPanel(new BorderLayout());
        body.add(buildSidebar(), BorderLayout.WEST);
        body.add(buildContent(), BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);

        setContentPane(root);
        setVisible(true);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(C_DARK);
        sidebar.setPreferredSize(new Dimension(SIDEBAR_W, 766));

        JPanel logoArea = new JPanel(new BorderLayout());
        logoArea.setBackground(C_DARK2);
        logoArea.setMaximumSize(new Dimension(SIDEBAR_W, 70));
        logoArea.setPreferredSize(new Dimension(SIDEBAR_W, 70));
        JLabel logoTxt = new JLabel("  DYJIG", SwingConstants.LEFT);
        logoTxt.setFont(new Font("Arial Black", Font.BOLD, 22));
        logoTxt.setForeground(C_CYAN);
        JLabel logoBadge = new JLabel("PAYROLL  ", SwingConstants.RIGHT);
        logoBadge.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        logoBadge.setForeground(new Color(0x7799AA));
        logoArea.add(logoTxt, BorderLayout.WEST);
        logoArea.add(logoBadge, BorderLayout.EAST);
        sidebar.add(logoArea);

        JPanel userBadge = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 10));
        userBadge.setBackground(C_DARK2);
        userBadge.setMaximumSize(new Dimension(SIDEBAR_W, 54));
        String letter = (employeeName != null && !employeeName.isEmpty())
                ? employeeName.substring(0, 1).toUpperCase()
                : "E";

        JLabel avatar = new JLabel(makeAvatar(letter));
        JPanel uInfo = new JPanel();
        uInfo.setLayout(new BoxLayout(uInfo, BoxLayout.Y_AXIS));
        uInfo.setOpaque(false);
        JLabel uName = new JLabel(employeeName);
        uName.setFont(new Font("Segoe UI", Font.BOLD, 13));
        uName.setForeground(Color.WHITE);
        JLabel uRole = new JLabel("Employee");
        uRole.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        uRole.setForeground(new Color(0x7799AA));
        uInfo.add(uName);
        uInfo.add(uRole);
        userBadge.add(avatar);
        userBadge.add(uInfo);
        sidebar.add(userBadge);
        sidebar.add(Box.createVerticalStrut(10));

        JLabel secLabel = new JLabel("MAIN MENU", SwingConstants.CENTER);
secLabel.setFont(new Font("Segoe UI", Font.BOLD, 10));
secLabel.setForeground(new Color(0x557788));
secLabel.setMaximumSize(new Dimension(SIDEBAR_W, 24));
secLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
sidebar.add(secLabel);
        sidebar.add(Box.createVerticalStrut(4));

        String[] icons = {"🏠", "👤", "📅", "💰", "🏖️", "📊", "⚙️"};
        String[] labels = {"Dashboard", "Profile", "Attendance", "Payroll", "Leave", "Settings"};
        String[] keys = {"dashboard", "profile", "attendance", "payroll", "leave", "settings"};

        for (int i = 0; i < labels.length; i++) {
            JPanel item = makeNavItem(icons[i], labels[i], keys[i]);
            sidebar.add(item);
            if (keys[i].equals("dashboard")) {
    activeNavLbl = item;
    item.setOpaque(true);
    item.setBackground(C_SIDEBAR_H);
}
        }

        sidebar.add(Box.createVerticalGlue());

        JPanel logoutPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 12));
logoutPanel.setBackground(C_DARK);
logoutPanel.setOpaque(true);
logoutPanel.setMaximumSize(new Dimension(SIDEBAR_W, 44));
logoutPanel.setPreferredSize(new Dimension(SIDEBAR_W, 44));
logoutPanel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

JLabel logoutLbl = new JLabel("↩️   Logout");
logoutLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
logoutLbl.setForeground(new Color(0xFF8A65));
logoutPanel.add(logoutLbl);

logoutPanel.addMouseListener(new MouseAdapter() {
    public void mouseClicked(MouseEvent e) {
        int r = JOptionPane.showConfirmDialog(EmployeeDashboard.this,
                "Are you sure you want to logout?", "Logout", JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            dispose();
            new DyjigLoginForm();
        }
    }
    public void mouseEntered(MouseEvent e) {
        logoutPanel.setBackground(new Color(0x1E2D40));
        logoutLbl.setForeground(new Color(0xFF5252));
    }
    public void mouseExited(MouseEvent e) {
        logoutPanel.setBackground(C_DARK);
        logoutLbl.setForeground(new Color(0xFF8A65));
    }
});
sidebar.add(logoutPanel);
sidebar.add(Box.createVerticalStrut(10));

return sidebar;
    }


    private JPanel makeNavItem(String icon, String label, String cardKey) {
    JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 12));
    item.setBackground(C_DARK);
    item.setOpaque(true);
    item.setMaximumSize(new Dimension(SIDEBAR_W, 44));
    item.setPreferredSize(new Dimension(SIDEBAR_W, 44));
    item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

    JLabel lbl = new JLabel(icon + "  " + label);
lbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
    lbl.setForeground(new Color(0xBBCCDD));
    item.add(lbl);

    item.addMouseListener(new MouseAdapter() {
        public void mouseClicked(MouseEvent e) {
            if (activeNavLbl != null) {
                activeNavLbl.setBackground(C_DARK);
                for (Component c : activeNavLbl.getComponents())
                    if (c instanceof JLabel) ((JLabel) c).setForeground(new Color(0xBBCCDD));
            }
            item.setBackground(C_SIDEBAR_H);
            lbl.setForeground(C_CYAN);
            activeNavLbl = item;
            cards.show(contentArea, cardKey);
        }
        public void mouseEntered(MouseEvent e) {
            if (item != activeNavLbl) item.setBackground(new Color(0x1E2D40));
        }
        public void mouseExited(MouseEvent e) {
            if (item != activeNavLbl) item.setBackground(C_DARK);
        }
    });
    return item;
}

    private ImageIcon makeAvatar(String letter) {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(C_CYAN);
        g.fillOval(0, 0, 32, 32);
        g.setColor(C_DARK);
        g.setFont(new Font("Arial Black", Font.BOLD, 15));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(letter, (32 - fm.stringWidth(letter)) / 2,
                (32 + fm.getAscent() - fm.getDescent()) / 2);
        g.dispose();
        return new ImageIcon(img);
    }

    private JPanel buildContent() {
        contentArea = new JPanel(cards);
        contentArea.setBackground(C_BG);
        contentArea.add(new EmployeeDashboardPanel(employeeName, employeeEmail), "dashboard");
        contentArea.add(new EmployeeProfile(employeeName, employeeEmail), "profile");
        contentArea.add(new EmployeeAttendance(employeeName, employeeEmail), "attendance");
        contentArea.add(new EmployeePayroll(employeeName), "payroll");
        contentArea.add(new EmployeeLeave(employeeName, employeeEmail), "leave");
        contentArea.add(new EmployeeSettings(employeeEmail), "settings");
        cards.show(contentArea, "dashboard");
        return contentArea;
    }
}