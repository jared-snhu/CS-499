//============================================================================
// Name        : Benchmark.cpp
// Author      : Jared Reiman
// Description : Compares the original course tree (courses added one at a
//               time) with the new balanced tree (sorted, then built from
//               the middle). Times loading and searching for different
//               numbers of courses in random and sorted order.
//============================================================================

#include <algorithm>
#include <chrono>
#include <iomanip>
#include <iostream>
#include <random>
#include <string>
#include <vector>

using namespace std;
using namespace std::chrono;

struct Node {
    string courseNum;
    Node* left;
    Node* right;

    Node(const string& num) {
        courseNum = num;
        left = nullptr;
        right = nullptr;
    }
};

//============================================================================
// Original method: add courses one at a time in file order
//============================================================================

Node* buildOriginal(const vector<string>& courses) {
    Node* root = nullptr;
    for (const string& num : courses) {
        Node* newNode = new Node(num);
        if (root == nullptr) {
            root = newNode;
            continue;
        }
        Node* curr = root;
        while (true) {
            if (num < curr->courseNum) {
                if (curr->left == nullptr) { curr->left = newNode; break; }
                curr = curr->left;
            }
            else {
                if (curr->right == nullptr) { curr->right = newNode; break; }
                curr = curr->right;
            }
        }
    }
    return root;
}

//============================================================================
// New method: sort, then build from the middle
//============================================================================

Node* buildFromMiddle(const vector<string>& sorted, int start, int end) {
    if (start > end) {
        return nullptr;
    }
    int middle = (start + end) / 2;
    Node* node = new Node(sorted[middle]);
    node->left = buildFromMiddle(sorted, start, middle - 1);
    node->right = buildFromMiddle(sorted, middle + 1, end);
    return node;
}

Node* buildBalanced(vector<string> courses) {
    sort(courses.begin(), courses.end());
    return buildFromMiddle(courses, 0, (int)courses.size() - 1);
}

//============================================================================
// Helpers (written without recursion so a very tall tree can't crash them)
//============================================================================

bool search(Node* root, const string& num) {
    Node* curr = root;
    while (curr != nullptr) {
        if (num == curr->courseNum) return true;
        curr = (num < curr->courseNum) ? curr->left : curr->right;
    }
    return false;
}

// Count the levels in the tree
int height(Node* root) {
    if (root == nullptr) return 0;
    vector<Node*> level = { root };
    int levels = 0;
    while (!level.empty()) {
        levels++;
        vector<Node*> next;
        for (Node* node : level) {
            if (node->left != nullptr) next.push_back(node->left);
            if (node->right != nullptr) next.push_back(node->right);
        }
        level = next;
    }
    return levels;
}

void deleteTree(Node* root) {
    vector<Node*> stack;
    if (root != nullptr) stack.push_back(root);
    while (!stack.empty()) {
        Node* node = stack.back();
        stack.pop_back();
        if (node->left != nullptr) stack.push_back(node->left);
        if (node->right != nullptr) stack.push_back(node->right);
        delete node;
    }
}

//============================================================================
// Test data and timing
//============================================================================

// Make course numbers like CSCI00001, CSCI00002, ...
vector<string> makeCourses(int count, bool sortedOrder) {
    vector<string> courses;
    for (int i = 1; i <= count; i++) {
        string num = to_string(i);
        courses.push_back("CSCI" + string(5 - num.length(), '0') + num);
    }
    if (!sortedOrder) {
        mt19937 random(42);   // fixed seed so results can be repeated
        shuffle(courses.begin(), courses.end(), random);
    }
    return courses;
}

// Time one tree: how long to load it and to search for every course
void runTest(const string& method, const vector<string>& courses, bool balanced) {
    auto loadStart = high_resolution_clock::now();
    Node* root = balanced ? buildBalanced(courses) : buildOriginal(courses);
    auto loadEnd = high_resolution_clock::now();

    auto searchStart = high_resolution_clock::now();
    int found = 0;
    for (const string& num : courses) {
        if (search(root, num)) found++;
    }
    auto searchEnd = high_resolution_clock::now();

    double loadMs = duration<double, milli>(loadEnd - loadStart).count();
    double searchMs = duration<double, milli>(searchEnd - searchStart).count();

    cout << left << setw(10) << method
        << right << setw(8) << height(root)
        << setw(14) << fixed << setprecision(2) << loadMs
        << setw(16) << searchMs
        << setw(10) << found << endl;

    deleteTree(root);
}

int main() {
    vector<int> sizes = { 1000, 10000 };

    cout << "Course Tree Benchmark: Original vs. Balanced" << endl;
    cout << "(times in milliseconds; search = looking up every course once)" << endl;

    for (int size : sizes) {
        for (bool sortedOrder : { false, true }) {
            vector<string> courses = makeCourses(size, sortedOrder);
            cout << "\n" << size << " courses, " << (sortedOrder ? "sorted" : "random")
                << " order" << endl;
            cout << left << setw(10) << "Tree" << right << setw(8) << "Height"
                << setw(14) << "Load (ms)" << setw(16) << "Search (ms)"
                << setw(10) << "Found" << endl;
            runTest("Original", courses, false);
            runTest("Balanced", courses, true);
        }
    }
    return 0;
}