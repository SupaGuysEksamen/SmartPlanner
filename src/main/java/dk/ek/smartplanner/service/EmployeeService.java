package dk.ek.smartplanner.service;

import dk.ek.smartplanner.model.Competence;
import dk.ek.smartplanner.model.Employee;
import dk.ek.smartplanner.repository.CompetenceRepository;
import dk.ek.smartplanner.repository.EmployeeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

//Servicen for medarbejdere og påsætning af kompetencer
@Service
public class EmployeeService {

    // giver addgangen til medarbejdere/employee og kompetencer/competence i databasen
    private final EmployeeRepository employeeRepository;
    private final CompetenceRepository competenceRepository;

    public EmployeeService(EmployeeRepository employeeRepository, CompetenceRepository competenceRepository) {
        this.employeeRepository = employeeRepository;
        this.competenceRepository = competenceRepository;
    }

    // Henter alle medarbejdere
    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    // Henter én medarbejder ud fra id
    public Employee getEmployee(int id) {
        return employeeRepository.findById(id);
    }

    // Opretter en medarbejder, hvis oplysningerne er gyldige
    public void createEmployee(Employee employee) {

        // privat metode som tjekker gyldigt navn og e-mail, før det gemmes i databasen
        validate(employee);
        employeeRepository.create(employee);
    }


    public void updateEmployee(Employee employee) {

        // privat metode som tjekker gyldigt navn og e-mail, før det gemmes i databasen
        validate(employee);
        employeeRepository.update(employee);
    }

    // Sletter en medarbejder ?tildelinger slettes med, hvis databasen har ON DELETE CASCADE?
    public void deleteEmployee(int id) {
        employeeRepository.delete(id);
    }


    /// Giver en medarbejder en kompetence, hvis hun ikke allerede har den.
    public void addCompetence(int employeeId, int competenceId) {

        // Smider en fejlbesked om medarbejderen har allerede kompetencen, så undgår systemet at vise dubletter)
        if (hasCompetence(employeeId, competenceId)) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
        employeeRepository.addCompetence(employeeId, competenceId);
    }

    ///Fjerner en kompetence fra en medarbejder
    public void removeCompetence(int employeeId, int competenceId) {
        // Smider en fejlbesked hvis kompetencer der ønskes at bliver fjernet ikke er tildelt medarbejderen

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

    // Findes e-mailen hos en anden medarbejder?
    // Ved oprettelse af en ny medarbejder har man id'et 0, derfor er ingen "sig selv".)
    private boolean emailUsedByAnother(Employee employee) {
        for (Employee existing : employeeRepository.findAll()) {
            // Spring "os selv" over, så man må beholde sin egen e-mail, og sammenlign den email med allerede eksisterende emails i databasen
            if (existing.getId() != employee.getId() && existing.getEmail().equalsIgnoreCase(employee.getEmail())) {
                return true;
            }
        }
        return false;
    }

    // Har medarbejderen allerede den kompetence?
    private boolean hasCompetence(int employeeId, int competenceId) {
        for (Competence competence : competenceRepository.findByEmployeeId(employeeId)) {
            if (competence.getId() == competenceId) {
                return true;
            }
        }
        return false;
    }
}
