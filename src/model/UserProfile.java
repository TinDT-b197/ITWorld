package model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class UserProfile implements Serializable {
    private static final long serialVersionUID = 1L;

    private String username;
    private String fullName;
    private String itLevel;
    private String bio;
    private String techStack;
    private String githubUrl;
    private byte[] avatarBytes;

    private int postsCount;
    private int followersCount;
    private int followingCount;
    private boolean isFollowing;
    private boolean isFollowedBy;
    private boolean isFriend;

    private List<Post> userPosts = new ArrayList<>();
    private List<UserProfile> followersList = new ArrayList<>();
    private List<UserProfile> followingList = new ArrayList<>();

    public UserProfile(String username) {
        this.username = username;
        this.fullName = username;
        this.itLevel = "Junior Developer";
        this.bio = "";
        this.techStack = "Java, MySQL, Git";
        this.githubUrl = "https://github.com/" + username;
    }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName != null ? fullName : username; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getItLevel() { return itLevel != null ? itLevel : "Developer"; }
    public void setItLevel(String itLevel) { this.itLevel = itLevel; }

    public String getBio() { return bio != null ? bio : ""; }
    public void setBio(String bio) { this.bio = bio; }

    public String getTechStack() { return techStack != null ? techStack : ""; }
    public void setTechStack(String techStack) { this.techStack = techStack; }

    public List<String> getTechStackList() {
        if (techStack == null || techStack.trim().isEmpty()) return new ArrayList<>();
        List<String> list = new ArrayList<>();
        for (String s : techStack.split(",")) {
            if (!s.trim().isEmpty()) list.add(s.trim());
        }
        return list;
    }

    public String getGithubUrl() { return githubUrl != null ? githubUrl : ""; }
    public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }

    public byte[] getAvatarBytes() { return avatarBytes; }
    public void setAvatarBytes(byte[] avatarBytes) { this.avatarBytes = avatarBytes; }

    public int getPostsCount() { return postsCount; }
    public void setPostsCount(int postsCount) { this.postsCount = postsCount; }

    public int getFollowersCount() { return followersCount; }
    public void setFollowersCount(int followersCount) { this.followersCount = followersCount; }

    public int getFollowingCount() { return followingCount; }
    public void setFollowingCount(int followingCount) { this.followingCount = followingCount; }

    public boolean isFollowing() { return isFollowing; }
    public void setFollowing(boolean following) { isFollowing = following; }

    public boolean isFollowedBy() { return isFollowedBy; }
    public void setFollowedBy(boolean followedBy) { isFollowedBy = followedBy; }

    public boolean isFriend() { return isFriend; }
    public void setFriend(boolean friend) { isFriend = friend; }

    public List<Post> getUserPosts() { return userPosts; }
    public void setUserPosts(List<Post> userPosts) { this.userPosts = userPosts != null ? userPosts : new ArrayList<>(); }

    public List<UserProfile> getFollowersList() { return followersList; }
    public void setFollowersList(List<UserProfile> followersList) { this.followersList = followersList != null ? followersList : new ArrayList<>(); }

    public List<UserProfile> getFollowingList() { return followingList; }
    public void setFollowingList(List<UserProfile> followingList) { this.followingList = followingList != null ? followingList : new ArrayList<>(); }
}