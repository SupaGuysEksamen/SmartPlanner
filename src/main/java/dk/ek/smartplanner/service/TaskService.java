package dk.ek.smartplanner.service;

import dk.ek.smartplanner.exception.AlreadyExistsException;
import dk.ek.smartplanner.exception.InvalidInputException;
import dk.ek.smartplanner.exception.NotFoundException;
import dk.ek.smartplanner.exception.UnauthorizedAccessException;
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
                throw new NotFoundException("Task", task.getParentTaskId());
            }
            if (parent.getProjectId() != task.getProjectId()) {
                throw new InvalidInputException("A subtask must belong to the same project as its main task");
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
            throw new NotFoundException("Task", taskId);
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
            throw new NotFoundException("Task", task.getId());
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
            throw new InvalidInputException("Allocated hours must be more than 0");
        }

        Employee employee = employeeRepository.findById(employeeId);

        if (employee == null) {
            throw new NotFoundException("Employee", employeeId);
        }

        if (!taskRepository.findByParentTaskId(taskId).isEmpty()) {
            throw new InvalidInputException("Hours cannot be assigned to a task that has subtasks");
        }

        //privat metode
        if (isAssigned(taskId, employeeId)) {
            throw new AlreadyExistsException("Employee is already assigned to this task");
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

                    allocation.put("taskId", task.getId());
                    allocation.put("employeeId", employee.getId());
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
            throw new InvalidInputException("Task name cannot be empty");
        }
        if (task.getEstimatedHours() != null && task.getEstimatedHours().compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidInputException("Estimated hours cannot be negative");
        }
        if (task.getStartDate() != null && task.getEndDate() != null && task.getEndDate().isBefore(task.getStartDate())) {
            throw new InvalidInputException("End date cannot be before the start date");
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
            throw new NotFoundException("Task", taskId);
        }

        checkAccess(task.getProjectId(), requesterId);
    }

    private void checkAccess(int projectId, int requesterId) {

        Project project = projectRepository.findById(projectId);

        if (project == null) {
            throw new NotFoundException("Project", projectId);
        }

        // Finder hovedprojektet
        while (project.getParentProjectId() != null) {

            int  parentId = project.getParentProjectId();
            project = projectRepository.findById(parentId);

            if (project == null) {
                throw new NotFoundException("Project", parentId);
            }
        }

        // Kontrollerer om brugeren er medlem af hovedprojektet
        for (Project myProject : projectRepository.findTopLevelByUserId(requesterId)) {

            if (myProject.getId() == project.getId()) {
                return;
            }
        }

        throw new UnauthorizedAccessException();
    }

    public List<Integer> getAssignableTaskIds(int projectId, int requesterId) {

        checkAccess(projectId, requesterId);

        List<Integer> assignableTaskIds = new ArrayList<>();

        for (Task task : taskRepository.findByProjectId(projectId)) {
            if (taskRepository.findByParentTaskId(task.getId()).isEmpty()) {
                assignableTaskIds.add(task.getId());
            }
        }

        return assignableTaskIds;
    }

    public List<Map<String, Object>> getAllocationsForUser(int requesterId) {

        List<Map<String, Object>> allocations = new ArrayList<>();

        List<Project> projects = projectRepository.findTopLevelByUserId(requesterId);

        for (Project project : projects) {
            addAllocationsForProject(project, allocations);
        }

        return allocations;
    }

    private void addAllocationsForProject(Project project,
                                          List<Map<String, Object>> allocations) {

        for (Task task : taskRepository.findByProjectId(project.getId())) {

            List<TaskAssignment> assignments =
                    taskAssignmentRepository.findByTaskId(task.getId());

            for (TaskAssignment assignment : assignments) {

                Employee employee =
                        employeeRepository.findById(assignment.getEmployeeId());

                if (employee != null) {

                    Map<String, Object> allocation = new HashMap<>();

                    allocation.put("employeeName", employee.getName());
                    allocation.put("projectName", project.getName());
                    allocation.put("taskName", task.getName());
                    allocation.put("allocatedHours", assignment.getAllocatedHours());

                    allocations.add(allocation);
                }
            }
        }

        for (Project subProject : projectRepository.findByParentProjectId(project.getId())) {
            addAllocationsForProject(subProject, allocations);
        }
    }
}
