#include <iostream>
#include <vector>

using namespace std;

// Hàm in ra t?p con d?a trên "du?ng di" (m?ng X)
void printSubset(const vector<int>& A, const vector<int>& X) {
    cout << "{ ";
    bool empty = true;
    for (int i = 0; i < X.size(); ++i) {
        if (X[i] == 1) {
            cout << A[i] << " ";
            empty = false;
        }
    }
    if (empty) cout << "Ø "; // In ký hi?u t?p r?ng n?u không có ph?n t? nào
    cout << "}\n";
}

// Hàm quay lui (Backtracking) duy?t so d? hình cây
void Try(int i, const vector<int>& A, vector<int>& X) {
    int n = A.size();
    
    // N?u i == n, nghia là dã di t? g?c d?n lá (d? n quy?t d?nh)
    if (i == n) {
        printSubset(A, X);
        return;
    }

    // Nhánh di th? 1: KHÔNG ch?n ph?n t? A[i] (X[i] = 0)
    X[i] = 0;
    Try(i + 1, A, X); // Ði ti?p xu?ng t?ng i+1

    // Nhánh di th? 2: CH?N ph?n t? A[i] (X[i] = 1)
    X[i] = 1;
    Try(i + 1, A, X); // Ði ti?p xu?ng t?ng i+1
}

int main() {
    // T?p h?p A ban d?u
    vector<int> A = {1, 2, 3};
    int n = A.size();
    
    // M?ng X dùng d? luu v?t du?ng di (0 ho?c 1)
    vector<int> X(n, 0);

    cout << "Cac tap con cua A = {1, 2, 3} la:\n";
    // B?t d?u duy?t t? t?ng 0 (ph?n t? d?u tiên)
    Try(0, A, X);

    return 0;
}
