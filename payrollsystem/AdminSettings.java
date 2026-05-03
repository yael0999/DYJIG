package cc103.payrollsystem;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.sql.*;

public class AdminSettings extends JPanel {

    private JPasswordField currentPass, newPass, confirmPass;
    private final String employeeEmail;

    // ── Design tokens ─────────────────────────────────────────────────────
    private static final Color BG          = new Color(0xF4F6FB);
    private static final Color WHITE       = Color.WHITE;
    private static final Color BORDER      = new Color(0xE4E7EF);
    private static final Color TEXT_PRI    = new Color(0x0F1724);
    private static final Color TEXT_SEC    = new Color(0x52596B);
    private static final Color TEXT_MUT    = new Color(0xA0A8BA);
    private static final Color ACCENT      = new Color(0x4F46E5);
    private static final Color ACCENT_DARK = new Color(0x3B35C0);
    private static final Color DANGER      = new Color(0xEF4444);
    private static final Color DANGER_BG   = new Color(0xFFF5F5);
    private static final Color DANGER_BDR  = new Color(0xFECACA);

    private static final Font F_TITLE  = new Font("Segoe UI", Font.BOLD, 22);
    private static final Font F_SUB    = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font F_CARD_H = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font F_CARD_S = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font F_LABEL  = new Font("Segoe UI", Font.BOLD, 11);
    private static final Font F_BODY   = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font F_BTN    = new Font("Segoe UI", Font.BOLD, 13);

    // ─────────────────────────────────────────────────────────────────────
    public AdminSettings() { this("employee"); }

    public AdminSettings(String employeeEmail) {
        this.employeeEmail = employeeEmail;
        setLayout(new BorderLayout());
        setBackground(BG);
        setBorder(BorderFactory.createEmptyBorder(32, 36, 32, 36));
        build();
    }

    private void build() {
        add(buildPageHeader(), BorderLayout.NORTH);
        add(buildScrollableContent(), BorderLayout.CENTER);
    }

