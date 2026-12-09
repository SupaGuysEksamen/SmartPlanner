package dk.ek.smartplanner.service;

import dk.ek.smartplanner.exception.NotFoundException;
import dk.ek.smartplanner.exception.UnauthorizedAccessException;
import dk.ek.smartplanner.model.*;
import dk.ek.smartplanner.repository.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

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
    private final CompetenceRepository competenceRepository;


    public DashboardService(ProjectRepository projectRepository, TaskRepository taskRepository, TaskAssignmentRepository taskAssignmentRepository,
                            EmployeeRepository employeeRepository, TaskService taskService, CompetenceRepository competenceRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.employeeRepository = employeeRepository;
        this.taskService = taskService;
        this.competenceRepository = competenceRepository;
    }

    // Samlede timer for projektet og dets tilhørende delprojekter.
    public BigDecimal calculateTotalHours(int projectId, int requesterId) {

        checkAccess(projectId, requesterId);

        BigDecimal total = BigDecimal.ZERO;

        // nu lægger vi hovedopgavens timer oveni totalen
        for (Task task : getMainTasks(projectId)) {

            BigDecimal hours = taskService.getTotalHours(task);

            total = total.add(hours);
        }

        return total;
    }

    //Samlede timer delt med antal hverdage indtil projekts deadline
    public BigDecimal calculateDailyHoursNeeded(int projectId, int requesterId) {

        BigDecimal totalHours = calculateTotalHours(projectId, requesterId);
        Project project = projectRepository.findById(projectId);

        // EndDate/deadlinen er nødvendig for at regne det dagligtimebehov ud!
        if (project == null || project.getEndDate() == null) {
            return BigDecimal.ZERO;
        }

        // hvor hverdage er der tilbage ind deadline
        long days = countWorkdaysLeft(project);

        // Del timerne med dage indtil deadlinen
        return totalHours.divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP);
    }


    // Samlede allokerede timer pr. medarbejder på tværs af projektet og delprojekterne.
    public Map<Employee, BigDecimal> calculateWorkloadPerEmployee(int projectId, int requesterId) {

        checkAccess(projectId, requesterId);

        Map<Integer, BigDecimal> employeeHours = new HashMap<>();

        for (Task task : getAllTasks(projectId)) {

            List<TaskAssignment> assignments =
                    taskAssignmentRepository.findByTaskId(task.getId());

            for (TaskAssignment assignment : assignments) {

                int employeeId = assignment.getEmployeeId();

                BigDecimal currentHours = employeeHours.getOrDefault(
                        employeeId, BigDecimal.ZERO);

                employeeHours.put(employeeId,
                        currentHours.add(assignment.getAllocatedHours()));
            }
        }

        Map<Employee, BigDecimal> workload = new HashMap<>();

        for (Map.Entry<Integer, BigDecimal> entry : employeeHours.entrySet()) {

            Employee employee = employeeRepository.findById(entry.getKey());

            if (employee != null) {
                workload.put(employee, entry.getValue());
            }
        }

        return workload;
    }


    // udregner den samlede arbejdsbelastning (timmer) for medarbejder der indgår i userens hovedprojekter
    public Map<Employee, BigDecimal> calculateTotalWorkloadPerEmployee(int requesterId) {

        Map<Employee, BigDecimal> totalWorkload = new HashMap<>();

        for (Employee employee : employeeRepository.findAll()) {
            totalWorkload.put(employee, BigDecimal.ZERO);
        }

        for (Project project : getDashboardProjects(requesterId)) {
            Map<Employee, BigDecimal> projectWorkload = calculateWorkloadPerEmployee(project.getId(), requesterId);

            for (Employee employee : totalWorkload.keySet()) {
                BigDecimal currentHours = totalWorkload.get(employee);
                BigDecimal projectHours = projectWorkload.getOrDefault(employee, BigDecimal.ZERO);
                totalWorkload.put(employee, currentHours.add(projectHours));
            }
        }

        return totalWorkload;
    }

    public Map<Competence, BigDecimal> calculateWorkloadPerCompetence(int projectId, int requesterId) {

        checkAccess(projectId, requesterId);

        Map<Integer, BigDecimal> employeeHours = new HashMap<>();

        for (Task task : getAllTasks(projectId)) {

            List<TaskAssignment> assignments =
                    taskAssignmentRepository.findByTaskId(task.getId());

            for (TaskAssignment assignment : assignments) {

                int employeeId = assignment.getEmployeeId();

                BigDecimal currentHours =
                        employeeHours.getOrDefault(employeeId, BigDecimal.ZERO);

                employeeHours.put(employeeId,
                        currentHours.add(assignment.getAllocatedHours()));
            }
        }

        Map<Competence, BigDecimal> workload = new HashMap<>();

        for (Competence competence : competenceRepository.findAll()) {

            BigDecimal totalHours = BigDecimal.ZERO;

            List<Employee> employees =
                    employeeRepository.findByCompetenceId(competence.getId());

            for (Employee employee : employees) {

                totalHours = totalHours.add(
                        employeeHours.getOrDefault(employee.getId(), BigDecimal.ZERO));
            }

            workload.put(competence, totalHours);
        }

        return workload;
    }


    // metode til at skildre forskellige statusser for hinanden (Afsluttet, forsinket, tæt på deadline og ikke startet på endnu og i gang.
    public String getProjectStatus(int projectId, int requesterId) {

        checkAccess(projectId, requesterId);

        List<Task> tasks = getAllTasks(projectId);
        Project project = projectRepository.findById(projectId);

        //tjekker i følgende rækkefølge
        if (tasks.isEmpty()) {
            return "ingen opgaver";
        }
        if (allTasksHaveStatus(tasks, DONE)) {
            return "Afsluttet";
        }
        if (isOverdue(project)) {
            return "forsinket";
        }

        if (isCloseToDeadline(project)) {
            return "Tæt på deadline";
        }
        if (allTasksHaveStatus(tasks, TODO)) {
            return " ikke påbegyndt";
        }
        return "i gang";
    }


    // private hjælpemetoder


