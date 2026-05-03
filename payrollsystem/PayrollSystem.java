package cc103.payrollsystem;

import javax.swing.*;

public class PayrollSystem {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            
            // ── DEV MODE: jump straight to a panel (comment out when done) ──
            
            /* JFrame f = new JFrame("Test - AdminPayroll");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setSize(1200, 700);
            f.add(new AdminPayroll());
            f.setLocationRelativeTo(null);
            f.setVisible(true);
            
            */
            
            // ── PRODUCTION MODE: normal login (uncomment when done) ──
            new DyjigLoginForm();

        });
    }
}