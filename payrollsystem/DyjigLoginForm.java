package cc103.payrollsystem;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.sql.*;

public class DyjigLoginForm extends JFrame {
private static final Color COLOR_SUBTITLE = new Color(0x555555);
    private static final Color COLOR_CYAN = new Color(0x00C8D4);
    private static final Color COLOR_BLUE_TITLE = new Color(0x1A6EBD);
    private static final Color COLOR_BTN = new Color(0x2196F3);
    private static final Color COLOR_BTN_HOVER = new Color(0x1565C0);
    private static final Color COLOR_BORDER = new Color(0xBBBBBB);
    private static final Color COLOR_PLACEHOLDER = new Color(0xAAAAAA);
    private static final Color COLOR_FIELD_BG = new Color(0xFDFDFD);
  private static final String LOGO_BASE64;
static {
    StringBuilder sb = new StringBuilder();
    sb.append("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");
    sb.append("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");
    sb.append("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");
    sb.append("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");
    sb.append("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");
    sb.append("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");
    sb.append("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");
    LOGO_BASE64 = sb.toString();
}

       
    
private static final int LEFT_W = 360;
    private static final int RIGHT_W = 420;
    private static final int BODY_H = 480;

    private PlaceholderTextField usernameField;
    private PlaceholderPasswordField passwordField;

