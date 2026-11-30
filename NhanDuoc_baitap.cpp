#include <iostream>
#include <vector>
#include <algorithm>

using namespace std;

struct Node {
    int data;
    Node* left;
    Node* right;

    Node(int value) {
        data = value;
        left = NULL;
        right = NULL;
    }
};

Node* insert(Node* root, int value) {
    if (root == NULL) {
        return new Node(value);
    }
    if (value < root->data) {
        root->left = insert(root->left, value);
    } else {
        root->right = insert(root->right, value);
    }
    return root;
}

void inOrder(Node* root) {
    if (root == NULL) return;
    inOrder(root->left);
    cout << root->data << " ";
    inOrder(root->right);
}

void preOrder(Node* root) {
    if (root == NULL) return;
    cout << root->data << " ";
    preOrder(root->left);
    preOrder(root->right);
}

void postOrder(Node* root) {
    if (root == NULL) return;
    postOrder(root->left);
    postOrder(root->right);
    cout << root->data << " ";
}

void deleteTree(Node* root) {
    if (root == NULL) return;
    deleteTree(root->left);
    deleteTree(root->right);
    delete root;
}

int countOdd(Node* root) {
    if (root == NULL) return 0;
    return (root->data % 2 != 0) + countOdd(root->left) + countOdd(root->right);
}

int countLeaf(Node* root) {
    if (root == NULL) return 0;
    if (root->left == NULL && root->right == NULL) return 1;
    return countLeaf(root->left) + countLeaf(root->right);
}

int countOneChild(Node* root) {
    if (root == NULL) return 0;
    int oneChild = ((root->left == NULL) ^ (root->right == NULL)) ? 1 : 0;
    return oneChild + countOneChild(root->left) + countOneChild(root->right);
}

int countTwoChildren(Node* root) {
    if (root == NULL) return 0;
    int twoChildren = (root->left != NULL && root->right != NULL) ? 1 : 0;
    return twoChildren + countTwoChildren(root->left) + countTwoChildren(root->right);
}

int treeHeight(Node* root) {
    if (root == NULL) return -1;
    return max(treeHeight(root->left), treeHeight(root->right)) + 1;
}

void runTestCase(const string& name, const vector<int>& sequence) {
    cout << "\n--- " << name << " ---" << endl;
    cout << "Input sequence: ";
    for (int v : sequence) cout << v << " ";
    cout << endl;

    Node* root = NULL;
    for (int v : sequence) {
        root = insert(root, v);
    }

    cout << "InOrder:   "; inOrder(root); cout << endl;
    cout << "PreOrder:  "; preOrder(root); cout << endl;
    cout << "PostOrder: "; postOrder(root); cout << endl;

    cout << "Number of odd nodes:        " << countOdd(root) << endl;
    cout << "Number of leaf nodes:       " << countLeaf(root) << endl;
    cout << "Number of node had 1 child: " << countOneChild(root) << endl;
    cout << "number of node had 2 child: " << countTwoChildren(root) << endl;
    cout << "Height of tree:             " << treeHeight(root) << endl;

    deleteTree(root);
}

int main() {
    runTestCase("Test Case (Image-based Tree)", {8, 3, 1, 6, 4, 7, 10, 14, 13});
    return 0;
}
