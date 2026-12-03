package client.view.main;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ToastNotification extends JWindow {

    public static void showToast(JFrame parent, String title, String message) {
        SwingUtilities.invokeLater(() -> {
            ToastNotification toast = new ToastNotification(parent, title, message);
            toast.display();
        });
    }

    private ToastNotification(JFrame parent, String title, String message) {
        super(parent);
        setBackground(new Color(0, 0, 0, 0));

        JPanel card = new JPanel(new BorderLayout(12, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Đổ bóng nhẹ + Nền trắng
                g2.setColor(new Color(15, 23, 42, 30));
                g2.fillRoundRect(3, 4, getWidth() - 6, getHeight() - 6, 14, 14);

                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 4, 14, 14);

                // Viền xanh dương nhấn bên trái
                g2.setColor(new Color(37, 99, 235));
                g2.fillRoundRect(0, 0, 6, getHeight() - 4, 6, 6);

                g2.setColor(new Color(203, 213, 225));
                g2.drawRoundRect(0, 0, getWidth() - 5, getHeight() - 5, 14, 14);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(12, 16, 14, 16));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTitle.setForeground(new Color(37, 99, 235));

        JLabel lblMsg = new JLabel("<html><body style='width: 240px;'>" + message + "</body></html>");
        lblMsg.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblMsg.setForeground(new Color(30, 41, 59));

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(lblMsg, BorderLayout.CENTER);

        setContentPane(card);
        pack();

        // Đặt vị trí ở góc dưới bên phải của cửa sổ chính ITWorldMainFrame
        if (parent != null && parent.isShowing()) {
            Point parentLoc = parent.getLocationOnScreen();
            int x = parentLoc.x + parent.getWidth() - getWidth() - 24;
            int y = parentLoc.y + parent.getHeight() - getHeight() - 24;
            setLocation(x, y);
        }
    }

    private void display() {
        setVisible(true);
        // Tự động đóng sau 4 giây
        Timer timer = new Timer(4000, e -> {
            setVisible(false);
            dispose();
        });
        timer.setRepeats(false);
        timer.start();
    }
}