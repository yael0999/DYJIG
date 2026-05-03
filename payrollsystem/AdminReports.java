package cc103.payrollsystem;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.sql.*;

public class AdminReports extends JPanel {

    private int currentYear = 2026;
    private double[] monthlyNetPay = new double[12];
    private final String[] MONTH_LABELS = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
                                            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
    private JLabel totalGrossLabel, totalDeductionsLabel, totalNetLabel;
    private JComboBox<Integer> yearCombo;
    private ChartCanvas chartCanvas;

    // Separate class for chart drawing to avoid any conflicts
    class ChartCanvas extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            
            // White background
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, w, h);
            
            // Chart area
            int left = 70;
            int right = 30;
            int top = 50;
            int bottom = 60;
            int chartW = w - left - right;
            int chartH = h - top - bottom;
            
            if (chartW <= 0 || chartH <= 0) return;
            
            // Find max value
            double maxVal = 0;
            for (double v : monthlyNetPay) if (v > maxVal) maxVal = v;
            if (maxVal == 0) maxVal = 1000000;
            
            // Draw grid lines
            g2.setColor(new Color(0xE0E0E0));
            for (int i = 0; i <= 5; i++) {
                int y = top + (int)(chartH * (1 - i/5.0));
                g2.drawLine(left, y, left + chartW, y);
            }
            
            // Y-axis labels
            g2.setColor(new Color(0x666666));
            g2.setFont(new Font("Arial", Font.PLAIN, 10));
            for (int i = 0; i <= 5; i++) {
                double val = maxVal * i / 5.0;
                int y = top + (int)(chartH * (1 - i/5.0));
                String label = val >= 1000 ? "$" + (int)(val/1000) + "k" : "$" + (int)val;
                g2.drawString(label, left - 40, y + 4);
            }
            
            // Draw bars
            int barCount = 12;
            int barW = (chartW / barCount) - 6;
            if (barW < 4) barW = 4;
            
            for (int i = 0; i < barCount; i++) {
                double val = monthlyNetPay[i];
                int barH = (int)((val / maxVal) * chartH);
                int x = left + i * (chartW / barCount) + 3;
                int y = top + chartH - barH;
                
                if (val > 0) {
                    g2.setColor(new Color(0x3498DB));
                    g2.fillRect(x, y, barW, barH);
                    
                    // Value on top
                    g2.setColor(new Color(0x2C3E50));
                    g2.setFont(new Font("Arial", Font.BOLD, 9));
                    String label = val >= 1000 ? "$" + (int)(val/1000) + "k" : "$" + (int)val;
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(label, x + (barW - fm.stringWidth(label))/2, y - 3);
                } else {
                    g2.setColor(new Color(0xCCCCCC));
                    g2.fillRect(x, top + chartH - 3, barW, 3);
                }
                
                // Month label
                g2.setColor(new Color(0x666666));
                g2.setFont(new Font("Arial", Font.PLAIN, 9));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(MONTH_LABELS[i], x + (barW - fm.stringWidth(MONTH_LABELS[i]))/2, top + chartH + 15);
            }
            
            // Axes
            g2.setColor(new Color(0x999999));
            g2.drawLine(left, top, left, top + chartH);
            g2.drawLine(left, top + chartH, left + chartW, top + chartH);
            
            // Title
            g2.setColor(new Color(0x2C3E50));
            g2.setFont(new Font("Arial", Font.BOLD, 14));
            String title = "Monthly Net Pay - " + currentYear;
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(title, (w - fm.stringWidth(title))/2, 25);
        }
    }

    public AdminReports() {
        setLayout(new BorderLayout());
        setBackground(AdminDashboard.C_BG);
        setBorder(BorderFactory.createEmptyBorder(25, 25, 25, 25));
        
        // Header
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));
        topPanel.setOpaque(false);
        
        JLabel title = new JLabel("Reports");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(AdminDashboard.C_TEXT);
        
        JLabel sub = new JLabel("Analytics and insights for your organization.");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(AdminDashboard.C_MUTED);
        
        topPanel.add(title);
        topPanel.add(Box.createVerticalStrut(5));
        topPanel.add(sub);
        topPanel.add(Box.createVerticalStrut(15));
        
        // Year selector
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controlPanel.setOpaque(false);
        
        Integer[] years = {2020, 2021, 2022, 2023, 2024, 2025, 2026, 2027, 2028, 2029, 2030};
        yearCombo = new JComboBox<>(years);
        yearCombo.setSelectedItem(currentYear);
        yearCombo.addActionListener(e -> {
            currentYear = (int) yearCombo.getSelectedItem();
            loadData();
        });
        
        JButton refreshBtn = new JButton("Refresh Chart");
        refreshBtn.addActionListener(e -> loadData());
        
        controlPanel.add(new JLabel("Year:"));
        controlPanel.add(yearCombo);
        controlPanel.add(Box.createHorizontalStrut(15));
        controlPanel.add(refreshBtn);
        
        topPanel.add(controlPanel);
        add(topPanel, BorderLayout.NORTH);
        
        // Summary Cards
        JPanel cardsPanel = new JPanel(new GridLayout(1, 3, 15, 0));
        cardsPanel.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 0));
        
        totalGrossLabel = new JLabel("$0");
        totalDeductionsLabel = new JLabel("$0");
        totalNetLabel = new JLabel("$0");
        
        cardsPanel.add(createCard("Total Gross (Annual)", totalGrossLabel, new Color(0x3498DB)));
        cardsPanel.add(createCard("Total Deductions (Annual)", totalDeductionsLabel, new Color(0xE74C3C)));
        cardsPanel.add(createCard("Total Net (Annual)", totalNetLabel, new Color(0x2ECC71)));
        
        cardsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        topPanel.add(cardsPanel);
        
        // Chart - SEPARATE panel with fixed size
        JPanel chartWrapper = new JPanel(new BorderLayout());
        chartWrapper.setBackground(Color.WHITE);
        chartWrapper.setBorder(BorderFactory.createLineBorder(new Color(0xE0E0E0), 1));
        
        chartCanvas = new ChartCanvas();
        chartCanvas.setPreferredSize(new Dimension(800, 280));
        chartWrapper.add(chartCanvas, BorderLayout.CENTER);
        
        add(chartWrapper, BorderLayout.CENTER);
        
        // Load initial data
        loadData();
    }
    
    private JPanel createCard(String title, JLabel valueLabel, Color color) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xE0E0E0), 1),
                BorderFactory.createEmptyBorder(15, 20, 15, 20)));
        
        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        titleLbl.setForeground(new Color(0x666666));
        
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        valueLabel.setForeground(color);
        
        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        
        return card;
    }
    
    private void loadData() {
        monthlyNetPay = new double[12];
        double totalGross = 0, totalDeductions = 0, totalNet = 0;

        try {
            String query = 
                "SELECT period_month, " +
                "SUM(gross_pay) as total_gross, " +
                "SUM(deductions) as total_deductions, " +
                "SUM(net_pay) as total_net " +
                "FROM payroll " +
                "WHERE period_year = ? AND status IN ('processed', 'paid') " +
                "GROUP BY period_month " +
                "ORDER BY period_month";

            PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(query);
            ps.setInt(1, currentYear);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                int month = rs.getInt("period_month");
                double gross = rs.getDouble("total_gross");
                double deductions = rs.getDouble("total_deductions");
                double net = rs.getDouble("total_net");
                
                monthlyNetPay[month - 1] = net;
                totalGross += gross;
                totalDeductions += deductions;
                totalNet += net;
            }

            rs.close();
            ps.close();

            totalGrossLabel.setText(String.format("$%,.0f", totalGross));
            totalDeductionsLabel.setText(String.format("$%,.0f", totalDeductions));
            totalNetLabel.setText(String.format("$%,.0f", totalNet));

            chartCanvas.repaint();

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading data: " + e.getMessage());
        }
    }
}