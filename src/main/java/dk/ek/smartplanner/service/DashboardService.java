package dk.ek.smartplanner.service;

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
import java.math.RoundingMode;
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

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final TaskAssignmentRepository taskAssignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final TaskService taskService;

    public DashboardService(ProjectRepository projectRepository, TaskRepository taskRepository, TaskAssignmentRepository taskAssignmentRepository,
                            EmployeeRepository employeeRepository, TaskService taskService) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.employeeRepository = employeeRepository;
        this.taskService = taskService;
    }


    /// Samlede timer for projektet og alle dets delprojekter.
    public BigDecimal calculateTotalHours(int projectId, int requesterId) {
        checkAccess(projectId, requesterId);

        BigDecimal total = BigDecimal.ZERO;
        for (Task task : getAllTasks(projectId)) {

            // Kun hovedopgaver: delopgaver tælles med via deres forælder (getEffectiveHours)
            if (task.getParentTaskId() == null) {
                total = total.add(taskService.getEffectiveHours(task));
            }
        }
        return total;
    }


    /// Samlede timer delt med antal hverdage til deadline.
    public BigDecimal calculateDailyHoursNeeded(int projectId, int requesterId) {
        BigDecimal totalHours = calculateTotalHours(projectId, requesterId);
        Project project = projectRepository.findById(projectId);

        // uden deadline kan vi ikke regne et dagligt behov ud
        if (project.getEndDate() == null) {
            return BigDecimal.ZERO;
        }

        // tæller fra startdatoen når projektet starter.
        LocalDate start = LocalDate.now();
        if (project.getStartDate() != null && project.getStartDate().isAfter(start)) {
            start = project.getStartDate();
        }

        // ingen hverdage tilbage: alt skal laves på én dag
        long days = countWorkdays(start, project.getEndDate());
        if (days < 1) {
            days = 1;
        }

        return totalHours.divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP);
    }


    /// Samlede allokerede timer pr. medarbejder på tværs af projektet og delprojekterne.
    public Map<Employee, BigDecimal> calculateWorkloadPerEmployee(int projectId, int requesterId) {
        checkAccess(projectId, requesterId);

        Map<Employee, BigDecimal> workload = new HashMap<>();

        for (Task task : getAllTasks(projectId)) {
            for (TaskAssignment assignment : taskAssignmentRepository.findByTaskId(task.getId())) {
                Employee employee = employeeRepository.findById(assignment.getEmployeeId());

                // Lægger timerne oveni det, hvis medarbejderen allerede har andre timer, ellers starter medarbejderen på 0
                BigDecimal current = workload.getOrDefault(employee, BigDecimal.ZERO);
                workload.put(employee, current.add(assignment.getAllocatedHours()));
            }
        }
        return workload;
    }



    /// Afsluttet hvis alle opgaver er færdige, Forsinket hvis deadline er passeret, ellers I gang.
    // Der kan implementeres flere statusser eller ændre nogle - har bare taget det simple udgangspunkt
    public String getProjectStatus(int projectId, int requesterId) {
        checkAccess(projectId, requesterId);

        List<Task> tasks = getAllTasks(projectId);
        if (tasks.isEmpty()) {
            return "Ingen opgaver";
        }

        boolean allDone = true;
        for (Task task : tasks) {
            if (!DONE.equals(task.getStatus())) {
                allDone = false;
            }
        }
        if (allDone) {
            return "Afsluttet";
        }

        Project project = projectRepository.findById(projectId);
        if (project.getEndDate() != null && project.getEndDate().isBefore(LocalDate.now())) {
            return "Forsinket";
        }
        return "I gang";
    }

    // Hjælpemetoder

    /// Tæller hverdage (mandag til fredag) fra start til slut, begge dage medregnet.
    private long countWorkdays(LocalDate start, LocalDate end) {
        long days = 0;
        LocalDate date = start;

        // så længe vi ikke er forbi slutdatoen
        while (!date.isAfter(end)) {
            DayOfWeek day = date.getDayOfWeek();

            // kun hverdage tæller
            if (day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY) {
                days++;
            }
            // gå en dag frem
            date = date.plusDays(1);
        }
        return days;
    }

    /// Samler alle opgaver i projektet og i alle dets delprojekter (rekursivt).
    private List<Task> getAllTasks(int projectId) {
        List<Task> tasks = new ArrayList<>(taskRepository.findByProjectId(projectId));

        // metoden kalder sig selv
        for (Project subProject : projectRepository.findByParentProjectId(projectId)) {
            tasks.addAll(getAllTasks(subProject.getId()));
        }
        return tasks;
    }

    /// Tjekker, at brugeren er medlem af hovedprojektet. Ellers kastes en CUSTOM EXCEPTION.
    private void checkAccess(int projectId, int requesterId) {
        Project project = projectRepository.findById(projectId);

        // Gå op til hovedprojektet (det uden forælder)
        while (project.getParentProjectId() != null) {
            project = projectRepository.findById(project.getParentProjectId());
        }

        // Er hovedprojektet blandt brugerens projekter?
        for (Project myProject : projectRepository.findTopLevelByUserId(requesterId)) {
            if (myProject.getId() == project.getId()) {
                return;
            }
        }
        throw new IllegalArgumentException("CUSTOM EXCEPTION");
    }
}