USE smart_planner;


INSERT INTO users (
    name,
    email,
    password_hash,
    role
)
VALUES (
           'Demo Manager',
           'demo@test.dk',
           'demo_hash',
           'DEMO_MANAGER'
       );


INSERT INTO project (
    name,
    description,
    start_date,
    end_date,
    status,
    parent_project_id
)
VALUES (
           'Smart Planner',
           'Test til vores Smart Planner',
           '2026-11-18',
           '2026-12-16',
           'PLANNED',
           NULL
       );


INSERT INTO project_user (
    project_id,
    user_id
)
VALUES (
           1,
           1
       );


INSERT INTO project (
    name,
    description,
    start_date,
    end_date,
    status,
    parent_project_id
)
VALUES (
           'Subprojekt test',
           'Test af selvrefererende projekter',
           '2026-11-18',
           '2026-12-10',
           'PLANNED',
           1
       );


INSERT INTO task (
    name,
    description,
    estimated_hours,
    start_date,
    end_date,
    status,
    project_id,
    parent_task_id
)
VALUES (
           'Database design test',
           'Design og opbygning af projektets database',
           8.00,
           '2026-11-18',
           '2026-12-05',
           'PLANNED',
           2,
           NULL
       );


INSERT INTO task (
    name,
    description,
    estimated_hours,
    start_date,
    end_date,
    status,
    project_id,
    parent_task_id
)
VALUES (
           'Database tabeller test',
           'Oprette tabeller og relationer i MySQL',
           4.00,
           '2026-11-19',
           '2026-11-25',
           'PLANNED',
           2,
           1
       );


INSERT INTO employee (
    name,
    email
)
VALUES (
           'Sebastian Hinne',
           'sebastian@test.dk'
       );


INSERT INTO competence (name)
VALUES ('Java');


INSERT INTO competence (name)
VALUES ('HTML');


INSERT INTO competence (name)
VALUES ('MySQL');


INSERT INTO employee_competence (
    employee_id,
    competence_id
)
VALUES (1, 1);


INSERT INTO employee_competence (
    employee_id,
    competence_id
)
VALUES (1, 2);


INSERT INTO employee_competence (
    employee_id,
    competence_id
)
VALUES (1, 3);


INSERT INTO task_assignment (
    task_id,
    employee_id,
    allocated_hours
)
VALUES (
           1,
           1,
           8.00
       );
USE smart_planner;

INSERT INTO users (name, email, password_hash, role)
VALUES (
           'Admin',
           'admin@test.dk',
           '$2a$10$dyyeHxHzNPFIf/WxlH2CVuaqId.SBSKOyHpMKNOEQXPxnUbiafnbi',
           'IT_ADMIN'
       );