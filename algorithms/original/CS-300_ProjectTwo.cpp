//============================================================================
// Name        : CS-300 Project Two
// Author      : Jared Reiman
//============================================================================

#include <iostream>
#include <fstream>
#include <string>
#include <vector>
#include <algorithm>
#include <cctype>

#include "CSVparser.hpp"

using namespace std;

//============================================================================
// Global definitions
//============================================================================

struct Course {
    string courseNum;
    string courseName;
    vector<string> preReqs;
    Course() {}
};

struct Node {
    Course course;
    Node* left;
    Node* right;

    Node() {
        left = nullptr;
        right = nullptr;
    }

    Node(Course aCourse) : Node() {
        this->course = aCourse;
    }
};

//============================================================================
// CourseTree Class Definition
//============================================================================

class CourseTree {
private:
    Node* root;

    void insertNode(Node* node, Course course);
    void displayInOrder(Node* node);
    void searchAndDisplay(Node* node, string courseNum);

public:
    CourseTree();
    virtual ~CourseTree();
    void deleteTree(Node* node);
    void AddCourse(Course course);
    int countPrerequisites(Course course);
    void ShowAllCourses();
    void FindCourse(string courseNum);
};

/*
 Build the BST and initialize the root
 */
CourseTree::CourseTree() {
    root = nullptr;
}

/*
 Delete the BST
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
 Add a course node into the BST
 */
void CourseTree::AddCourse(Course course) {
    if (root == nullptr)
        root = new Node(course);
    else
        this->insertNode(root, course);
}

/*
 Number of prerequisites the passed course has
 */
int CourseTree::countPrerequisites(Course course) {
    int count = 0;
    for (unsigned int i = 0; i < course.preReqs.size(); i++) {
        if (course.preReqs.at(i).length() > 0)
            count++;
    }
    return count;
}

/*
 Display all courses
 */
void CourseTree::ShowAllCourses() {
    this->displayInOrder(root);
}

/*
 Search for and display course
 */
void CourseTree::FindCourse(string courseNum) {
    this->searchAndDisplay(root, courseNum);
}

/*
 Insert a course node in the correct BST position
 */
void CourseTree::insertNode(Node* node, Course course) {
    if (node->course.courseNum.compare(course.courseNum) > 0) {
        if (node->left == nullptr)
            node->left = new Node(course);
        else
            this->insertNode(node->left, course);
    }
    else {
        if (node->right == nullptr)
            node->right = new Node(course);
        else
            this->insertNode(node->right, course);
    }
}

/*
 Traverse and print the loaded courses in order
 */
void CourseTree::displayInOrder(Node* node) {
    if (node != nullptr) {
        displayInOrder(node->left);
        cout << node->course.courseNum << ", " << node->course.courseName << endl;
        displayInOrder(node->right);
    }
    return;
}

/*
 Search for and display a course's information including its prerequisites
 */
void CourseTree::searchAndDisplay(Node* curr, string courseNum) {
    // Traverse Binary Search Tree until bottom reached or matching courseNum found
    while (curr != nullptr) {
        if (curr->course.courseNum.compare(courseNum) == 0) {
            cout << endl << curr->course.courseNum << ", " << curr->course.courseName << endl;
            unsigned int size = countPrerequisites(curr->course);
            cout << "Prerequisites: ";
            unsigned int i = 0;

            for (i = 0; i < size; i++) {
                cout << curr->course.preReqs.at(i);
                if (i != size - 1)
                    cout << ", ";
            }
            // If no prerequisites, inform user and return to stop the search
            if (i == 0)
                cout << "No prerequisites required.";
            cout << endl;
            return;
        }
        else if (courseNum.compare(curr->course.courseNum) < 0)
            curr = curr->left;
        else
            curr = curr->right;
    }
    // nullptr has been reached but course hasn't been found
    cout << "Course " << courseNum << " not found." << endl;
}

//============================================================================
// Utility functions
//============================================================================

// Convert string to uppercase
string toUpperCase(string str) {
    for (auto& c : str) c = toupper(c);
    return str;
}

