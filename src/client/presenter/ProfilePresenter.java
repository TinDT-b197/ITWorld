package client.presenter;

import client.network.ClientNetworkService;
import client.view.network_ui.DevNetworkPanel;
import client.view.profile.ProfilePanel;
import model.UserProfile;

import javax.swing.*;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.util.List;

/**
 * Tầng Presenter điều phối logic Phân hệ Hồ sơ Lập trình viên & Mạng lưới Dev Network
 */
public class ProfilePresenter {
    private final String currentUsername;
    private final ObjectOutputStream out;

    private ProfilePanel profilePanel;
    private DevNetworkPanel devNetworkPanel;

    public ProfilePresenter(String currentUsername, ObjectOutputStream out) {
        this.currentUsername = currentUsername;
        this.out = out;
    }

    public void setViews(ProfilePanel profilePanel, DevNetworkPanel devNetworkPanel) {
        this.profilePanel = profilePanel;
        this.devNetworkPanel = devNetworkPanel;
    }

    public void loadProfile(String targetUsername) {
        try {
            ClientNetworkService.requestProfile(out, currentUsername, targetUsername);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void updateProfile(UserProfile profile) {
        try {
            ClientNetworkService.updateProfile(out, currentUsername, profile);
        } catch (IOException e) {
            e.printStackTrace();
            if (profilePanel != null) {
                JOptionPane.showMessageDialog(profilePanel, "Lỗi cập nhật hồ sơ: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public void toggleFollow(String targetUser) {
        try {
            ClientNetworkService.toggleFollow(out, currentUsername, targetUser);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void loadDevList() {
        try {
            ClientNetworkService.requestDevList(out, currentUsername);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void onProfileReceived(UserProfile profile) {
        SwingUtilities.invokeLater(() -> {
            if (profilePanel != null) {
                profilePanel.setProfile(profile);
            }
        });
    }

    public void onProfileUpdated(UserProfile profile) {
        SwingUtilities.invokeLater(() -> {
            if (profilePanel != null) {
                profilePanel.setProfile(profile);
                JOptionPane.showMessageDialog(profilePanel, "Hồ sơ của bạn đã được cập nhật thành công!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            }
        });
    }

    public void onDevListReceived(List<UserProfile> devs) {
        if (devs != null) {
            for (UserProfile d : devs) {
                client.config.UITheme.AvatarPanel.cacheAvatar(d.getUsername(), d.getAvatarBytes());
            }
        }
        SwingUtilities.invokeLater(() -> {
            if (devNetworkPanel != null) {
                devNetworkPanel.setDevList(devs);
            }
        });
    }

    public void onFollowUpdated(String targetUser, boolean isFollowing) {
        SwingUtilities.invokeLater(() -> {
            loadDevList();
            loadProfile(targetUser);
        });
    }
}
