package dk.ek.smartplanner.repository;

import dk.ek.smartplanner.model.Employee;

import java.util.List;

public interface EmployeeRepository extends CrudRepository<Employee> {

    Employee findByName(String name);

    Employee findByEmail(String email);

    List<Employee> findByCompetenceId(int competenceId);

    void addCompetence(int employeeId, int competenceId);

    void removeCompetence(int employeeId, int competenceId);

    List<Employee> findAll();
}
