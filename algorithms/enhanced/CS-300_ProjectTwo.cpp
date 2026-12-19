//============================================================================
// Name        : CS-300_ProjectTwo.cpp
// Author      : Jared Reiman
// Version     : 2.0
// Description : ABCU course planner. Loads courses from a CSV file into a
//               balanced binary search tree, then prints the course list
//               or a single course with its prerequisites.
//============================================================================

#include <iostream>
#include <fstream>
#include <string>
#include <vector>
#include <algorithm>
#include <cctype>
#include <unordered_set>

using namespace std;

//============================================================================
// Global definitions
//============================================================================

struct Course {
    string courseNum;
    string courseName;
    vector<string> preReqs;
};

struct Node {
    Course course;
    Node* left;
    Node* right;

    Node(const Course& aCourse) {
        course = aCourse;
        left = nullptr;
        right = nullptr;
    }
};

//============================================================================
// CourseTree Class Definition
//============================================================================

class CourseTree {
private:
    Node* root;
    int courseCount;

    Node* buildBalanced(const vector<Course>& courses, int start, int end);
    int height(Node* node);

    void deleteTree(Node* node);
    void displayInOrder(Node* node);
    Node* findNode(const string& courseNum);
    void checkPrerequisites(Node* node, int& missingCount);

public:
    CourseTree();
    ~CourseTree();
    void ShowAllCourses();
    void FindCourse(const string& courseNum);
    void BuildBalanced(vector<Course>& courses);
    int Height();
    int Size();
    int CheckPrerequisites();
};

/*
 Create an empty tree
 */
CourseTree::CourseTree() {
    root = nullptr;
    courseCount = 0;
}

/*
 Free all memory when the tree is destroyed
 */
CourseTree::~CourseTree() {
    deleteTree(root);
}

void CourseTree::deleteTree(Node* node) {
    if (node) {
        deleteTree(node->left);
        deleteTree(node->right);
        delete node;
    }
}

/*
 Print all courses in order
 */
void CourseTree::ShowAllCourses() {
    this->displayInOrder(root);
}

// Print a course and the number and title of each prerequisite
void CourseTree::FindCourse(const string& courseNum) {
    Node* node = findNode(courseNum);
    if (node == nullptr) {
        cout << "Course " << courseNum << " not found." << endl;
        return;
    }

    cout << endl << node->course.courseNum << ", " << node->course.courseName << endl;
    if (node->course.preReqs.empty()) {
        cout << "Prerequisites: None" << endl;
        return;
    }

    cout << "Prerequisites:" << endl;
    for (const string& preReq : node->course.preReqs) {
        Node* preReqNode = findNode(preReq);
        if (preReqNode != nullptr) {
            cout << "  " << preReq << ", " << preReqNode->course.courseName << endl;
        }
        else {
            cout << "  " << preReq << " (not in course list)" << endl;
        }
    }
}

// Used by sort() to put courses in order by course number
bool compareCourses(const Course& a, const Course& b) {
    return a.courseNum < b.courseNum;
}

// Sort the courses, then build a balanced tree from them
void CourseTree::BuildBalanced(vector<Course>& courses) {
    deleteTree(root);   // clear any courses loaded before
    sort(courses.begin(), courses.end(), compareCourses);
    root = buildBalanced(courses, 0, (int)courses.size() - 1);
    courseCount = (int)courses.size();
}

// The middle course becomes the root, then repeat for each half
Node* CourseTree::buildBalanced(const vector<Course>& courses, int start, int end) {
    if (start > end) {
        return nullptr;
    }
    int middle = (start + end) / 2;
    Node* node = new Node(courses[middle]);
    node->left = buildBalanced(courses, start, middle - 1);
    node->right = buildBalanced(courses, middle + 1, end);
    return node;
}

// Number of levels in the tree
int CourseTree::Height() {
    return height(root);
}

int CourseTree::height(Node* node) {
    if (node == nullptr) {
        return 0;
    }
    return 1 + max(height(node->left), height(node->right));
}

// Number of courses in the tree
int CourseTree::Size() {
    return courseCount;
}

/*
 Visit the left side, this course, then the right side
 */
void CourseTree::displayInOrder(Node* node) {
    if (node != nullptr) {
        displayInOrder(node->left);
        cout << node->course.courseNum << ", " << node->course.courseName << endl;
        displayInOrder(node->right);
    }
    return;
}

// Find a course in the tree, returns nullptr if not found
Node* CourseTree::findNode(const string& courseNum) {
    Node* curr = root;
    while (curr != nullptr) {
        if (courseNum == curr->course.courseNum) {
            return curr;
        }
        else if (courseNum < curr->course.courseNum) {
            curr = curr->left;
        }
        else {
            curr = curr->right;
        }
    }
    return nullptr;
}

// Warn about any prerequisite that is not a course in the tree
int CourseTree::CheckPrerequisites() {
    int missingCount = 0;
    checkPrerequisites(root, missingCount);
    return missingCount;
}

