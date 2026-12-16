# Smart Planner

Smart Planner is a web application developed to help companies manage projects, tasks and employee resources. The system provides an overview of projects, allows users to organise work into smaller tasks and makes it possible to assign employees based on their competencies and allocated working hours.

The application was developed as a group project as part of the Computer Science programme (Datamatikeruddannelsen) at EK.

## Features

Smart Planner includes the following features:

- **Dashboard:** Provides an overview of active projects, estimated hours, upcoming deadlines and employee workloads.
- **Project management:** Create, view and manage projects and subprojects.
- **Task management:** Create and organise tasks and subtasks within projects.
- **Employee management:** View and manage employees and their associated competencies.
- **Resource management:** Assign employees to tasks and specify allocated working hours.
- **Project overview:** Search and filter projects by status.
- **Workload overview:** View employee workloads and compare allocated hours with weekly capacity.

## Technologies

The project uses the following technologies:

| Technology | Purpose |
|---|---|
| Java 21 | Backend development |
| Spring Boot | Application framework |
| Thymeleaf | Server-side HTML rendering |
| HTML & CSS | User interface |
| MySQL | Database management |
| JdbcTemplate | Database communication |
| Maven | Dependency management and build automation |
| Git & GitHub | Version control and collaboration |
| GitHub Actions | Build and test automation |
| Qodana | Static code analysis |
| Azure | Cloud database hosting |

## Project structure

The application follows a layered architecture, separating responsibilities between the different parts of the system.

```text
src/
└── main/
    ├── java/
    │   └── dk/ek/smartplanner/
    │       ├── controller/
    │       ├── service/
    │       ├── repository/
    │       ├── model/
    │       └── exception/
    │
    └── resources/
        ├── templates/
        ├── static/
        │   └── css/
        └── application.properties
```

### Architecture layers

- **Controller:** Handles HTTP requests and communication between the application and the user interface.
- **Service:** Contains the application's business logic.
- **Repository:** Handles database operations.
- **Model:** Contains the application's data models.
- **Templates:** Contains the Thymeleaf HTML pages.
- **Static:** Contains CSS styling and other static resources.

## Database

Smart Planner uses a relational MySQL database to store and manage application data.

The database consists of eight main tables:

- `users`
- `project`
- `project_user`
- `task`
- `employee`
- `competence`
- `employee_competence`
- `task_assignment`

The database uses self-referencing foreign keys to represent subprojects and subtasks within the existing project and task tables.

Junction tables are used to handle many-to-many relationships, including the relationships between users and projects, employees and competencies, and employees and tasks.

Database validation is handled through constraints and triggers.

## Requirements

To run the project locally, you need:

- Java 21
- IntelliJ IDEA or another Java-compatible IDE
- Maven
- MySQL
- Git

## Installation

### 1. Clone the repository

```bash
git clone [repository URL]
```

### 2. Open the project

Open the cloned project in IntelliJ IDEA and allow Maven to download the required dependencies.

### 3. Configure the database

Create a local MySQL database using the database schema provided with the project.

Configure the database connection through the application's configuration properties and the required environment variables.

Make sure the database is running before starting the application.

### 4. Run the application

Locate the Spring Boot main class and run the application from your IDE.

### 5. Open Smart Planner

Once the application has started, open the local address provided by Spring Boot in your browser.

## Development guidelines

When working with the project, we follow these guidelines:

- Follow the existing coding style and naming conventions.
- Use descriptive names for classes, methods and variables.
- Keep the Controller, Service, Repository and Model layers separate.
- Place business logic in the Service layer rather than the Controller.
- Avoid committing passwords, API keys and other sensitive information.
- Coordinate changes to code written by other team members.

## Git workflow

GitHub is used for version control and collaboration.

When starting a new task:

1. Fetch the latest changes from the development branch.
2. Create a separate branch for your task.
3. Implement your changes.
4. Commit changes regularly using descriptive commit messages.
5. Push your branch to GitHub.
6. Create a pull request for review before merging.

### Branch naming examples

```text
feature/project-management
feature/task-assignment
bugfix/dashboard-status
```

### Commit message examples

```text
Add project creation functionality
Update task assignment
Fix dashboard status calculation
```

## Project information

**Project:** Smart Planner

**Programme:** Datamatikeruddannelsen

**Institution:** EK

**Project type:** Group project
