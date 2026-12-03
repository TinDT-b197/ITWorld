package client.view.main;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class NotificationPanel extends JPanel {
    private final JPanel listContainer;
    private final List<String> notifications = new ArrayList<>();

    public NotificationPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(241, 245, 249));

        // Header
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Color.WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(226, 232, 240)),
                new EmptyBorder(14, 24, 14, 24)
        ));

        JLabel lblTitle = new JLabel("Thông báo hoạt động");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTitle.setForeground(new Color(15, 23, 42));
        topBar.add(lblTitle, BorderLayout.WEST);

        JButton btnClear = new JButton("Xóa tất cả");
        btnClear.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnClear.setForeground(new Color(71, 85, 105));
        btnClear.setBackground(new Color(241, 245, 249));
        btnClear.setBorder(new EmptyBorder(7, 12, 7, 12));
        btnClear.setFocusPainted(false);
        btnClear.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnClear.addActionListener(e -> {
            notifications.clear();
            renderList();
        });
        topBar.add(btnClear, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Danh sách thông báo
        listContainer = new JPanel();
        listContainer.setLayout(new BoxLayout(listContainer, BoxLayout.Y_AXIS));
        listContainer.setOpaque(false);
        listContainer.setBorder(new EmptyBorder(20, 24, 20, 24));

        JScrollPane scroll = new JScrollPane(listContainer);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        renderList();
    }

    public void addNotification(String content) {
        String time = new SimpleDateFormat("HH:mm").format(new Date());
        notifications.add(0, "[" + time + "] " + content);
        renderList();
    }

    private void renderList() {
        listContainer.removeAll();
        if (notifications.isEmpty()) {
            JLabel empty = new JLabel("Chưa có thông báo mới nào.");
            empty.setFont(new Font("Segoe UI", Font.ITALIC, 13));
            empty.setForeground(new Color(100, 116, 139));
            listContainer.add(empty);
        } else {
            for (String item : notifications) {
                JPanel card = new JPanel(new BorderLayout());
                card.setBackground(Color.WHITE);
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(226, 232, 240), 1, true),
                        new EmptyBorder(12, 16, 12, 16)
                ));
                card.setMaximumSize(new Dimension(800, 56));

                JLabel lbl = new JLabel(item);
                lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                lbl.setForeground(new Color(30, 41, 59));
                card.add(lbl, BorderLayout.CENTER);

                listContainer.add(card);
                listContainer.add(Box.createVerticalStrut(10));
            }
        }
        listContainer.revalidate();
        listContainer.repaint();
    }
}