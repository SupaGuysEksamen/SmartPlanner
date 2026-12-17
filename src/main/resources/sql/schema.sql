CREATE DATABASE IF NOT EXISTS smart_planner
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE smart_planner;


CREATE TABLE users (
                       id INT AUTO_INCREMENT PRIMARY KEY,
                       name VARCHAR(100) NOT NULL,
                       email VARCHAR(250) NOT NULL UNIQUE,
                       password_hash VARCHAR(250) NOT NULL,
                       role VARCHAR(30) NOT NULL
);


CREATE TABLE project (
                         id INT AUTO_INCREMENT PRIMARY KEY,
                         parent_project_id INT NULL,
                         name VARCHAR(100) NOT NULL,
                         description TEXT,
                         start_date DATE NOT NULL,
                         end_date DATE NOT NULL,
                         status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
                         CONSTRAINT fk_project_parent
                             FOREIGN KEY (parent_project_id)
                                 REFERENCES project(id),
                         CONSTRAINT chk_project_dates
                             CHECK (end_date >= start_date)
);



CREATE TABLE project_user (
                              project_id INT NOT NULL,
                              user_id INT NOT NULL,

                              PRIMARY KEY (project_id, user_id),

                              CONSTRAINT fk_project_user_project
                                  FOREIGN KEY (project_id)
                                      REFERENCES project(id)
                                      ON DELETE CASCADE,

                              CONSTRAINT fk_project_user_user
                                  FOREIGN KEY (user_id)
                                      REFERENCES users(id)
                                      ON DELETE CASCADE
);


CREATE TABLE task (

                      id INT AUTO_INCREMENT PRIMARY KEY,

                      project_id INT NOT NULL,

                      parent_task_id INT NULL,

                      name VARCHAR(100) NOT NULL,

                      description TEXT,

                      estimated_hours DECIMAL(8,2) NOT NULL DEFAULT 0.00,

                      start_date DATE,

                      end_date DATE,

                      status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',

                      CONSTRAINT fk_task_project

                          FOREIGN KEY (project_id)

                              REFERENCES project(id),

                      CONSTRAINT fk_task_parent

                          FOREIGN KEY (parent_task_id)

                              REFERENCES task(id),

                      CONSTRAINT chk_task_hours

                          CHECK (estimated_hours >= 0),

                      CONSTRAINT chk_task_dates

                          CHECK (

                              start_date IS NULL

                                  OR end_date IS NULL

                                  OR end_date >= start_date

                              )

);



CREATE TABLE employee (
                          id INT AUTO_INCREMENT PRIMARY KEY,
                          name VARCHAR(100) NOT NULL,
                          email VARCHAR(250) NOT NULL UNIQUE
);


CREATE TABLE competence (
                            id INT AUTO_INCREMENT PRIMARY KEY,
                            name VARCHAR(100) NOT NULL UNIQUE
);


CREATE TABLE employee_competence (
                                     employee_id INT NOT NULL,
                                     competence_id INT NOT NULL,

                                     PRIMARY KEY (employee_id, competence_id),

                                     CONSTRAINT fk_employee_competence_employee
                                         FOREIGN KEY (employee_id)
                                             REFERENCES employee(id)
                                             ON DELETE CASCADE,

                                     CONSTRAINT fk_employee_competence_competence
                                         FOREIGN KEY (competence_id)
                                             REFERENCES competence(id)
                                             ON DELETE CASCADE
);


CREATE TABLE task_assignment (
                                 task_id INT NOT NULL,
                                 employee_id INT NOT NULL,
                                 allocated_hours DECIMAL(8,2) NOT NULL DEFAULT 0.00,

                                 PRIMARY KEY (task_id, employee_id),

                                 CONSTRAINT fk_task_assignment_task
                                     FOREIGN KEY (task_id)
                                         REFERENCES task(id)
                                         ON DELETE CASCADE,

                                 CONSTRAINT fk_task_assignment_employee
                                     FOREIGN KEY (employee_id)
                                         REFERENCES employee(id)
                                         ON DELETE CASCADE,

                                 CONSTRAINT chk_allocated_hours
                                     CHECK (allocated_hours >= 0)
);

DELIMITER $$

CREATE TRIGGER trg_project_parent_insert
    BEFORE INSERT ON project
    FOR EACH ROW
BEGIN
    IF NEW.parent_project_id IS NOT NULL
       AND NEW.parent_project_id = NEW.id THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'A project cannot be its own parent';
END IF;
END$$

CREATE TRIGGER trg_project_parent_update
    BEFORE UPDATE ON project
    FOR EACH ROW
BEGIN
    IF NEW.parent_project_id IS NOT NULL
       AND NEW.parent_project_id = NEW.id THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'A project cannot be its own parent';
END IF;
END$$

DELIMITER ;

DELIMITER $$

CREATE TRIGGER trg_task_parent_insert

    BEFORE INSERT ON task

    FOR EACH ROW

BEGIN

    IF NEW.parent_task_id IS NOT NULL

       AND NEW.parent_task_id = NEW.id THEN

        SIGNAL SQLSTATE '45000'

        SET MESSAGE_TEXT = 'A task cannot be its own parent';

END IF;

END$$

CREATE TRIGGER trg_task_parent_update

    BEFORE UPDATE ON task

    FOR EACH ROW

BEGIN

    IF NEW.parent_task_id IS NOT NULL

       AND NEW.parent_task_id = NEW.id THEN

        SIGNAL SQLSTATE '45000'

        SET MESSAGE_TEXT = 'A task cannot be its own parent';

END IF;

END$$

DELIMITER ;