// Trim whitespace
string trim(const string& str) {
    size_t first = str.find_first_not_of(" \t\r\n");
    if (first == string::npos) return "";
    size_t last = str.find_last_not_of(" \t\r\n");
    return str.substr(first, (last - first + 1));
}

//Read Courses from CSV file
bool loadCoursesFromFile(string csvPath, CourseTree* courseTree) {
    // Open course file, separate each line, & insert into BST
    try {
        ifstream courseFile(csvPath);
        if (courseFile.is_open()) {
            while (!courseFile.eof()) {
                vector<string> courseInfo;
                string courseData;
                getline(courseFile, courseData);

                if (courseData.empty()) continue; // Skip empty lines

                while (courseData.length() > 0) {
                    // Get substring of each course data, add to vector, & delete from str
                    unsigned int comma = courseData.find(',');
                    if (comma < 100) {
                        courseInfo.push_back(courseData.substr(0, comma));
                        courseData.erase(0, comma + 1);
                    }
                    
                    else {
                        courseInfo.push_back(courseData.substr(0, courseData.length()));
                        courseData = "";
                    }
                }

                // Need at least course number and name
                if (courseInfo.size() < 2) {
                    continue;
                }

                // Load the values into a course
                // insert into BST
                Course course;
                course.courseNum = toUpperCase(trim(courseInfo[0]));
                course.courseName = trim(courseInfo[1]);
                for (unsigned int i = 2; i < courseInfo.size(); i++) {
                    if (!courseInfo[i].empty()) {
                        course.preReqs.push_back(toUpperCase(trim(courseInfo[i])));
                    }
                }
                courseTree->AddCourse(course);
            }
            courseFile.close();
            return true;
        }
    }
    catch (exception& e) {
        cerr << "Error: " << e.what() << endl;
    }
    return false;
}

//============================================================================
// Main
//============================================================================

int main(int argc, char* argv[]) {
    string csvPath, courseId;
    switch (argc) {
    case 2:
        csvPath = argv[1];
        break;
    case 3:
        csvPath = argv[1];
        courseId = argv[2];
        break;
    default:
        csvPath = "";
        break;
    }

    // Define BST and Welcome User
    CourseTree* courseTree = nullptr;
    cout << "\nWelcome to the course planner!\n" << endl;

    // Making user choice a string and converting first char to int
    string choice = "0";
    int userChoice = choice[0] - '0';

    while (userChoice != 9) {
        cout << " 1. Load Data Structure" << endl;
        cout << " 2. Print Course List" << endl;
        cout << " 3. Print Course" << endl;
        cout << " 9. Exit" << endl;
        cout << "\nWhat would you like to do? ";
        cin >> choice;
        cin.ignore();

        // Check if user choice is a double digit
        if (choice.length() == 1)
            userChoice = choice[0] - '0';
        else
            userChoice = 0;

        bool success = 1;

        switch (userChoice) {
        case 1:
            if (courseTree == nullptr)
                courseTree = new CourseTree();
            if (csvPath.length() == 0) {
                cout << "Enter the file name that contains the course data: ";
                getline(cin, csvPath);
            }

            success = loadCoursesFromFile(csvPath, courseTree);
            if (success)
                cout << "Courses have been loaded.\n" << endl;
            else
                cout << "File not found.\n" << endl;
            csvPath = "";
            break;

        case 2:
            if (courseTree != nullptr && success) {
                cout << "Here is a sample schedule:\n" << endl;
                courseTree->ShowAllCourses();
                cout << endl;
            }
            else
                cout << "Load courses first - option 1\n" << endl;
            break;

        case 3:
            if (courseTree != nullptr && success) {
                if (courseId.length() == 0) {
                    cout << "What course do you want to know about? ";
                    cin >> courseId;
                    for (auto& userChoice : courseId) userChoice = toupper(userChoice);
                }
                courseTree->FindCourse(courseId);
                cout << endl;
            }
            else
                cout << "Load courses first - option 1\n" << endl;
            courseId = "";
            break;

        default:
            if (userChoice != 9)
                cout << choice << " is not a valid option\n" << endl;
            break;
        }
    }

    cout << "\nThank you for using the course planner!" << endl;

    // Clean up memory
    if (courseTree != nullptr) {
        delete courseTree;
    }

    return 0;
}
