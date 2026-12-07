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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TaskService {
    private final TaskRepository taskRepository;
    private final TaskAssignmentRepository taskAssignmentRepository;
    private final ProjectRepository projectRepository;
    private final EmployeeRepository employeeRepository;

    public TaskService(TaskRepository taskRepository, TaskAssignmentRepository taskAssignmentRepository, ProjectRepository projectRepository, EmployeeRepository employeeRepository) {
        this.taskRepository = taskRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.projectRepository = projectRepository;
        this.employeeRepository = employeeRepository;
    }

    // oprettelse af en opgave eller delopgave
    public void createTask(Task task, int requesterId) {

        // private metoder
        checkAccess(task.getProjectId(), requesterId);
        validate(task);

        if (task.getParentTaskId() != null) {

            Task parent = taskRepository.findById(task.getParentTaskId());

            if (parent == null) {
                throw new IllegalArgumentException("Hovedopgaven findes ikke");
            }
            if (parent.getProjectId() != task.getProjectId()) {
                throw new IllegalArgumentException("CUSTOM EXCEPTION - delopgaven skal høre til hovedopgaven ");
            }
        }
        taskRepository.create(task);
    }

    // finder/viser alle hovedopgaver inden for et projekt
    public List<Task> getTaskByProject(int projectId, int requesterId) {

        //privat metode
        checkAccess(projectId, requesterId);

        List<Task> mainTasks = new ArrayList<>();
        for (Task task : taskRepository.findByProjectId(projectId)) {
            if (task.getParentTaskId() == null) {
                mainTasks.add(task);
            }
        }
        return mainTasks;
    }

    public List<Task> getTasks(int projectId, int requesterId) {

        checkAccess(projectId, requesterId);

        return taskRepository.findByProjectId(projectId);
    }

    //henter alle delopgaver til en hovedopgave
    public List<Task> getSubTasks(int parentTaskId, int requesterId) {
        //privat metode
        checkAccessToTask(parentTaskId, requesterId);

        return taskRepository.findByParentTaskId(parentTaskId);
    }

    public Task getTaskById(int taskId, int requesterId) {
        checkAccessToTask(taskId,requesterId);

        Task task = taskRepository.findById(taskId);

        if (task == null){
            throw new IllegalArgumentException("opgaven findes ik");
        }
        return task;
    }

    // opdatere en opgave eller delopgave uden der bliver flyttet rundt i dens placering.
    public void updateTask(Task task, int requesterId) {

        //private metoder
        checkAccessToTask(task.getId(), requesterId);
        validate(task);

        Task existing = taskRepository.findById(task.getId());

        if (existing == null) {
            throw new IllegalArgumentException("Opgaven findes ikke");
        }

        task.setProjectId(existing.getProjectId());
        task.setParentTaskId(existing.getParentTaskId());

        //opdatere enten hovedopgaven eller delopgaven, hvis adgangen og det ændret er godkendt
        taskRepository.update(task);
    }

    // slette en opgave - alt under en opgave slettes også via DELETE ON CASCADE i sql
    public void deleteTask(int taskId, int requesterId) {
        //privat metode
        checkAccessToTask(taskId, requesterId);

        // sletter opgave hvis adgangen er godkendt
        taskRepository.deleteByParentTaskId(taskId);
        taskRepository.delete(taskId);
    }

    // tildeler en opgave til en medarbejdere
    public void assignToEmployee(int taskId, int employeeId, BigDecimal allocatedHours, int requesterId) {

        //privat metode
        checkAccessToTask(taskId, requesterId);

        if (allocatedHours == null || allocatedHours.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(" CE - tildelte timer skal være mere end 0");
        }

        Employee employee = employeeRepository.findById(employeeId);

        if (employee == null) {
            throw new IllegalArgumentException("Medarbejderen findes ikke");
        }

        if (!taskRepository.findByParentTaskId(taskId).isEmpty()) {
            throw new IllegalArgumentException(" CE - du kan ikke tildele timer på enopgave hvis opgaven har delopgaver");
        }

        //privat metode
        if (isAssigned(taskId, employeeId)) {
            throw new IllegalArgumentException("CE - medarbejderen har tildelt denne opgave");
        }

        taskAssignmentRepository.create(new TaskAssignment(taskId, employeeId, allocatedHours));
    }

    // fjerner en oåpgave fra en medarbejdere
    public void removeFromEmployee(int taskId, int employeeId, int requesterId) {
        //privat metode
        checkAccessToTask(taskId, requesterId);

        taskAssignmentRepository.delete(taskId, employeeId);
    }

    //henter og viser tildelinger til en opgave
    public List<TaskAssignment> getAssignments(int taskId) {
        return taskAssignmentRepository.findByTaskId(taskId);
    }

    public List<Map<String, Object>> getAllocationsByProject(int projectId, int requesterId) {

        checkAccess(projectId, requesterId);

        List<Map<String, Object>> allocations = new ArrayList<>();

        for (Task task : taskRepository.findByProjectId(projectId)) {

            List<TaskAssignment> assignments =
                    taskAssignmentRepository.findByTaskId(task.getId());

            for (TaskAssignment assignment : assignments) {

                Employee employee =
                        employeeRepository.findById(assignment.getEmployeeId());

                if (employee != null) {

                    Map<String, Object> allocation = new HashMap<>();

                    allocation.put("taskName", task.getName());
                    allocation.put("employeeName", employee.getName());
                    allocation.put("allocatedHours", assignment.getAllocatedHours());

                    allocations.add(allocation);
                }
            }
        }

        return allocations;
    }

    public BigDecimal getTotalHours(Task task) {

        List<Task> subTasks = taskRepository.findByParentTaskId(task.getId());

        if (subTasks.isEmpty()) {
            //privat metode
            return ownHours(task);
        }
        BigDecimal sum = BigDecimal.ZERO;

        for (Task subTask : subTasks) {
            sum = sum.add(getTotalHours(subTask));
        }
        return sum;
    }

    /// Private hjælpemetoder

    //returner opgavens egne estimerede timer eller 0 hvis estimatet er null
    private BigDecimal ownHours(Task task) {
        if (task.getEstimatedHours() == null) {
            return BigDecimal.ZERO;
        }
        return task.getEstimatedHours();
    }

    // tjekker om at opgave navnet og/eller estimerede timer er ugydlige (negative timer)
    private void validate(Task task) {
        if (task.getName() == null || task.getName().isBlank()) {
            throw new IllegalArgumentException("CE - navn skal udfyldes");
        }
        if (task.getEstimatedHours() != null && task.getEstimatedHours().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("CE - estimattimerne må ikke være negative");
        }
        if (task.getStartDate() != null && task.getEndDate() != null && task.getEndDate().isBefore(task.getStartDate())) {
            throw new IllegalArgumentException(" CE - deadline må ikke være før startup og dato må ikke være null");
        }
    }

    //tjekker om medarbejderen allerede er tildelt opgaven
    private boolean isAssigned(int taskId, int employeeId) {
        for (TaskAssignment assignment : taskAssignmentRepository.findByTaskId(taskId)) {
            if (assignment.getEmployeeId() == employeeId) {
                return true;
            }
        }
        return false;
    }

    // tjekker om brugeren er medlem af hovedprojektet - hvis nej kastes en fejlbesked
    private void checkAccessToTask(int taskId, int requesterId) {

        Task task = taskRepository.findById(taskId);

        if (task == null) {
            throw new IllegalArgumentException("Opgaven findes ikke");
        }

        checkAccess(task.getProjectId(), requesterId);
    }

    private void checkAccess(int projectId, int requesterId) {

        Project project = projectRepository.findById(projectId);

        if (project == null) {
            throw new IllegalArgumentException("Projektet findes ikke");
        }

        // Finder hovedprojektet
        while (project.getParentProjectId() != null) {

            project = projectRepository.findById(project.getParentProjectId());

            if (project == null) {
                throw new IllegalArgumentException("Hovedprojektet findes ikke");
            }
        }

        // Kontrollerer om brugeren er medlem af hovedprojektet
        for (Project myProject : projectRepository.findTopLevelByUserId(requesterId)) {

            if (myProject.getId() == project.getId()) {
                return;
            }
        }

        throw new IllegalArgumentException("Brugeren har ikke adgang til dette projekt");
    }
}
