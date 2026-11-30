package client.presenter;

import client.network.ClientNetworkService;
import client.view.feed.FeedPanel;
import model.Comment;
import model.Post;

import javax.swing.*;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.util.List;
import java.util.UUID;

/**
 * Tầng Presenter điều phối logic Phân hệ Bảng tin công nghệ (Newsfeed & Code Snippets)
 */
public class FeedPresenter {
    private final String currentUsername;
    private final ObjectOutputStream out;
    private FeedPanel view;

    public FeedPresenter(String currentUsername, ObjectOutputStream out) {
        this.currentUsername = currentUsername;
        this.out = out;
    }

    public void setView(FeedPanel view) {
        this.view = view;
    }

    public void loadFeed(boolean followingOnly) {
        try {
            ClientNetworkService.requestFeed(out, currentUsername, followingOnly);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void createPost(Post post) {
        try {
            ClientNetworkService.createPost(out, currentUsername, post);
        } catch (IOException e) {
            e.printStackTrace();
            if (view != null) {
                JOptionPane.showMessageDialog(view, "Không thể gửi bài viết lên máy chủ: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public void toggleLike(String postId) {
        try {
            ClientNetworkService.toggleLike(out, currentUsername, postId);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void addComment(String postId, String content) {
        String cmtId = "cmt_" + UUID.randomUUID().toString().substring(0, 8);
        Comment cmt = new Comment(cmtId, postId, currentUsername, content);
        try {
            ClientNetworkService.addComment(out, currentUsername, cmt);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void onFeedReceived(List<Post> posts) {
        SwingUtilities.invokeLater(() -> {
            if (view != null) {
                view.setPosts(posts);
            }
        });
    }

    public void onPostCreated(Post post) {
        SwingUtilities.invokeLater(() -> {
            if (view != null) {
                view.resetFilterAndRefresh();
                JOptionPane.showMessageDialog(view,
                        "Bài viết của bạn đã được đăng tải thành công lên Bảng tin IT World!",
                        "Đăng bài thành công",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        });
    }

    public void onLikeUpdated(String postId, boolean isLiked) {
        SwingUtilities.invokeLater(() -> loadFeed(false));
    }

    public void onCommentAdded(Comment comment) {
        SwingUtilities.invokeLater(() -> loadFeed(false));
    }
}
