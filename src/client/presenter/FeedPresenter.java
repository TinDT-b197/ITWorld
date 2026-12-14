package client.presenter;

import client.network.ClientNetworkService;
import client.view.feed.FeedPanel;
import model.Comment;
import model.Post;

import javax.swing.*;
import java.io.ObjectOutputStream;
import java.util.List;
import java.util.UUID;

public class FeedPresenter {
    private final String myUsername;
    private final ObjectOutputStream out;
    private FeedPanel view;
    private boolean currentFollowingFilter = false;

    public FeedPresenter(String myUsername, ObjectOutputStream out) {
        this.myUsername = myUsername;
        this.out = out;
    }

    public void setView(FeedPanel view) {
        this.view = view;
    }

    public void loadFeed(boolean followingOnly) {
        this.currentFollowingFilter = followingOnly;
        try {
            ClientNetworkService.requestFeed(out, myUsername, followingOnly);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void createPost(Post post) {
        try {
            ClientNetworkService.createPost(out, myUsername, post);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void toggleLike(String postId) {
        try {
            ClientNetworkService.toggleLike(out, myUsername, postId);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void addComment(String postId, String content) {
        if (content == null || content.trim().isEmpty()) return;
        try {
            Comment cmt = new Comment(UUID.randomUUID().toString(), postId, myUsername, content.trim());
            ClientNetworkService.addComment(out, myUsername, cmt);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void onFeedReceived(List<Post> posts) {
        if (view != null) {
            SwingUtilities.invokeLater(() -> view.setPosts(posts));
        }
    }

    public void onPostCreated(Post post) {
        loadFeed(currentFollowingFilter);
    }

    public void onLikeUpdated(String postId, boolean isLiked) {
        if (view != null) {
            SwingUtilities.invokeLater(() -> view.updatePostLike(postId, isLiked));
        }
    }

    public void onCommentAdded(Comment comment) {
        if (view != null && comment != null) {
            SwingUtilities.invokeLater(() -> view.updatePostComment(comment));
        }
    }

    public void deleteComment(String postId, String commentId) {
        try {
            ClientNetworkService.deleteComment(out, myUsername, postId, commentId);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void onCommentDeleted(String postId, String commentId) {
        if (view != null) {
            SwingUtilities.invokeLater(() -> view.removePostComment(postId, commentId));
        }
    }
}