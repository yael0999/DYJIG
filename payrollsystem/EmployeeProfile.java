package cc103.payrollsystem;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.sql.*;

public class EmployeeProfile extends JPanel {

    private final String employeeName;
    private final String employeeEmail;
    private JTextField nameField, phoneField, emailField;
    private JComboBox<String> deptCombo;

    static final Color BG          = new Color(0xF8F9FB);
    static final Color WHITE       = Color.WHITE;
    static final Color SURFACE     = new Color(0xFFFFFF);
    static final Color BORDER      = new Color(0xE8EAF0);
    static final Color TEXT_PRI    = new Color(0x111827);
    static final Color TEXT_SEC    = new Color(0x6B7280);
    static final Color TEXT_MUT    = new Color(0x9CA3AF);
    static final Color ACCENT      = new Color(0x4F46E5);
    static final Color ACCENT_SOFT = new Color(0xEEF2FF);
    static final Color SUCCESS     = new Color(0x10B981);
    static final Color AVATAR_BG   = new Color(0x4F46E5);
    static final Font  FONT_TITLE  = new Font("Segoe UI", Font.BOLD, 22);
    static final Font  FONT_BODY   = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font  FONT_LABEL  = new Font("Segoe UI", Font.BOLD, 11);
    static final Font  FONT_CARD_H = new Font("Segoe UI", Font.BOLD, 15);

    public EmployeeProfile(String employeeName, String employeeEmail) {
        this.employeeName  = employeeName;
        this.employeeEmail = employeeEmail;
        setLayout(new BorderLayout());
        setBackground(BG);
        setBorder(BorderFactory.createEmptyBorder(32, 32, 32, 32));
        build();
        loadProfileData();
    }

    private void build() {
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 28, 0));

        JLabel pageTitle = new JLabel("My Profile");
        pageTitle.setFont(FONT_TITLE);
        pageTitle.setForeground(TEXT_PRI);
        JLabel pageSub = new JLabel("Manage your personal information and preferences");
        pageSub.setFont(FONT_BODY);
        pageSub.setForeground(TEXT_SEC);

        header.add(pageTitle);
        header.add(Box.createVerticalStrut(4));
        header.add(pageSub);
        add(header, BorderLayout.NORTH);

        JPanel content = new JPanel(new GridLayout(1, 2, 20, 0));
content.setOpaque(false);
content.add(createProfileCard());
content.add(createEditForm());

JPanel wrapper = new JPanel(new BorderLayout());
wrapper.setOpaque(false);
wrapper.add(content, BorderLayout.NORTH);

