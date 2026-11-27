package dk.ek.smartplanner.service;

import dk.ek.smartplanner.model.Competence;
import dk.ek.smartplanner.model.Employee;
import dk.ek.smartplanner.repository.CompetenceRepository;
import dk.ek.smartplanner.repository.EmployeeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final CompetenceRepository competenceRepository;

    public EmployeeService(EmployeeRepository employeeRepository, CompetenceRepository competenceRepository) {
        this.employeeRepository = employeeRepository;
        this.competenceRepository = competenceRepository;
    }

    // ---------- Medarbejdere ----------

    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    public Employee getEmployee(int id) {
        return employeeRepository.findById(id);
    }

    public void createEmployee(Employee employee) {
        validate(employee);
        employeeRepository.create(employee);
    }

    public void updateEmployee(Employee employee) {
        validate(employee);
        employeeRepository.update(employee);
    }

    public void deleteEmployee(int id) {
        employeeRepository.delete(id);
    }


    /// Giver en medarbejder en kompetence, hvis hun ikke allerede har den.
    public void addCompetence(int employeeId, int competenceId) {
        if (hasCompetence(employeeId, competenceId)) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
        employeeRepository.addCompetence(employeeId, competenceId);
    }

    public void removeCompetence(int employeeId, int competenceId) {
        employeeRepository.removeCompetence(employeeId, competenceId);
    }


    /// Tjekker, at navn og e-mail er udfyldt, og at e-mailen ikke tilhører en anden medarbejder.
    private void validate(Employee employee) {
        if (employee.getName() == null || employee.getName().isBlank()) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
        if (employee.getEmail() == null || employee.getEmail().isBlank()) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
        if (emailUsedByAnother(employee)) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
    }

    /// Findes e-mailen hos en anden medarbejder? (En ny medarbejder har id 0, så ingen er "sig selv".)
    private boolean emailUsedByAnother(Employee employee) {
        for (Employee existing : employeeRepository.findAll()) {
            if (existing.getId() != employee.getId() && existing.getEmail().equalsIgnoreCase(employee.getEmail())) {
                return true;
            }
        }
        return false;
    }

    /// Har medarbejderen allerede den kompetence?
    private boolean hasCompetence(int employeeId, int competenceId) {
        for (Competence competence : competenceRepository.findByEmployeeId(employeeId)) {
            if (competence.getId() == competenceId) {
                return true;
            }
        }
        return false;
    }
}
