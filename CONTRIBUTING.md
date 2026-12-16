# Contributing to Smart Planner

## Introduction

Thank you for wanting to contribute to Smart Planner.

This guide describes how to get started with the project, how the code is organised and the guidelines we follow when working together.

## About the project

Smart Planner is a web application designed to help companies manage projects, tasks and employees. Users can create and manage projects, organise them into subprojects and tasks, assign employees to tasks and keep track of allocated working hours and employee competencies.

The project is developed as a group project as part of the Computer Science programme (Datamatikeruddannelsen) at EK.

## Technologies

This project uses the following technologies:

- **Java** – The application's backend.
- **Spring Boot** – Framework for the web application.
- **Thymeleaf** – Dynamic generation of HTML pages.
- **HTML & CSS** – The application's user interface.
- **MySQL** – Database for storing users, projects, tasks, employees and competencies.
- **JdbcTemplate** – Communication between the Java application and the database.
- **Maven** – Dependency management and build automation.
- **Git & GitHub** – Version control and collaboration.
- **GitHub Actions** – Automation of builds and tests.
- **Qodana** – Static code analysis and quality assurance of the Java code.
- **Azure** – Database hosting and cloud infrastructure.

## Get off to a good start

To work with this project, you need the following installed:

- Java 21.
- IntelliJ IDEA or another Java-compatible IDE.
- Maven.
- MySQL.
- Git.

## Installation

1. Clone the project from GitHub:
   `git clone [repository URL]`
2. Open the project in IntelliJ IDEA.
3. Wait for Maven to download the project's dependencies.
4. Create a local MySQL database using the database schema required by the project.
5. Configure the database connection through the project's application properties and the necessary environment variables.
6. Start the application using the Spring Boot main class.
7. Open the application in your browser using the local address provided by Spring Boot.

## Project structure

The project is organised into different layers, each with its own responsibilities.

- **Controller** – Handles HTTP requests and communication with the user interface.
- **Service** – Contains the application's business logic.
- **Repository** – Handles database operations.
- **Model** – Contains the project's data models.

The frontend files can be found in the following locations:

- `src/main/resources/templates` – Thymeleaf HTML pages.
- `src/main/resources/static/css` – CSS styling.

## Guidelines for the code

When contributing to the project, we expect the following:

- Follow the existing coding style and naming conventions.
- Use descriptive names for classes, methods and variables.
- Keep the Controller, Service, Repository and Model layers separate.
- Place business logic in the Service layer instead of the Controller.
- Avoid changing another team member's code without coordination.
- Avoid committing passwords, API keys and other sensitive information.
- Comment your code where necessary to explain its functionality.

## Git & cooperation

We use GitHub for version control and collaboration.

Before starting a new task:

1. Fetch the latest changes from the development branch.
2. Create a separate branch for your task.
3. Work only with the files relevant to your task.
4. Commit your changes regularly with descriptive commit messages.
5. Push your branch to GitHub.
6. Create a pull request so that the changes can be reviewed before being merged.

**Examples of branch names:**

- `feature/project-management`
- `feature/task-assignment`

**Examples of commit messages:**

- Add project creation functionality
- Update task assignment
- Fix dashboard status calculation
