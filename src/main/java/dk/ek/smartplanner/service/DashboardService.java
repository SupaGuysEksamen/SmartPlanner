package dk.ek.smartplanner.service;

import com.sun.source.tree.AssignmentTree;
import dk.ek.smartplanner.model.Employee;
import dk.ek.smartplanner.model.Project;
import dk.ek.smartplanner.model.Task;
import dk.ek.smartplanner.model.TaskAssignment;
import dk.ek.smartplanner.repository.EmployeeRepository;
import dk.ek.smartplanner.repository.ProjectRepository;
import dk.ek.smartplanner.repository.TaskAssignmentRepository;
import dk.ek.smartplanner.repository.TaskRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    // hvilke statusværdier skal vi bruge - jeg indtil videre bare brugt nogle simple værdier
    private static final String DONE = "DONE";
    private static final String TODO = "TODO";

    // Definere hvornår statussen "TÆT PÅ DEADLINE" hvilket vil være 5 dage indtil deadlinen
    private static final int DAYS_CLOSE_TO_DEADLINE = 5;

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final TaskAssignmentRepository taskAssignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final TaskService taskService;

    public DashboardService(ProjectRepository projectRepository, TaskRepository taskRepository, TaskAssignmentRepository taskAssignmentRepository,
                            EmployeeRepository employeeRepository, TaskService taskService){
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.employeeRepository = employeeRepository;
        this.taskService = taskService;
    }

    // Samlede timer for projektet og dets tilhørende delprojekter.
    public BigDecimal calculateTotalHours(int projectId, int requesterId) {
        checkAccess(projectId, requesterId);

        BigDecimal total = BigDecimal.ZERO;

        // nu lægger vi hovedopgavens timer oveni totalen
        for (Task task : getMainTasks(projectId)) {
            BigDecimal hours = taskService.getEffectiveHours(task);
        }

        return total;
    }

    //Samlede timer delt med antal hverdage indtil projekts deadline
    public BigDecimal calcualteDailyHoursNeeded(int projectId, int requesterId) {
        BigDecimal totalHours = calculateTotalHours(projectId, requesterId);
        Project project = projectRepository.findById(projectId);

        // EndDate/deadlinen er nødvendig for at regne det dagligtimebehov ud!
        if (project.getEndDate() == null) {
            return BigDecimal.ZERO;
        }

        // hvor hverdage er der tilbage ind deadline
        long days = countWorkdaysLeft(project);

        // Del timerne med dage indtil deadlinen
        return totalHours.divide(BigDecimal.valueOf(days));
        // der kan evt. opstå fejl fordi decimalerne kan blive uendelig
    }



    /// Samlede allokerede timer pr. medarbejder på tværs af projektet og delprojekterne.
    public Map<Employee, BigDecimal> calculateWorkloadPerEmployee(int projectId, int requesterId){
      checkAccess(projectId, requesterId);

      Map<Employee, BigDecimal> workload = new HashMap<>();

      //går alle opgaver igennem
        for (Task task: getAllTasks(projectId)) {
            List<TaskAssignment> assignments = taskAssignmentRepository.findByTaskId(task.getId());

            // + går alle tildelinger igennem på en opgave
            for (TaskAssignment assignment : assignments) {
                Employee employee = employeeRepository.findById(assignment.getEmployeeId());
                addHours(workload, employee, assignment.getAllocatedHours());
            }
        }
        return workload;
    }


// metode til at skildre forskellige statusser for hinanden (Afsluttet, forsinket, tæt på deadline og ikke startet på endnu og i gang.
    public String getProjectStatus( int projectId, int requesterId){
        checkAccess(projectId, requesterId);

        List<Task> tasks = getAllTasks(projectId);
        Project project = projectRepository.findByParentProjectId(projectId);

        //tjekker i følgende rækkefølge
        if (tasks.isEmpty()){
            return "ingen opgaver";
        }
        if (allTasksHaveStatus(tasks, DONE)){
            return "Afsluttet";
        }
        if (isOverdue(project)){
            return "forsinket";
        }

        if (isCloseToDeadline(project)){
            return "Tæt på deadline";
        }
        if (allTasksHaveStatus(tasks, TODO)){
            return " ikke påbegyndt";
        }
        return "i gang";
    }


    // private hjælpemetoder


