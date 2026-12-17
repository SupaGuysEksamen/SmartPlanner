package dk.ek.smartplanner.repository.impl;

import dk.ek.smartplanner.model.Employee;
import dk.ek.smartplanner.repository.EmployeeRepository;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class EmployeeRepositoryImpl implements EmployeeRepository {

    private final JdbcTemplate jdbcTemplate;

    public EmployeeRepositoryImpl (JdbcTemplate jdbcTemplate) {this.jdbcTemplate = jdbcTemplate;}

    public void create(Employee employee){
        String sql = "INSERT INTO employee (name, email) VALUES (?,?)";

        jdbcTemplate.update(sql, employee.getName(), employee.getEmail());
    }

    public Employee findById(int id) {
        String sql = "SELECT * FROM employee WHERE id = ?";

        List<Employee> employees = jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Employee.class), id);

        if (employees.isEmpty()) {
            return null;
        }
        return employees.get(0);
    }

    public void update(Employee employee) {
        String sql = "UPDATE employee SET name = ?, email = ? WHERE id = ?";

        jdbcTemplate.update(sql, employee.getName(), employee.getEmail(), employee.getId());
    }

    public void delete(int id) {
        String sql = "DELETE FROM employee WHERE id = ?";

        jdbcTemplate.update(sql, id);
    }

    public Employee findByName(String name){
        String sql = "SELECT * FROM employee WHERE name = ?";

        List<Employee> employees = jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Employee.class), name);

        if(employees.isEmpty()){
            return null;
        }
        return employees.get(0);
    }

    public Employee findByEmail(String email) {
        String sql = "SELECT * FROM employee WHERE email = ?";

        List<Employee> employees = jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Employee.class), email);

        if (employees.isEmpty()) {
            return null;
        }

        return employees.get(0);
    }

    public List<Employee> findByCompetenceId(int competenceId){
        String sql = "SELECT * FROM employee WHERE id IN (SELECT employee_id FROM employee_competence WHERE competence_id = ?)";

        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Employee.class), competenceId);
    }

    public void addCompetence(int employeeId, int competenceId) {
        String sql = "INSERT INTO employee_competence (employee_id, competence_id) VALUES (?,?)";

        jdbcTemplate.update(sql, employeeId,competenceId);
    }

    public void removeCompetence(int employeeId, int competenceId) {
        String sql = "DELETE FROM employee_competence WHERE employee_id = ? AND competence_id = ?";

        jdbcTemplate.update(sql, employeeId, competenceId);
    }

    public List<Employee> findAll() {
        String sql = "SELECT * FROM employee";

        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Employee.class));
    }
}
