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

//Servicen for medarbejdere og tildeling af kompetencer
@Service
public class EmployeeService {

    // giver addgangen til medarbejdere/employee og kompetencer/competence i databasen
    private final EmployeeRepository employeeRepository;
    private final CompetenceRepository competenceRepository;

    // konstruktør injicere - giver adgang til databasen via repository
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

    //henter id'erne på de kompetencer som en medarbejder har.
    public List<Integer> getCompetenceIds(int employeeId) {

        List<Integer> competenceIds = new ArrayList<>();

        //henter medarbejderens kompetencer og gemmer kun kompetenceId'et
        for (Competence competence : getCompetences(employeeId)){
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

        //henter den nyoprettede medarbejder via email, så vi kender id'et databasen gav den
        Employee createdEmployee = employeeRepository.findByEmail(employee.getEmail());

        //påsæætter kompetencer til medarbejderen
        if (competenceIds != null) {
            for (Integer competenceId : competenceIds) {
                addCompetence(createdEmployee.getId(), competenceId);
            }
        }
    }

    //opdaterer en medarbejder og får kompetencerne til at passe med dem, som er valgt
    public void updateEmployee(Employee employee, List<Integer> competenceIds) {

        // tjekker gyldigt input, ellers kastes en fejlbesked
        validate(employee);
        employeeRepository.update(employee);

        //henter de kompetencer medarbejerne allerede har, så de sammenlignes med de valgte
        List<Integer> existingCompetenceIds = getCompetenceIds(employee.getId());

        //Hvis der ikke er valgt nogle kompetencer bruges en tom liste
        if (competenceIds == null) {
            competenceIds= new ArrayList<>();
        }

        //fjerner kompetencerne medarbejderen havde, som fravælges fra listen
        for(Integer existingId : existingCompetenceIds) {
            if(!competenceIds.contains(existingId)) {
                removeCompetence(employee.getId(), existingId);
            }
        }

        //tilføjer de valgte kompentencer medarbejderen ik havde før på sin liste
        for (Integer selectedId : competenceIds) {
            if(!existingCompetenceIds.contains(selectedId)) {
                addCompetence(employee.getId(), selectedId);
            }
        }
    }

    // Sletter en medarbejder medarbejder m. tildelinger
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

        //navn må ikke være null eller af mellemrum
        if (employee.getName() == null || employee.getName().isBlank()) {
            throw new InvalidInputException("Name cannot be empty");
        }

        //det samme for email
        if (employee.getEmail() == null || employee.getEmail().isBlank()) {
            throw new InvalidInputException("Email cannot be empty");
        }

        // emailen skal være unik - tjekker om en anden medarbejder allerede har emailen
        if (emailUsedByAnother(employee)) {
            throw new AlreadyExistsException("Email " + employee.getEmail() + " is already used");
        }
    }

    // Findes e-mailen hos en anden medarbejder?
    // Ved oprettelse af en ny medarbejder har man id'et 0, derfor er ingen "sig selv".)
    private boolean emailUsedByAnother(Employee employee) {

        //går igennem alle medarbejdere
        for (Employee existing : employeeRepository.findAll()) {

            //ved opdatering medarbejderen, beholder man sin egen email, så vi tjekker om det er det samme medarbejder-ID
            boolean isSameEmployee = existing.getId() == employee.getId();
            String existingEmail = existing.getEmail();

            //emailen er brugt hvis en anden medarbejdere har den.
            if (!isSameEmployee && existingEmail != null && existingEmail.equalsIgnoreCase(employee.getEmail())) {
                return true;
            }
        }
        return false;
    }

    // Har medarbejderen allerede den kompetence?
    private boolean hasCompetence(int employeeId, int competenceId) {

        //henter medarbejderens kompetencer og tjekker for den ønskede kompetence

        for (Competence competence : getCompetences(employeeId)) {
            if (competence.getId() == competenceId) {
                return true;
            }
        }
        return false;
    }

    //henter kompetencerne for en liste af medarbejdere
    public Map<Integer, List<Competence>> getCompetencesForEmployees(
            List<Employee> employees) {

        Map<Integer, List<Competence>> employeeCompetences = new HashMap<>();

        //henter kompetencerne for hver af medarbejderne og derefter gemmer kompetencerne under medarbejderens-Id
        for (Employee employee : employees) {
            List<Competence> competences = getCompetences(employee.getId());

            employeeCompetences.put(employee.getId(), competences);
        }

        return employeeCompetences;
    }
}