add(wrapper, BorderLayout.CENTER);
    }

    private void loadProfileData() {
        try {
            ResultSet rs = DatabaseConnection.executeQuery(
                "SELECT * FROM employees WHERE email = ?", employeeEmail);
            if (rs.next()) {
                nameField.setText(rs.getString("first_name") + " " + rs.getString("last_name"));
                phoneField.setText(rs.getString("phone"));
                emailField.setText(rs.getString("email"));
                deptCombo.setSelectedItem(rs.getString("department"));
            }
            rs.close();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private JPanel createProfileCard() {
        JPanel card = card();

        JPanel avatarWrap = new JPanel(new FlowLayout(FlowLayout.CENTER));
        avatarWrap.setOpaque(false);
        avatarWrap.setBorder(BorderFactory.createEmptyBorder(8, 0, 20, 0));
        AvatarCircle av = new AvatarCircle(getInitials(), 90, AVATAR_BG, Color.WHITE,
                new Font("Segoe UI", Font.BOLD, 30));
        avatarWrap.add(av);
        card.add(avatarWrap, BorderLayout.NORTH);

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        JPanel nameBanner = new JPanel();
        nameBanner.setLayout(new BoxLayout(nameBanner, BoxLayout.Y_AXIS));
        nameBanner.setOpaque(false);
        nameBanner.setAlignmentX(Component.CENTER_ALIGNMENT);
        nameBanner.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));

        JLabel nameLabel = new JLabel(employeeName, SwingConstants.CENTER);
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 17));
        nameLabel.setForeground(TEXT_PRI);
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel badge = roleBadge("Employee");

        nameBanner.add(nameLabel);
        nameBanner.add(Box.createVerticalStrut(8));
        nameBanner.add(badge);
        info.add(nameBanner);

        info.add(divider());
        info.add(Box.createVerticalStrut(16));

        info.add(infoRow("Email", employeeEmail));
        info.add(Box.createVerticalStrut(12));
        info.add(infoRow("Status", "Active"));

        card.add(info, BorderLayout.CENTER);
        return card;
    }

    private JPanel roleBadge(String text) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        p.setOpaque(false);
        p.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lbl.setForeground(ACCENT);
        lbl.setBackground(ACCENT_SOFT);
        lbl.setOpaque(true);
        lbl.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        p.add(lbl);
        return p;
    }

    private JPanel infoRow(String label, String value) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);

        JLabel lbl = new JLabel(label.toUpperCase());
        lbl.setFont(FONT_LABEL);
        lbl.setForeground(TEXT_MUT);
        lbl.setPreferredSize(new Dimension(80, 20));

        JLabel val = new JLabel(value);
        val.setFont(FONT_BODY);
        val.setForeground(TEXT_PRI);

        row.add(lbl, BorderLayout.WEST);
        row.add(val, BorderLayout.CENTER);
        return row;
    }

    private JPanel createEditForm() {
        JPanel card = card();

        JLabel title = new JLabel("Edit Information");
        title.setFont(FONT_CARD_H);
        title.setForeground(TEXT_PRI);
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));
        card.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(4, 1, 0, 16));
        form.setOpaque(false);

        form.add(formField("Full Name", nameField  = styledField()));
        form.add(formField("Phone Number", phoneField = styledField()));
        form.add(formField("Email Address", emailField = disabledField()));
        form.add(formField("Department", deptCombo = styledCombo()));

        card.add(form, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnRow.setOpaque(false);
        btnRow.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        btnRow.add(primaryButton("Save Changes", e -> saveProfile()));
        card.add(btnRow, BorderLayout.SOUTH);

        return card;
    }

    private JPanel formField(String label, JComponent input) {
        JPanel wrap = new JPanel(new BorderLayout(0, 6));
        wrap.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(FONT_LABEL);
        lbl.setForeground(TEXT_SEC);
        wrap.add(lbl, BorderLayout.NORTH);
        wrap.add(input, BorderLayout.CENTER);
        return wrap;
    }

    private JTextField styledField() {
        JTextField f = new JTextField();
        f.setFont(FONT_BODY);
        f.setForeground(TEXT_PRI);
        f.setBackground(WHITE);
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        return f;
    }

    private JTextField disabledField() {
        JTextField f = styledField();
        f.setEditable(false);
        f.setBackground(new Color(0xF9FAFB));
        f.setForeground(TEXT_MUT);
        return f;
    }

    private JComboBox<String> styledCombo() {
        JComboBox<String> c = new JComboBox<>(
            new String[]{"Engineering", "Design", "Marketing", "Finance", "HR", "Operations"});
        c.setFont(FONT_BODY);
        c.setForeground(TEXT_PRI);
        c.setBackground(WHITE);
        c.setBorder(BorderFactory.createLineBorder(BORDER, 1));
        return c;
    }

    private JButton primaryButton(String text, ActionListener al) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(Color.WHITE);
        b.setBackground(ACCENT);
        b.setBorder(BorderFactory.createEmptyBorder(10, 22, 10, 22));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(al);
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(new Color(0x4338CA)); }
            public void mouseExited(MouseEvent e)  { b.setBackground(ACCENT); }
        });
        return b;
    }

    private JPanel card() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            BorderFactory.createEmptyBorder(28, 28, 28, 28)));
        return p;
    }

    private JSeparator divider() {
        JSeparator sep = new JSeparator();
        sep.setForeground(BORDER);
        return sep;
    }

    private int getEmployeeId() {
        try {
            ResultSet rs = DatabaseConnection.executeQuery("SELECT employee_id FROM employees WHERE email = ?", employeeEmail);
            if (rs.next()) return rs.getInt("employee_id");
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    private void saveProfile() {
        try {
            String[] parts = nameField.getText().split(" ", 2);
            String first = parts[0];
            String last  = parts.length > 1 ? parts[1] : "";
            DatabaseConnection.executeUpdate(
                "UPDATE employees SET first_name=?, last_name=?, phone=?, department=? WHERE email=?",
                first, last, phoneField.getText(), deptCombo.getSelectedItem(), employeeEmail);
            
            // ✅ LOG ACTIVITY
            ActivityLogger.log(getEmployeeId(), "PROFILE_UPDATED", "Profile information updated");
            
            JOptionPane.showMessageDialog(this, "Profile updated successfully!", "Success",
                JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private String getInitials() {
        String[] p = employeeName.split(" ");
        return p.length >= 2
            ? "" + p[0].charAt(0) + p[1].charAt(0)
            : "" + employeeName.charAt(0);
    }

    static class AvatarCircle extends JComponent {
        private final String text;
        private final int    size;
        private final Color  bg, fg;
        private final Font   font;

        AvatarCircle(String text, int size, Color bg, Color fg, Font font) {
            this.text = text; this.size = size;
            this.bg = bg; this.fg = fg; this.font = font;
            setPreferredSize(new Dimension(size, size));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillOval(0, 0, size, size);
            g2.setFont(font);
            g2.setColor(fg);
            FontMetrics fm = g2.getFontMetrics();
            int x = (size - fm.stringWidth(text)) / 2;
            int y = (size - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(text, x, y);
        }
    }
}