    public DyjigLoginForm() {
        setTitle("Payroll Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(true);

        testDatabaseConnection();

        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(BorderFactory.createLineBorder(new Color(0x999999), 1));

        JPanel body = new JPanel(new GridLayout(1, 2));
        body.add(buildLeftPanel());
        body.add(buildRightPanel());
        root.add(body, BorderLayout.CENTER);

        setContentPane(root);
        setSize(LEFT_W + RIGHT_W + 2, BODY_H + 30);
        setLocationRelativeTo(null);

        setVisible(true);

        SwingUtilities.invokeLater(() -> usernameField.requestFocusInWindow());
    }

    private void testDatabaseConnection() {
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn != null) {
                System.out.println("✓ Database ready!");
                conn.close();
            }
        } catch (SQLException e) {
            System.out.println("✗ Database connection failed!");
        }
    }

    private JPanel buildLeftPanel() {
        JPanel panel = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, new Color(0x223040),
                        getWidth(), getHeight(), new Color(0x1A2B3C));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        panel.setPreferredSize(new Dimension(LEFT_W, BODY_H));

        int logoSize = 170;
        JLabel logoLbl = new JLabel(loadLogoIcon(logoSize));
        logoLbl.setBounds((LEFT_W - logoSize) / 2, 50, logoSize, logoSize);
        panel.add(logoLbl);

        JLabel dyjig = new JLabel("DYJIG", SwingConstants.CENTER);
        dyjig.setFont(new Font("Arial Black", Font.BOLD, 50));
        dyjig.setForeground(COLOR_CYAN);
        dyjig.setBounds(0, 230, LEFT_W, 62);
        panel.add(dyjig);

        JLabel sys = new JLabel("SYSTEMS", SwingConstants.CENTER);
        sys.setFont(new Font("Arial", Font.BOLD, 28));
        sys.setForeground(Color.WHITE);
        sys.setBounds(0, 288, LEFT_W, 38);
        panel.add(sys);

        JLabel tag = new JLabel("PAYROLL SOLUTIONS  |  IT INNOVATION", SwingConstants.CENTER);
        tag.setFont(new Font("Arial", Font.PLAIN, 10));
        tag.setForeground(new Color(0x7799AA));
        tag.setBounds(0, 328, LEFT_W, 18);
        panel.add(tag);

        return panel;
    }

    private JPanel buildRightPanel() {
        JPanel panel = new JPanel(null);
        panel.setBackground(Color.WHITE);

        int lx = 55;
        int fw = RIGHT_W - lx * 2;
        int fh = 48;
        int top = 70;

        JLabel heading = new JLabel("Log in");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 32));
        heading.setForeground(COLOR_BLUE_TITLE);
        heading.setBounds(lx, top, fw, 42);
        panel.add(heading);

        JLabel sub = new JLabel("Enter your Employee ID and password.");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(COLOR_SUBTITLE);
        sub.setBounds(lx, top + 50, fw, 20);
        panel.add(sub);

        // hint label under subtitle
        JLabel hint = new JLabel("e.g. DYJIG-1001  |  Admin: use your email");
        hint.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        hint.setForeground(new Color(0xAAAAAA));
        hint.setBounds(lx, top + 70, fw, 18);
        panel.add(hint);

        usernameField = new PlaceholderTextField("Employee ID or Admin Email");
        usernameField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        usernameField.setForeground(new Color(0x222222));
        usernameField.setBackground(COLOR_FIELD_BG);
        usernameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1),
                BorderFactory.createEmptyBorder(0, 38, 0, 10)));
        usernameField.setBounds(lx, top + 102, fw, fh);
        panel.add(usernameField);

        JLabel uIco = new JLabel(personIcon(22, 22));
        uIco.setBounds(lx + 10, top + 102 + (fh - 22) / 2, 22, 22);
        panel.add(uIco);

        passwordField = new PlaceholderPasswordField("Password");
        passwordField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        passwordField.setForeground(new Color(0x222222));
        passwordField.setBackground(COLOR_FIELD_BG);
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1),
                BorderFactory.createEmptyBorder(0, 38, 0, 10)));
        passwordField.setBounds(lx, top + 168, fw, fh);
        panel.add(passwordField);
        passwordField.addActionListener(this::doLogin);

        JLabel lIco = new JLabel(lockIcon(20, 22));
        lIco.setBounds(lx + 11, top + 168 + (fh - 22) / 2, 20, 22);
        panel.add(lIco);

        RoundedButton loginBtn = new RoundedButton("Log In");
        loginBtn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        loginBtn.setBounds(lx, top + 246, fw, fh + 4);
        loginBtn.addActionListener(this::doLogin);
        panel.add(loginBtn);

        return panel;
    }

    private void doLogin(ActionEvent e) {
        String input = usernameField.getText().trim();
        String pass  = new String(passwordField.getPassword());

        if (input.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please fill in all fields.", "Validation Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            Connection conn = DatabaseConnection.getConnection();

            // Matches employee login via employee_code OR admin login via email
            String query =
                "SELECT u.*, e.first_name, e.last_name, e.employee_code " +
                "FROM users u " +
                "LEFT JOIN employees e ON u.employee_id = e.employee_id " +
                "WHERE (e.employee_code = ? OR (u.role = 'admin' AND u.email = ?)) " +
                "AND u.password = ?";

            PreparedStatement ps = conn.prepareStatement(query);
            ps.setString(1, input); // employee_code match
            ps.setString(2, input); // admin email fallback
            ps.setString(3, pass);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                String userRole = rs.getString("role");

                String fullName;
                if (userRole.equals("admin")) {
                    fullName = rs.getString("email");
                } else {
                    fullName = rs.getString("first_name") + " " + rs.getString("last_name");
                }

                JOptionPane.showMessageDialog(this,
                        "Welcome, " + fullName + "!\nLogin successful.", "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                if (userRole.equals("admin")) {
                    new AdminDashboard(input);
                } else {
                    new EmployeeDashboard(fullName, input);
                }
                dispose();

            } else {
                JOptionPane.showMessageDialog(this,
                        "Invalid Employee ID or password.", "Login Failed",
                        JOptionPane.ERROR_MESSAGE);
            }

            rs.close();
            ps.close();

        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Database error: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // ── Inner classes (unchanged) ────────────────────────────────────────────

    static class RoundedButton extends JButton {
        boolean hov = false;

        RoundedButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hov = true;  repaint(); }
                public void mouseExited(MouseEvent e)  { hov = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(hov ? COLOR_BTN_HOVER : COLOR_BTN);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            g2.setColor(Color.WHITE);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(getText(),
                    (getWidth() - fm.stringWidth(getText())) / 2,
                    (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    static class PlaceholderTextField extends JTextField {
        private final String hint;
        private boolean showHint = true;

        PlaceholderTextField(String hint) {
            this.hint = hint;
            addFocusListener(new FocusAdapter() {
                public void focusGained(FocusEvent e) { showHint = false; repaint(); }
                public void focusLost(FocusEvent e)   { showHint = getText().isEmpty(); repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (showHint && getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(COLOR_PLACEHOLDER);
                g2.setFont(getFont().deriveFont(Font.ITALIC));
                Insets ins = getInsets();
                FontMetrics fm = g2.getFontMetrics();
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(hint, ins.left, y);
                g2.dispose();
            }
        }
    }

    static class PlaceholderPasswordField extends JPasswordField {
        private final String hint;

        PlaceholderPasswordField(String hint) {
            this.hint = hint;
            setEchoChar('●');
            addFocusListener(new FocusAdapter() {
                public void focusGained(FocusEvent e) { repaint(); }
                public void focusLost(FocusEvent e)   { repaint(); }
            });
        }

        @Override
        public String getText() { return new String(getPassword()); }

        @Override
        protected void paintComponent(Graphics g) {
            boolean empty = (getPassword().length == 0);
            if (empty) {
                char saved = getEchoChar();
                setEchoChar((char) 0);
                super.paintComponent(g);
                setEchoChar(saved);
            } else {
                super.paintComponent(g);
            }
            if (empty) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(COLOR_PLACEHOLDER);
                g2.setFont(getFont().deriveFont(Font.ITALIC));
                Insets ins = getInsets();
                FontMetrics fm = g2.getFontMetrics();
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(hint, ins.left, y);
                g2.dispose();
            }
        }
    }

    private ImageIcon loadLogoIcon(int size) {
    try {
        byte[] bytes = java.util.Base64.getDecoder().decode(LOGO_BASE64);
        java.io.ByteArrayInputStream bis = new java.io.ByteArrayInputStream(bytes);
        java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(bis);
        Image scaled = img.getScaledInstance(size, size, Image.SCALE_SMOOTH);
        return new ImageIcon(scaled);
    } catch (Exception e) {
        return drawShield(size, size);
    }
}
    
    private ImageIcon drawShield(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        GeneralPath s = new GeneralPath();
        s.moveTo(w * .50, h * .03);
        s.lineTo(w * .95, h * .18);
        s.lineTo(w * .92, h * .65);
        s.quadTo(w * .75, h * .88, w * .50, h * .97);
        s.quadTo(w * .25, h * .88, w * .08, h * .65);
        s.lineTo(w * .05, h * .18);
        s.closePath();

        g.setPaint(new GradientPaint(0, 0, new Color(0x00BCD4), w, h, new Color(0x006699)));
        g.fill(s);
        g.setColor(new Color(0x00E5FF));
        g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(s);

        double sx = 0.70, sy = 0.70;
        double ox = w * (1 - sx) / 2, oy = h * (1 - sy) / 2 + h * 0.04;
        AffineTransform af = new AffineTransform();
        af.translate(ox, oy);
        af.scale(sx, sy);
        g.setColor(new Color(0x1A2B3C));
        g.fill(s.createTransformedShape(af));

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial Black", Font.BOLD, (int) (h * 0.24)));
        FontMetrics fm = g.getFontMetrics();
        String top = "GY";
        g.drawString(top, (w - fm.stringWidth(top)) / 2, (int) (h * 0.50));

        g.setColor(COLOR_CYAN);
        g.setFont(new Font("Arial Black", Font.BOLD, (int) (h * 0.18)));
        fm = g.getFontMetrics();
        String bot = "iY";
        g.drawString(bot, (w - fm.stringWidth(bot)) / 2, (int) (h * 0.69));

        g.setColor(COLOR_CYAN);
        g.setStroke(new BasicStroke(1.5f));
        int[][] nodes = {
                {(int)(w*.50),(int)(h*.14)},
                {(int)(w*.28),(int)(h*.24)},{(int)(w*.72),(int)(h*.24)},
                {(int)(w*.18),(int)(h*.46)},{(int)(w*.82),(int)(h*.46)}
        };
        g.drawLine(nodes[0][0],nodes[0][1],nodes[1][0],nodes[1][1]);
        g.drawLine(nodes[0][0],nodes[0][1],nodes[2][0],nodes[2][1]);
        g.drawLine(nodes[1][0],nodes[1][1],nodes[3][0],nodes[3][1]);
        g.drawLine(nodes[2][0],nodes[2][1],nodes[4][0],nodes[4][1]);
        for (int[] n : nodes) g.fillOval(n[0]-5,n[1]-5,10,10);

        g.dispose();
        return new ImageIcon(img);
    }

    private ImageIcon personIcon(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(COLOR_PLACEHOLDER);
        g.fillOval(w / 2 - 5, 0, 10, 10);
        g.fillArc(0, 12, w, 12, 0, 180);
        g.dispose();
        return new ImageIcon(img);
    }

    private ImageIcon lockIcon(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(COLOR_PLACEHOLDER);
        g.setStroke(new BasicStroke(2f));
        g.drawArc(4, 0, w - 8, 12, 0, 180);
        g.fillRoundRect(0, 9, w, h - 9, 4, 4);
        g.setColor(Color.WHITE);
        g.fillOval(w / 2 - 2, 13, 5, 5);
        g.dispose();
        return new ImageIcon(img);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(DyjigLoginForm::new);
    }
}