package client.view.profile;

import client.config.UITheme.AvatarPanel;
import model.UserProfile;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.function.Consumer;

public class EditProfileDialog extends JDialog {
    private byte[] selectedAvatarBytes;

    public EditProfileDialog(Frame owner, UserProfile currentProfile, Consumer<UserProfile> onSave) {
        super(owner, "Chỉnh sửa Hồ sơ Lập trình viên", true);
        this.selectedAvatarBytes = currentProfile.getAvatarBytes();

        setSize(520, 620);
        setLocationRelativeTo(owner);
        setResizable(false);

        JPanel main = new JPanel(new BorderLayout(0, 14));
        main.setBackground(Color.WHITE);
        main.setBorder(new EmptyBorder(20, 24, 20, 24));

        // 1. Khu vực chọn Avatar
        JPanel avatarSection = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        avatarSection.setOpaque(false);

        AvatarPanel previewAvatar = new AvatarPanel(currentProfile.getUsername(), 72, false);
        if (selectedAvatarBytes != null) {
            previewAvatar.setAvatarBytes(selectedAvatarBytes);
        }

        JPanel avatarBtns = new JPanel();
        avatarBtns.setLayout(new BoxLayout(avatarBtns, BoxLayout.Y_AXIS));
        avatarBtns.setOpaque(false);

        JLabel lblAvatarHint = new JLabel("Ảnh đại diện (JPG, PNG - tối ưu 256x256px)");
        lblAvatarHint.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblAvatarHint.setForeground(new Color(100, 116, 139));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        btnRow.setOpaque(false);

        JButton btnChooseImg = new JButton("Chọn ảnh từ máy...");
        btnChooseImg.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnChooseImg.setForeground(new Color(37, 99, 235));
        btnChooseImg.setBackground(new Color(239, 246, 255));
        btnChooseImg.setBorder(new EmptyBorder(6, 12, 6, 12));
        btnChooseImg.setFocusPainted(false);
        btnChooseImg.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnChooseImg.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Chọn ảnh đại diện");
            chooser.setFileFilter(new FileNameExtensionFilter("Hình ảnh (PNG, JPG, JPEG)", "png", "jpg", "jpeg"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File f = chooser.getSelectedFile();
                byte[] resized = resizeImageToJpegBytes(f, 256);
                if (resized != null) {
                    this.selectedAvatarBytes = resized;
                    previewAvatar.setAvatarBytes(resized);
                } else {
                    JOptionPane.showMessageDialog(this, "Không thể đọc tệp ảnh này!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        JButton btnRemoveImg = new JButton("Xóa ảnh");
        btnRemoveImg.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnRemoveImg.setForeground(new Color(100, 116, 139));
        btnRemoveImg.setBackground(new Color(241, 245, 249));
        btnRemoveImg.setBorder(new EmptyBorder(6, 10, 6, 10));
        btnRemoveImg.setFocusPainted(false);
        btnRemoveImg.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRemoveImg.addActionListener(e -> {
            this.selectedAvatarBytes = null;
            previewAvatar.setAvatarBytes(null);
        });

        btnRow.add(btnChooseImg);
        btnRow.add(btnRemoveImg);
        avatarBtns.add(lblAvatarHint);
        avatarBtns.add(btnRow);

        avatarSection.add(previewAvatar);
        avatarSection.add(avatarBtns);
        main.add(avatarSection, BorderLayout.NORTH);

        // 2. Form thông tin cá nhân
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);

        JTextField txtFullName = createStyledField(currentProfile.getFullName());
        String[] levels = {"Intern / Student", "Junior Developer", "Middle Developer", "Senior Backend Engineer", "Fullstack Developer", "DevOps / Cloud Engineer", "Solution Architect", "Tech Lead"};
        JComboBox<String> cbLevel = new JComboBox<>(levels);
        cbLevel.setEditable(true);
        cbLevel.setSelectedItem(currentProfile.getItLevel());
        cbLevel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cbLevel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        cbLevel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtTech = createStyledField(currentProfile.getTechStack());
        JTextField txtGit = createStyledField(currentProfile.getGithubUrl());

        JTextArea txtBio = new JTextArea(currentProfile.getBio(), 3, 20);
        txtBio.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtBio.setLineWrap(true);
        txtBio.setWrapStyleWord(true);
        JScrollPane bioScroll = new JScrollPane(txtBio);
        bioScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(createLabel("Họ và tên hiển thị"));
        form.add(txtFullName);
        form.add(Box.createVerticalStrut(10));

        form.add(createLabel("Trình độ / Vị trí công việc"));
        form.add(cbLevel);
        form.add(Box.createVerticalStrut(10));

        form.add(createLabel("Tech Stack (cách nhau bởi dấu phẩy)"));
        form.add(txtTech);
        form.add(Box.createVerticalStrut(10));

        form.add(createLabel("Liên kết GitHub"));
        form.add(txtGit);
        form.add(Box.createVerticalStrut(10));

        form.add(createLabel("Giới thiệu bản thân (Bio)"));
        form.add(bioScroll);

        main.add(form, BorderLayout.CENTER);

        // 3. Nút Lưu / Hủy
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);

        JButton btnCancel = new JButton("Hủy");
        btnCancel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnCancel.setBackground(new Color(241, 245, 249));
        btnCancel.setBorder(new EmptyBorder(8, 16, 8, 16));
        btnCancel.setFocusPainted(false);
        btnCancel.addActionListener(e -> dispose());

        JButton btnSave = new JButton("Lưu thay đổi");
        btnSave.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnSave.setForeground(Color.WHITE);
        btnSave.setBackground(new Color(37, 99, 235));
        btnSave.setBorder(new EmptyBorder(8, 20, 8, 20));
        btnSave.setFocusPainted(false);
        btnSave.addActionListener(e -> {
            currentProfile.setFullName(txtFullName.getText().trim());
            currentProfile.setItLevel(cbLevel.getSelectedItem() != null ? cbLevel.getSelectedItem().toString().trim() : "Developer");
            currentProfile.setTechStack(txtTech.getText().trim());
            currentProfile.setGithubUrl(txtGit.getText().trim());
            currentProfile.setBio(txtBio.getText().trim());
            currentProfile.setAvatarBytes(selectedAvatarBytes);

            AvatarPanel.cacheAvatar(currentProfile.getUsername(), selectedAvatarBytes);
            if (onSave != null) onSave.accept(currentProfile);
            dispose();
        });

        footer.add(btnCancel);
        footer.add(btnSave);
        main.add(footer, BorderLayout.SOUTH);

        setContentPane(main);
    }

    private JLabel createLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(new Color(51, 65, 85));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        lbl.setBorder(new EmptyBorder(0, 0, 4, 0));
        return lbl;
    }

    private JTextField createStyledField(String value) {
        JTextField tf = new JTextField(value);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        tf.setAlignmentX(Component.LEFT_ALIGNMENT);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225), 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        return tf;
    }

    private byte[] resizeImageToJpegBytes(File file, int maxSize) {
        try {
            BufferedImage src = ImageIO.read(file);
            if (src == null) return null;
            int w = src.getWidth();
            int h = src.getHeight();
            double scale = Math.min((double) maxSize / w, (double) maxSize / h);
            if (scale > 1.0) scale = 1.0;
            int nw = Math.max(1, (int) (w * scale));
            int nh = Math.max(1, (int) (h * scale));

            BufferedImage outImg = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = outImg.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, nw, nh);
            g2.drawImage(src, 0, 0, nw, nh, null);
            g2.dispose();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(outImg, "jpg", baos);
            return baos.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }
}