# Android To-Do App with Reminders

A modern **Android task management application** built using **Kotlin and Jetpack Compose**.  
The app allows users to create, edit, delete, and manage tasks with optional **reminders, notifications, and sound effects**.

It is designed with a clean **Material 3 UI**, local data storage, and a reminder system using Android alarms and notifications.

---

# Project Overview

This application helps users organize their daily tasks by allowing them to:

- Create new tasks
- Set reminder times
- Edit existing tasks
- Mark tasks as completed
- Delete tasks
- Filter tasks (All / Active / Done)
- Receive reminder notifications
- Track task completion progress

The app is built using **Jetpack Compose**, Google's modern UI toolkit for Android.

---

# Features

## Task Management
Users can manage their tasks with the following capabilities:

- Add new tasks
- Edit existing tasks
- Delete tasks
- Mark tasks as completed
- View task creation time

Tasks are automatically saved locally.

---

## Reminder System

The application includes a **built-in reminder system**.

Users can:

- Set reminder times for tasks
- Receive notifications at the scheduled time
- Automatically reschedule reminders when tasks are edited
- Cancel reminders when tasks are completed

The reminder system uses:

- `AlarmManager`
- `BroadcastReceiver`
- Notification channels

---

## Task Filtering

The app allows users to filter tasks into three categories:

- **All Tasks**
- **Active Tasks**
- **Completed Tasks**

This helps users quickly view the status of their task list.

---

## Completion Statistics

The application shows progress information such as:

```
completed tasks / total tasks
```

Example:

```
3/8 completed
```

This helps users track productivity.

---

## Clean UI with Material Design

The UI is built using **Jetpack Compose Material 3 components** including:

- Scaffold
- TopAppBar
- FloatingActionButton
- Cards
- Dialogs
- AssistChips
- LazyColumn lists

The interface is designed to be **simple, modern, and responsive**.

---

# Technology Stack

## Programming Language

Kotlin

---

## Android UI Framework

Jetpack Compose

---

## Android Architecture Components

- AlarmManager
- BroadcastReceiver
- NotificationManager

---

## Local Storage

Custom storage implementation using local persistence.

Classes responsible for storage:

```
TodoStorage.kt
TodoModels.kt
```

---

# Project Structure

```
TODOAPP
│
├── app
│   ├── src/main/java/com/example/todo_app
│   │   ├── ui
│   │   ├── AlarmReceiver.kt
│   │   ├── AlarmScheduler.kt
│   │   ├── BootReceiver.kt
│   │   ├── MainActivity.kt
│   │   ├── NotificationHelper.kt
│   │   ├── Notifier.kt
│   │   ├── SoundFx.kt
│   │   ├── ToDoApp.kt
│   │   ├── TodoModels.kt
│   │   ├── TodoScreen.kt
│   │   └── TodoStorage.kt
│   │
│   ├── res
│   │   ├── layout
│   │   ├── drawable
│   │   ├── values
│   │   ├── raw
│   │   └── xml
│   │
│   └── AndroidManifest.xml
│
├── gradle
├── build.gradle
├── settings.gradle
└── README.md
```

---

# Core Components

## MainActivity

Entry point of the application.  
Initializes the UI and loads the main task screen.

---

## TodoScreen

Main UI screen built using **Jetpack Compose**.

Handles:

- Task list rendering
- Task filtering
- Add / Edit dialogs
- Task interactions

---

## TodoModels

Defines the task data model.

Example fields:

- id
- text
- createdAt
- dueAtMillis
- isDone

---

## TodoStorage

Handles saving and loading tasks locally.

Tasks are automatically saved whenever changes occur.

---

## AlarmScheduler

Schedules reminder alarms for tasks with due times.

Used to trigger notifications.

---

## AlarmReceiver

Receives alarm events and triggers the notification system.

---

## NotificationHelper / Notifier

Responsible for displaying reminder notifications to the user.

---

## SoundFx

Provides sound effects when tasks are:

- completed
- deleted

---

# Installation

## Requirements

- Android Studio
- Android SDK
- Kotlin support
- Minimum Android API level supported by the project

---

## Steps

Clone the repository:

```
git clone https://github.com/yourusername/android-todo-app.git
```

Open the project in **Android Studio**.

Build and run the app on:

- Android emulator
- Physical Android device

---

# Usage

1. Launch the application.
2. Tap the **+ button** to add a task.
3. Optionally set a reminder time.
4. Tasks will appear in the task list.
5. Mark tasks as done using the check icon.
6. Edit or delete tasks as needed.

---

# Future Improvements

Possible enhancements for the application:

- Cloud synchronization
- Task categories
- Dark mode customization
- Recurring reminders
- Calendar integration
- Backup and restore
- User accounts

---

# Author

Chanuth Jayasekera

GitHub:  
https://github.com/chanuthjayasekera