    // ── Page header ───────────────────────────────────────────────────────
    private JPanel buildPageHeader() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 28, 0));

        JLabel title = label("Settings", F_TITLE, TEXT_PRI);
        JLabel sub   = label("Manage your account security and preferences", F_SUB, TEXT_SEC);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        p.add(title);
        p.add(Box.createVerticalStrut(5));
        p.add(sub);
        return p;
    }

    // ── Scrollable stack ──────────────────────────────────────────────────
    private JScrollPane buildScrollableContent() {
        JPanel stack = new JPanel();
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setOpaque(false);

        stack.add(buildPasswordSection());
        stack.add(vgap(18));
        stack.add(buildNotificationsSection());
stack.add(vgap(18));
stack.add(buildDangerSection());

        JScrollPane scroll = new JScrollPane(stack);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        return scroll;
    }

    // ── Password section ──────────────────────────────────────────────────
    private JPanel buildPasswordSection() {
        SectionCard card = new SectionCard(
            "Change Password",
            "Keep your account safe with a strong, unique password");

        JPanel form = new JPanel(new GridLayout(3, 1, 0, 14));
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        form.add(passFieldRow("Current Password", currentPass = new JPasswordField()));
        form.add(passFieldRow("New Password",     newPass     = new JPasswordField()));
        form.add(passFieldRow("Confirm Password", confirmPass = new JPasswordField()));
        card.body().add(form);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnRow.setOpaque(false);
        btnRow.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        JButton discard = ghostBtn("Discard");
        discard.addActionListener(e -> {
            currentPass.setText(""); newPass.setText(""); confirmPass.setText("");
        });
        JButton update = primaryBtn("Update Password");
        update.addActionListener(e -> doChangePassword());
        btnRow.add(discard);
        btnRow.add(Box.createHorizontalStrut(10));
        btnRow.add(update);
        card.add(btnRow, BorderLayout.SOUTH);

        return card;
    }

    private JPanel passFieldRow(String labelText, JPasswordField field) {
        JPanel wrap = new JPanel(new BorderLayout(0, 6));
        wrap.setOpaque(false);

        JLabel lbl = label(labelText.toUpperCase(), F_LABEL, TEXT_MUT);
        applyFieldStyle(field);
        field.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                field.setBorder(BorderFactory.createCompoundBorder(
                    new RoundBorder(ACCENT, 2, 8),
                    BorderFactory.createEmptyBorder(8, 11, 8, 11)));
            }
            public void focusLost(FocusEvent e) {
                field.setBorder(BorderFactory.createCompoundBorder(
                    new RoundBorder(BORDER, 1, 8),
                    BorderFactory.createEmptyBorder(9, 12, 9, 12)));
            }
        });

        wrap.add(lbl, BorderLayout.NORTH);
        wrap.add(field, BorderLayout.CENTER);
        return wrap;
    }

    private void applyFieldStyle(JPasswordField f) {
        f.setFont(F_BODY);
        f.setForeground(TEXT_PRI);
        f.setBackground(WHITE);
        f.setBorder(BorderFactory.createCompoundBorder(
            new RoundBorder(BORDER, 1, 8),
            BorderFactory.createEmptyBorder(9, 12, 9, 12)));
    }

    private void doChangePassword() {
        String cur  = new String(currentPass.getPassword()).trim();
        String next = new String(newPass.getPassword()).trim();
        String conf = new String(confirmPass.getPassword()).trim();

        if (cur.isEmpty() || next.isEmpty() || conf.isEmpty()) {
            err("Please fill in all password fields."); return;
        }
        if (!next.equals(conf)) {
            err("New password and confirmation do not match.");
            newPass.setText(""); confirmPass.setText(""); return;
        }
        if (next.length() < 6) {
            err("New password must be at least 6 characters."); return;
        }
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement chk = conn.prepareStatement(
                "SELECT user_id FROM users WHERE email = ? AND password = ?");
            chk.setString(1, employeeEmail); chk.setString(2, cur);
            ResultSet rs = chk.executeQuery();
            if (!rs.next()) {
                err("Current password is incorrect.");
                currentPass.setText(""); rs.close(); chk.close(); return;
            }
            rs.close(); chk.close();

            PreparedStatement upd = conn.prepareStatement(
                "UPDATE users SET password = ? WHERE email = ?");
            upd.setString(1, next); upd.setString(2, employeeEmail);
            if (upd.executeUpdate() > 0) {
                JOptionPane.showMessageDialog(this,
                    "Password updated successfully!", "Success",
                    JOptionPane.INFORMATION_MESSAGE);
                currentPass.setText(""); newPass.setText(""); confirmPass.setText("");
            } else {
                err("Failed to update password.");
            }
            upd.close();
        } catch (SQLException ex) {
            ex.printStackTrace(); err("Database error: " + ex.getMessage());
        }
    }

    // ── Notifications section ─────────────────────────────────────────────
    private JPanel buildNotificationsSection() {
        SectionCard card = new SectionCard(
            "Notification Preferences",
            "Choose which alerts and reminders you receive");

        JPanel rows = new JPanel();
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        rows.setOpaque(false);
        rows.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));

        rows.add(toggleRow("Payroll Notifications",
            "Get alerted when new payslips are ready", true));
        rows.add(rowDivider());
        rows.add(toggleRow("Attendance Reminders",
            "Daily check-in and check-out reminders", true));
        rows.add(rowDivider());
        rows.add(toggleRow("Company Announcements",
            "General company news and updates", false));

        card.body().add(rows);
        return card;
    }

    private JPanel toggleRow(String title, String desc, boolean on) {
        JPanel row = new JPanel(new BorderLayout(20, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(13, 0, 13, 0));

        JPanel txt = new JPanel(new BorderLayout(0, 4));
        txt.setOpaque(false);
        txt.add(label(title, F_BODY, TEXT_PRI), BorderLayout.NORTH);
        txt.add(label(desc,  F_CARD_S, TEXT_MUT), BorderLayout.CENTER);

        JPanel toggleWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        toggleWrap.setOpaque(false);
        toggleWrap.add(new ToggleSwitch(on));

        row.add(txt, BorderLayout.CENTER);
        row.add(toggleWrap, BorderLayout.EAST);
        return row;
    }

    // ── Appearance section ────────────────────────────────────────────────
    private JPanel buildAppearanceSection() {
        SectionCard card = new SectionCard(
            "Appearance",
            "Customize the look and feel of the application");

        JPanel row = new JPanel(new BorderLayout(20, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));

        JPanel txt = new JPanel(new BorderLayout(0, 4));
        txt.setOpaque(false);
        txt.add(label("Color Theme", F_BODY, TEXT_PRI), BorderLayout.NORTH);
        txt.add(label("Switch between Light and Dark mode", F_CARD_S, TEXT_MUT), BorderLayout.CENTER);

        // Segmented control
        JPanel picker = new JPanel(new GridLayout(1, 2, 3, 0));
        picker.setOpaque(false);
        picker.setPreferredSize(new Dimension(170, 34));

        JButton lightBtn = segmentBtn("Light", true);
        JButton darkBtn  = segmentBtn("Dark",  false);
        ActionListener themeMsg = e -> JOptionPane.showMessageDialog(
            this, "Theme toggle coming soon!", "Coming Soon", JOptionPane.INFORMATION_MESSAGE);
        lightBtn.addActionListener(themeMsg);
        darkBtn.addActionListener(themeMsg);

        picker.add(lightBtn);
        picker.add(darkBtn);

        row.add(txt, BorderLayout.CENTER);
        row.add(picker, BorderLayout.EAST);
        card.body().add(row);
        return card;
    }

    private JButton segmentBtn(String text, boolean active) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 12));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (active) {
            b.setBackground(ACCENT);
            b.setForeground(Color.WHITE);
            b.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        } else {
            b.setBackground(WHITE);
            b.setForeground(TEXT_SEC);
            b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(6, 11, 6, 11)));
        }
        return b;
    }

    // ── Danger zone ───────────────────────────────────────────────────────
    private JPanel buildDangerSection() {
        JPanel card = new JPanel(new BorderLayout(0, 0));
        card.setBackground(DANGER_BG);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(DANGER_BDR, 1),
            BorderFactory.createEmptyBorder(20, 24, 20, 24)));

        JPanel txt = new JPanel(new BorderLayout(0, 4));
        txt.setOpaque(false);
        txt.add(label("Danger Zone", F_CARD_H, DANGER), BorderLayout.NORTH);
        txt.add(label("These actions are permanent and cannot be undone.", F_CARD_S,
            new Color(0xB91C1C)), BorderLayout.CENTER);

        JButton btn = new JButton("Deactivate Account");
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(DANGER);
        btn.setBackground(WHITE);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0xFCA5A5), 1),
            BorderFactory.createEmptyBorder(8, 14, 8, 14)));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> JOptionPane.showMessageDialog(this,
            "Contact your HR administrator to deactivate your account.",
            "Contact HR", JOptionPane.INFORMATION_MESSAGE));

        card.add(txt, BorderLayout.CENTER);
        card.add(btn, BorderLayout.EAST);
        return card;
    }

    // ── Shared utilities ──────────────────────────────────────────────────
    private JButton primaryBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(F_BTN);
        b.setForeground(Color.WHITE);
        b.setBackground(ACCENT);
        b.setBorder(BorderFactory.createEmptyBorder(10, 22, 10, 22));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(ACCENT_DARK); }
            public void mouseExited(MouseEvent e)  { b.setBackground(ACCENT); }
        });
        return b;
    }

    private JButton ghostBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        b.setForeground(TEXT_SEC);
        b.setBackground(WHITE);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            BorderFactory.createEmptyBorder(9, 18, 9, 18)));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    private static Component vgap(int h) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(0, h));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
        return p;
    }

    private static JSeparator rowDivider() {
        JSeparator s = new JSeparator();
        s.setForeground(BORDER);
        s.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return s;
    }

    private void err(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Validation", JOptionPane.WARNING_MESSAGE);
    }

    // ─────────────────────────────────────────────────────────────────────
    // SectionCard — white card with divider-separated header
    // ─────────────────────────────────────────────────────────────────────
    private static class SectionCard extends JPanel {
        private final JPanel bodyPanel;

        SectionCard(String title, String subtitle) {
            setLayout(new BorderLayout(0, 0));
            setBackground(WHITE);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(22, 24, 22, 24)));

            JPanel header = new JPanel(new BorderLayout(0, 4));
            header.setOpaque(false);
            header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                BorderFactory.createEmptyBorder(0, 0, 14, 0)));

            JLabel t = label(title, F_CARD_H, TEXT_PRI);
            JLabel s = label(subtitle, F_CARD_S, TEXT_MUT);
            header.add(t, BorderLayout.NORTH);
            header.add(s, BorderLayout.CENTER);
            add(header, BorderLayout.NORTH);

            bodyPanel = new JPanel();
            bodyPanel.setLayout(new BoxLayout(bodyPanel, BoxLayout.Y_AXIS));
            bodyPanel.setOpaque(false);
            add(bodyPanel, BorderLayout.CENTER);
        }

        JPanel body() { return bodyPanel; }
    }

    // ─────────────────────────────────────────────────────────────────────
    // ToggleSwitch — animated pill toggle component
    // ─────────────────────────────────────────────────────────────────────
    static class ToggleSwitch extends JComponent {
        private boolean on;
        private float   progress;   // 0.0 (off) → 1.0 (on)
        private Timer   anim;

        private static final int   W      = 44, H = 24;
        private static final Color ON_CLR = new Color(0x4F46E5);
        private static final Color OF_CLR = new Color(0xD1D5DB);

        ToggleSwitch(boolean initial) {
            this.on       = initial;
            this.progress = initial ? 1f : 0f;
            setPreferredSize(new Dimension(W, H));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) { flip(); }
            });
        }

        private void flip() {
            on = !on;
            if (anim != null && anim.isRunning()) anim.stop();
            float target = on ? 1f : 0f;
            anim = new Timer(10, null);
            anim.addActionListener(ae -> {
                progress += on ? 0.10f : -0.10f;
                progress = Math.max(0f, Math.min(1f, progress));
                repaint();
                if (progress == target) anim.stop();
            });
            anim.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Track: blend off→on color
            g2.setColor(blend(OF_CLR, ON_CLR, progress));
            g2.fill(new RoundRectangle2D.Float(0, 0, W, H, H, H));

            // Thumb
            int dia  = H - 4;
            int tx   = 2 + Math.round(progress * (W - dia - 4));
            g2.setColor(Color.WHITE);
            g2.fillOval(tx, 2, dia, dia);
            g2.dispose();
        }

        private static Color blend(Color a, Color b, float t) {
            float s = 1 - t;
            int r = Math.round(a.getRed()   * s + b.getRed()   * t);
            int gv= Math.round(a.getGreen() * s + b.getGreen() * t);
            int bl= Math.round(a.getBlue()  * s + b.getBlue()  * t);
            return new Color(
                Math.max(0, Math.min(255, r)),
                Math.max(0, Math.min(255, gv)),
                Math.max(0, Math.min(255, bl)));
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // RoundBorder — anti-aliased rounded-rectangle border
    // ─────────────────────────────────────────────────────────────────────
    static class RoundBorder extends AbstractBorder {
        private final Color color;
        private final int   thickness, radius;

        RoundBorder(Color color, int thickness, int radius) {
            this.color = color; this.thickness = thickness; this.radius = radius;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(thickness));
            int half = thickness / 2;
            g2.drawRoundRect(x + half, y + half, w - thickness, h - thickness, radius, radius);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            int t = thickness + 2;
            return new Insets(t, t, t, t);
        }
        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            int t = thickness + 2;
            insets.set(t, t, t, t);
            return insets;
        }
    }
}