// Adgangstjek metode

    /// Tjekker om brugeren er medlem af projektet, hvis nej kastes en custom exception.
    private void checkAccess(int projectId, int requesterId) {

        Project project = projectRepository.findById(projectId);

        if (project == null) {
            throw new NotFoundException("Project", projectId);
        }

        //går helt til toppen og tjekker hovedprojektet (det første uden en forældre)
        while (project.getParentProjectId() != null) {

            int parentId = project.getParentProjectId();
            project = projectRepository.findById(parentId);

            if (project == null) {
                throw new NotFoundException("Projektet findes ikke", parentId);
            }
        }
        // tjekker om brugeren har adgang, der kommer kun en fejlbesked hvis der ikke er adgang.
        for (Project myProject : projectRepository.findTopLevelByUserId(requesterId)) {

            if (myProject.getId() == project.getId()) {
                return;
            }
        }
        throw new UnauthorizedAccessException();
    }


    // Samler alle opgaver i projektet og i alle dets delprojekter (rekursivt).
    private List<Task> getAllTasks(int projectId) {
        List<Task> tasks = new ArrayList<>(taskRepository.findByProjectId(projectId));

        // metoden klader sig selv
        for (Project subProject : projectRepository.findByParentProjectId(projectId)) {
            tasks.addAll(getAllTasks(subProject.getId()));
        }
        return tasks;
    }

    // Alle hovedopgaver som ingen forældre har i dens tilhørende projekter/delprojekter
    // Delopgaver springes over da de bliver lægget til i hovedopgaverne
    private List<Task> getMainTasks(int projectId) {
        List<Task> mainTasks = new ArrayList<>();

        for (Task task : getAllTasks(projectId)) {
            if (task.getParentTaskId() == null) {
                mainTasks.add(task);
            }
        }
        return mainTasks;
    }

    // metode til hvornår et projekt starter

    // Vi tæller fra i dage, eller fra projektets startdato, hvis projektet først starter senere.
    private LocalDate getStartDate(Project project) {
        LocalDate today = LocalDate.now();

        if (project.getStartDate() != null && project.getStartDate().isAfter(today)) {
            return project.getStartDate();
        }
        return today;
    }

    // metode til at tælle arbejdsdage

    // Tæller hverdage M -> F = 5 dage.
    private long countWorkdays(LocalDate start, LocalDate end) {
        long days = 0;
        LocalDate date = start;

        //while loop indtil vi ikke er inden slutdato
        while (!date.isAfter(end)) {
            DayOfWeek day = date.getDayOfWeek();

            //Vi vil kun tælle hverdagene altså Mandag til Fredag.
            if (day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY) {
                days++;
            }

            // for så at gå videre til den næste dag
            date = date.plusDays(1);
        }
        return days;
    }

    // metode til at finde ud hvor mange der er tilbage ift deadline
    // Tælle antal hverdage der er fra startdato til slutdato af projektet - der er altid mindst 1 dag tilbage!
    private long countWorkdaysLeft(Project project) {
        LocalDate start = getStartDate(project);
        long days = countWorkdays(start, project.getEndDate());

        //ingen hverdage tilbage = overskredet deadline : så resten skal laves på dagen!
        if (days < 1) {
            return 1;
        }
        return days;
    }

    //status metoder

    /// Har alle opgaver den givne status? Én opgave med en anden status giver et nej.
    private boolean allTasksHaveStatus(List<Task> tasks, String status) {
        for (Task task : tasks) {
            if (!status.equals(task.getStatus())) {
                return false;
            }
        }
        return true;
    }

    // Er deadline passeret? uden en deadline kan projektet ikke være forsinket.
    private boolean isOverdue(Project project) {
        if (project.getEndDate() == null) {
            return false;
        }
        return project.getEndDate().isBefore(LocalDate.now());
    }

    // Er der få hverdage tilbage ift deadlinen.
    private boolean isCloseToDeadline(Project project) {
        if (project.getEndDate() == null) {
            return false;
        }

        long workdaysLeft = countWorkdays(LocalDate.now(), project.getEndDate());
        return workdaysLeft <= DAYS_CLOSE_TO_DEADLINE;
    }

    public List<Project> getDashboardProjects(int requesterId) {

        return projectRepository.findTopLevelByUserId(requesterId);
    }

    public int getActiveProjectCount(int requesterId) {

        int count = 0;

        for (Project project : getDashboardProjects(requesterId)) {

            if (!getProjectStatus(project.getId(), requesterId).equals("Afsluttet")) {
                count++;
            }
        }
        return count;
    }

    public BigDecimal calculateTotalHoursForUser(int requesterId) {

        BigDecimal total = BigDecimal.ZERO;

        for (Project project : getDashboardProjects(requesterId)) {

            total = total.add(calculateTotalHours(project.getId(), requesterId));
        }

        return total;
    }

    public int getProjectsNearDeadlineCount(int requesterId) {

        int count = 0;

        for (Project project : getDashboardProjects(requesterId)) {

            if (!isOverdue(project) && isCloseToDeadline(project) && !getProjectStatus(project.getId(), requesterId).equals("Afsluttet")) {
                count++;
            }
        }

        return count;
    }

    public List<WorkloadOverview> getWorkloadOverview(int requesterId) {

        BigDecimal weeklyCapacity = BigDecimal.valueOf(37);

        Map<Employee, BigDecimal> weeklyHoursByEmployee = new LinkedHashMap<>();

        for (Employee employee : employeeRepository.findAll()) {

            weeklyHoursByEmployee.put(employee, BigDecimal.ZERO);
        }

        List<Project> projects = getDashboardProjects(requesterId);

        for (Project project : projects) {

            LocalDate startDate = project.getStartDate();
            LocalDate endDate = project.getEndDate();

            if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
                continue;
            }

            long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;

            BigDecimal projectWeeks = BigDecimal.valueOf(days).divide(BigDecimal.valueOf(7), 4, RoundingMode.HALF_UP);

            Map<Employee, BigDecimal> projectWorkload = calculateWorkloadPerEmployee(project.getId(), requesterId);

            for (Employee employee : projectWorkload.keySet()) {

                BigDecimal hours = projectWorkload.get(employee);

                BigDecimal weeklyHours = hours.divide(projectWeeks, 2, RoundingMode.HALF_UP);

                BigDecimal currentWeeklyHours = weeklyHoursByEmployee.get(employee);

                if (currentWeeklyHours == null) {
                    currentWeeklyHours = BigDecimal.ZERO;
                }

                weeklyHoursByEmployee.put(employee, currentWeeklyHours.add(weeklyHours));
            }
        }
        List<WorkloadOverview> overview = new ArrayList<>();

        for (Employee employee : weeklyHoursByEmployee.keySet()) {

            BigDecimal weeklyHours = weeklyHoursByEmployee.get(employee);

            BigDecimal workloadPercentage = weeklyHours.multiply(BigDecimal.valueOf(100)).divide(weeklyCapacity, 1, RoundingMode.HALF_UP);

            WorkloadOverview workload = new WorkloadOverview(employee.getName(), weeklyHours, weeklyCapacity, workloadPercentage);

            overview.add(workload);
    }
        return overview;
}

    public Map<Integer, BigDecimal> getProjectHours(
            List<Project> projects, int requesterId) {

        Map<Integer, BigDecimal> projectHours = new HashMap<>();

        for (Project project : projects) {
            BigDecimal hours = calculateTotalHours(
                    project.getId(), requesterId);

            projectHours.put(project.getId(), hours);
        }

        return projectHours;
    }

}