// Adgangstjek metode
    /// Tjekker om brugeren er medlem af projektet, hvis nej kastes en custom exception.
    private void checkAccess(int projectId, int requesterId){
        Project project = projectRepository.findByParentProjectId(projectId);


        //går helt til toppen og tjekker hovedprojektet (det første uden en forældre)
        while (project.getParentProjectId() != null){
            project = projectRepository.findById(project.getParentProjectId());

            // tjekker om brugeren har adgang, der kommer kun en fejlbesked hvis der ikke er adgang.
            for (Project myProject :
            projectRepository.findByParentProjectId(requesterId)){
                if (myProject.getId() == project.getId()){
                    return;
                }
            }
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
    }

    // Metode til tilføjelse af timeer til medarbejdere

    /// Lægger timer til en medarbejder i listen.
    /// hvis medarbejderen ikke er på listen bliver de påsatte timerne personens start i listen.
    private void addHours(Map<Employee, BigDecimal> workload, Employee employee, BigDecimal hours){
        // findes medarbejderen på listen
        if (workload.containsKey(employee)) {
            // hvis ja? hent timerne for den medarbejderen?
            BigDecimal current = workload.get(employee);

            // tildel de nye timer til medarbejderen og opdatere listen
            workload.put(employee, current.add(hours));

            // hvis medarbejderen ikke er på listen fordi personen er ny - så bliver de nye timer personens timer på listen
        }else{
            workload.put(employee, hours);
        }
    }

    //Task metoder

    /// Samler alle opgaver i projektet og i alle dets delprojekter (rekursivt).
    private List<Task> getAllTasks(int projectId){
        List<Task> tasks = new ArrayList<>(taskRepository.findByProjectId(projectId));

        // metoden klader sig selv
        for ( Project subProject : projectRepository.findByParentProjectId(projectId)){
            tasks.addAll(getAllTasks(subProject.getId()));
        }
        return tasks;
    }

    /// Alle hovedopgaver som ingen forældre har i dens tilhørende projekter/delprojekter
    /// Delopgaver springes over da de bliver lægget til i hovedopgaverne
    private List<Task> getMainTasks(int projectId){
        List<Task> mainTasks = new ArrayList<>();

        for (Task task : getAllTasks(projectId)){
            if (task.getParentTaskId() == null){
                mainTasks.add(task);
            }
        }
        return mainTasks;
    }

    // metode til hvornår et projekt starter

    /// Vi tæller fra i dage, eller fra projektets startdato, hvis projektet først starter senere.
    private LocalDate getStartDate (Project project){
        LocalDate today = LocalDate.now();

        if (project.getStartDate() != null && project.getStartDate().isAfter(today)){
            return project.getStartDate();
        }
        return today;
    }

    // metode til at tælle arbejdsdage

    /// Tæller hverdage M -> F = 5 dage.
    private long countWorkdays(LocalDate start,  LocalDate end){
        long days = 0;
        LocalDate date = start;

        //while loop indtil vi ikke er inden slutdato
        while (!date.isAfter(end)){
            DayOfWeek day = date.getDayOfWeek();

            //Vi vil kun tælle hverdagene altså Mandag til Fredag.
            if (day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY){
                days++;
            }

            // for så at gå videre til den næste dag
            date = date.plusDays(1);
        }
        return days;
    }

    // metode til at finde ud hvor mange der er tilbage ift deadline
    /// Tælle antal hverdage der er fra startdato til slutdato af projektet - der er altid mindst 1 dag tilbage!
    private long countWorkdaysLeft(Project project){
        LocalDate start = getStartDate(project);
        long days = countWorkdays(start, project.getEndDate());

        //ingen hverdage tilbage = overskredet deadline : så resten skal laves på dagen!
        if (days < 1){
            return 1;
        }
        return days;
    }

    //status metoder

    /// Har alle opgaver den givne status? Én opgave med en anden status giver et nej.
    private boolean allTasksHaveStatus(List<Task> tasks, String status){
        for (Task task : tasks) {
            if (!status.equals(task.getStatus())){
                return false;
            }
        }
        return true;
    }

    /// Er deadline passeret? uden en deadline kan projektet ikke være forsinket.
    private boolean isOverdue(Project project){
        if (project.getEndDate() == null){
            return false;
        }
        return project.getEndDate().isBefore(LocalDate.now());
    }

    /// Er der få hverdage tilbage ift deadlinen.
    private boolean isCloseToDeadline(Project project){
        if (project.getEndDate() == null) {
            return false;
        }

        long workdaysLeft = countWorkdays(LocalDate.now(), project.getEndDate());
        return workdaysLeft <= DAYS_CLOSE_TO_DEADLINE;
    }

}