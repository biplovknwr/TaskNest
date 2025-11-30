Overview

TaskNest is a task-management Android application built using Jetpack Compose, Firebase Authentication, and Firebase Firestore. This version includes improvements and completed features based on the original plan from Assignment 1 and the prototype submitted in Assignment 2.

Upgrades Since Assignment 2
1. Completed Application Design and Functionality

The following features were fully implemented according to the plan submitted in Assignment 1:

Login and registration screens with Firebase Authentication

Task List screen showing all tasks for the logged-in user

Add Task screen with fields for:

Title

Description

Category

Due date

Priority (High, Medium, Low)

Edit Task screen allowing users to modify saved tasks

Ability to mark tasks as completed or incomplete

Ability to delete tasks

User profile section with logout

All data stored under each user’s Firestore collection

2. Enhanced User Interface and User Experience

The application received visual and usability improvements, including:

A cleaner and more modern layout using Material 3

Redesigned Task List with better spacing and improved card styling

Fully redesigned Add Task and Edit Task pages to match the wireframes created in Assignment 1

Better typography, rounded cards, improved spacing, and clearer form fields

A more consistent color scheme and a polished overall look

Added visual indicators for completed tasks

Improved navigation and easier interaction throughout the app

Before and after screenshots (Assignment 2 vs Assignment 3) have been prepared separately for submission and included in the README images section.

3. Securing the Firebase Database

Firestore database rules were updated to restrict access so that only authenticated users can read and write their own data.
Each user can only access documents stored under their own user ID.
The database is no longer public.

4. Custom Launcher Icon

A new launcher icon was created specifically for TaskNest.
The default Android icon was replaced with a custom design that aligns with the purpose of the app.
The icon was added to all required mipmap folders.

5. Version Control and Documentation

Regular and meaningful GitHub commits were used throughout development.
Examples include:

Implemented Firebase authentication

Added task creation functionality

Styled Task List screen

Secured Firestore rules

Added custom launcher icon

This updated README file explains all upgrades made since Assignment 2 and the purpose of the application.

Purpose of the Application

The purpose of TaskNest is to help users organize their daily responsibilities by allowing them to create, edit, categorize, track, and complete their tasks. The app aims to provide a simple and easy-to-use productivity tool with secure cloud-based storage.
