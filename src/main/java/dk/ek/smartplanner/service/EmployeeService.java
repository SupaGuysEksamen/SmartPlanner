package dk.ek.smartplanner.service;

import dk.ek.smartplanner.exception.AlreadyExistsException;
import dk.ek.smartplanner.exception.InvalidInputException;
import dk.ek.smartplanner.model.Competence;
import dk.ek.smartplanner.model.Employee;
import dk.ek.smartplanner.repository.CompetenceRepository;
import dk.ek.smartplanner.repository.EmployeeRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    // Henter en bestemt medarbejder ud fra et ID
    public Employee getEmployee(int id) {
        return employeeRepository.findById(id);
    }

    public List<Integer> getCompetenceIds(int employeeId) {

        List<Integer> competenceIds = new ArrayList<>();

        for (Competence competence : competenceRepository.findByEmployeeId(employeeId)) {
            competenceIds.add(competence.getId());
        }

        return competenceIds;
    }

    public List<Competence> getCompetences(int employeeId) {
        return competenceRepository.findByEmployeeId(employeeId);
    }

    // Metode til at oprette en mearbejder, hvis ikke gyldigt, vil der kastes exceptions
    public void createEmployee(Employee employee, List<Integer> competenceIds) {

        // tjekker gyldigt input, ellers kastes en fejlbesked
        validate(employee);

        employeeRepository.create(employee);

        Employee createdEmployee = employeeRepository.findByEmail(employee.getEmail());

        if (competenceIds != null) {
            for (Integer competenceId : competenceIds) {
                addCompetence(createdEmployee.getId(), competenceId);
            }
        }
    }

    public void updateEmployee(Employee employee, List<Integer> competenceIds) {

        // tjekker gyldigt input, ellers kastes en fejlbesked
        validate(employee);
        employeeRepository.update(employee);
        List<Integer> existingCompetenceIds = getCompetenceIds(employee.getId());

        //Hvis der ikke er valgt nogle kompetencer
        if (competenceIds == null) {
            competenceIds= new ArrayList<>();
        }

        for(Integer existingId : existingCompetenceIds) {
            if(!competenceIds.contains(existingId)) {
                removeCompetence(employee.getId(), existingId);
            }
        }

        for (Integer selectedId : competenceIds) {
            if(!existingCompetenceIds.contains(selectedId)) {
                addCompetence(employee.getId(), selectedId);
            }
        }
    }

    // Sletter en medarbejder medarbejder... tildeling vil også slettes, hvis databasen har ON DELETE CASCADE?
    public void deleteEmployee(int id) {
        employeeRepository.delete(id);
    }

    // Giver en medarbejder en kompetence, hvis medarbejderen ikke allerede har den.
    public void addCompetence(int employeeId, int competenceId) {
        // smider en fejlbesked om medarbejderen allerede har en kompetence . så vil database undgå at have dubletter
        if (hasCompetence(employeeId, competenceId)) {
            throw new AlreadyExistsException("Employee already has this competence");
        }
        employeeRepository.addCompetence(employeeId, competenceId);
    }

    // metode til at fjerne kompentencer fra en medarbejder hvis man har den ellers bliver der kastet en fejlbesked.
    public void removeCompetence(int employeeId, int competenceId) {
        if (!hasCompetence(employeeId, competenceId)) {
            throw new InvalidInputException("Employee does not have this competence");
        }
        employeeRepository.removeCompetence(employeeId, competenceId);
    }

    // private hjælpemetoder

    // Tjekker, at navn og e-mail er udfyldt, og at e-mailen ikke tilhører en anden medarbejder.
    private void validate(Employee employee) {
        if (employee.getName() == null || employee.getName().isBlank()) {
            throw new InvalidInputException("Name cannot be empty");
        }
        if (employee.getEmail() == null || employee.getEmail().isBlank()) {
            throw new InvalidInputException("Email cannot be empty");
        }
        if (emailUsedByAnother(employee)) {
            throw new AlreadyExistsException("Email " + employee.getEmail() + " is already used");
        }
    }

    // Findes e-mailen hos en anden medarbejder?
    // Ved oprettelse af en ny medarbejder har man id'et 0, derfor er ingen "sig selv".)
    private boolean emailUsedByAnother(Employee employee) {
        for (Employee existing : employeeRepository.findAll()) {
            boolean isSameEmployee = existing.getId() == employee.getId();
            String existingEmail = existing.getEmail();

            if (!isSameEmployee && existingEmail != null && existingEmail.equalsIgnoreCase(employee.getEmail())) {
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

    public Map<Integer, List<Competence>> getCompetencesForEmployees(
            List<Employee> employees) {

        Map<Integer, List<Competence>> employeeCompetences = new HashMap<>();

        for (Employee employee : employees) {
            List<Competence> competences =
                    competenceRepository.findByEmployeeId(employee.getId());

            employeeCompetences.put(employee.getId(), competences);
        }

        return employeeCompetences;
    }
}
