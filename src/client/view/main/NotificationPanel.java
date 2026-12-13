package client.view.main;

import client.config.UITheme;
import model.Notification;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.function.Consumer;

public class NotificationPanel extends JPanel {
    private final JPanel listContainer;
    private final List<Notification> notifications = new ArrayList<>();
    private final Consumer<String> onNotificationClicked;
    private final Runnable onClearAllClicked;

    public NotificationPanel(Consumer<String> onNotificationClicked, Runnable onClearAllClicked) {
        this.onNotificationClicked = onNotificationClicked;
        this.onClearAllClicked = onClearAllClicked;
        setLayout(new BorderLayout());
        setBackground(new Color(241, 245, 249));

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
            if (onClearAllClicked != null) onClearAllClicked.run();
        });
        topBar.add(btnClear, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        listContainer = new JPanel();
        listContainer.setLayout(new BoxLayout(listContainer, BoxLayout.Y_AXIS));
        listContainer.setOpaque(false);
        listContainer.setBorder(new EmptyBorder(20, 24, 20, 24));

        JScrollPane scroll = new JScrollPane(listContainer);
        UITheme.configureSmoothScroll(scroll);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        renderList();
    }

    public void setNotifications(List<Notification> list) {
        notifications.clear();
        if (list != null) {
            notifications.addAll(list);
        }
        renderList();
    }

    public void addNotification(Notification notif) {
        if (notif != null) {
            notifications.add(0, notif);
            renderList();
        }
    }

    public void markAllAsReadLocally() {
        for (Notification n : notifications) {
            n.setRead(true);
        }
        renderList();
    }

    public static String formatRelativeTime(long createdAtMillis) {
        long diffSeconds = Math.max(0, (System.currentTimeMillis() - createdAtMillis) / 1000);
        if (diffSeconds < 60) return "Vừa xong";
        long minutes = diffSeconds / 60;
        if (minutes < 60) return minutes + " phút trước";
        long hours = minutes / 60;
        if (hours < 24) return hours + " giờ trước";
        long days = hours / 24;
        if (days < 7) return days + " ngày trước";
        long weeks = days / 7;
        if (weeks < 4) return weeks + " tuần trước";
        return new SimpleDateFormat("dd/MM/yyyy").format(new Date(createdAtMillis));
    }

    public void renderList() {
        listContainer.removeAll();
        if (notifications.isEmpty()) {
            JLabel empty = new JLabel("Chưa có thông báo mới nào.");
            empty.setFont(new Font("Segoe UI", Font.ITALIC, 13));
            empty.setForeground(new Color(100, 116, 139));
            listContainer.add(empty);
        } else {
            for (Notification item : notifications) {
                JPanel card = new JPanel(new BorderLayout(12, 0));
                Color normalBg = item.isRead() ? Color.WHITE : new Color(239, 246, 255);
                Color hoverBg = new Color(219, 234, 254);

                card.setBackground(normalBg);
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(item.isRead() ? new Color(226, 232, 240) : new Color(147, 197, 253), 1, true),
                        new EmptyBorder(12, 16, 12, 16)
                ));
                card.setMaximumSize(new Dimension(820, 58));
                card.setCursor(new Cursor(Cursor.HAND_CURSOR));

                JLabel lbl = new JLabel(item.getContent());
                lbl.setFont(new Font("Segoe UI", item.isRead() ? Font.PLAIN : Font.BOLD, 13));
                lbl.setForeground(new Color(15, 23, 42));

                String timeAgo = formatRelativeTime(item.getCreatedAtMillis());
                JLabel lblRight = new JLabel(timeAgo + "  •  Xem chi tiết →");
                lblRight.setFont(new Font("Segoe UI", Font.BOLD, 11));
                lblRight.setForeground(new Color(37, 99, 235));

                card.add(lbl, BorderLayout.CENTER);
                card.add(lblRight, BorderLayout.EAST);

                card.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        card.setBackground(hoverBg);
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        card.setBackground(item.isRead() ? Color.WHITE : new Color(239, 246, 255));
                    }

                    @Override
                    public void mouseClicked(MouseEvent e) {
                        item.setRead(true);
                        renderList();
                        if (onNotificationClicked != null && item.getTargetAction() != null && !item.getTargetAction().isEmpty()) {
                            onNotificationClicked.accept(item.getTargetAction());
                        }
                    }
                });

                listContainer.add(card);
                listContainer.add(Box.createVerticalStrut(10));
            }
        }
        listContainer.revalidate();
        listContainer.repaint();
    }
}