void CourseTree::checkPrerequisites(Node* node, int& missingCount) {
    if (node == nullptr) {
        return;
    }
    checkPrerequisites(node->left, missingCount);
    for (const string& preReq : node->course.preReqs) {
        if (findNode(preReq) == nullptr) {
            cout << "Warning: " << node->course.courseNum << " lists prerequisite "
                << preReq << ", which is not in the course list." << endl;
            missingCount++;
        }
    }
    checkPrerequisites(node->right, missingCount);
}

//============================================================================
// Utility functions
//============================================================================

// Convert string to uppercase
string toUpperCase(string str) {
    for (char& c : str) {
        c = (char)toupper((unsigned char)c);
    }
    return str;
}

// Trim whitespace
string trim(const string& str) {
    size_t first = str.find_first_not_of(" \t\r\n");
    if (first == string::npos) return "";
    size_t last = str.find_last_not_of(" \t\r\n");
    return str.substr(first, (last - first + 1));
}

// Split one line of the file into its comma-separated parts
vector<string> splitLine(const string& line) {
    vector<string> parts;
    size_t start = 0;
    size_t comma = line.find(',');
    while (comma != string::npos) {
        parts.push_back(trim(line.substr(start, comma - start)));
        start = comma + 1;
        comma = line.find(',', start);
    }
    parts.push_back(trim(line.substr(start)));
    return parts;
}

// Read the course file into a vector, skipping bad or duplicate lines
bool readCourseFile(const string& csvPath, vector<Course>& courses) {
    ifstream courseFile(csvPath);
    if (!courseFile.is_open()) {
        return false;
    }

    unordered_set<string> seen;   // course numbers already added
    string line;
    int lineNumber = 0;

    while (getline(courseFile, line)) {
        lineNumber++;
        if (trim(line).empty()) continue;   // skip blank lines

        vector<string> parts = splitLine(line);

        // Each line needs a course number and a name
        if (parts.size() < 2 || parts[0].empty() || parts[1].empty()) {
            cout << "Skipped line " << lineNumber << ": missing course number or name." << endl;
            continue;
        }

        Course course;
        course.courseNum = toUpperCase(parts[0]);
        course.courseName = parts[1];
        for (size_t i = 2; i < parts.size(); i++) {
            if (!parts[i].empty()) {
                course.preReqs.push_back(toUpperCase(parts[i]));
            }
        }

        // Don't add the same course twice
        if (seen.count(course.courseNum) > 0) {
            cout << "Skipped line " << lineNumber << ": " << course.courseNum
                << " is listed more than once." << endl;
            continue;
        }
        seen.insert(course.courseNum);
        courses.push_back(course);
    }
    courseFile.close();
    return true;
}

// Load the courses from the file into a balanced tree
bool loadCoursesFromFile(const string& csvPath, CourseTree* courseTree) {
    vector<Course> courses;
    if (!readCourseFile(csvPath, courses)) {
        return false;
    }
    courseTree->BuildBalanced(courses);
    courseTree->CheckPrerequisites();
    return true;
}

//============================================================================
// Menu options
//============================================================================

void displayMenu() {
    cout << " 1. Load Data Structure" << endl;
    cout << " 2. Print Course List" << endl;
    cout << " 3. Print Course" << endl;
    cout << " 9. Exit" << endl;
    cout << "\nWhat would you like to do? ";
}

// Option 1: ask for the file and load it
bool loadOption(CourseTree* courseTree) {
    string csvPath;
    cout << "Enter the file name that contains the course data: ";
    getline(cin, csvPath);
    csvPath = trim(csvPath);

    if (!loadCoursesFromFile(csvPath, courseTree)) {
        cout << "Could not open file: " << csvPath << "\n" << endl;
        return false;
    }
    cout << courseTree->Size() << " courses have been loaded (tree height "
        << courseTree->Height() << ").\n" << endl;
    return true;
}

// Option 2: print all courses in order
void printListOption(CourseTree* courseTree) {
    cout << "Here is a sample schedule:\n" << endl;
    courseTree->ShowAllCourses();
    cout << endl;
}

// Option 3: ask for a course and print it
void printCourseOption(CourseTree* courseTree) {
    string courseId;
    cout << "What course do you want to know about? ";
    getline(cin, courseId);
    courseTree->FindCourse(toUpperCase(trim(courseId)));
    cout << endl;
}

//============================================================================
// Main
//============================================================================

int main() {
    CourseTree* courseTree = new CourseTree();
    bool loaded = false;   // stays false until a file loads successfully

    cout << "\nWelcome to the course planner!\n" << endl;

    string choice;
    while (true) {
        displayMenu();
        getline(cin, choice);
        choice = trim(choice);

        if (choice == "1") {
            loaded = loadOption(courseTree) || loaded;
        }
        else if (choice == "2" || choice == "3") {
            if (!loaded) {
                cout << "Load courses first - option 1\n" << endl;
            }
            else if (choice == "2") {
                printListOption(courseTree);
            }
            else {
                printCourseOption(courseTree);
            }
        }
        else if (choice == "9") {
            break;
        }
        else {
            cout << choice << " is not a valid option\n" << endl;
        }
    }

    cout << "\nThank you for using the course planner!" << endl;
    delete courseTree;
    return 0;
}