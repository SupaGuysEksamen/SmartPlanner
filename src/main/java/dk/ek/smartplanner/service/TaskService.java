package dk.ek.smartplanner.service;

import dk.ek.smartplanner.exception.AlreadyExistsException;
import dk.ek.smartplanner.exception.InvalidInputException;
import dk.ek.smartplanner.exception.NotFoundException;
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
    private final ProjectService projectService;

    public TaskService(TaskRepository taskRepository, TaskAssignmentRepository taskAssignmentRepository, ProjectRepository projectRepository, EmployeeRepository employeeRepository, ProjectService projectService) {
        this.taskRepository = taskRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.projectRepository = projectRepository;
        this.employeeRepository = employeeRepository;
        this.projectService = projectService;

    }

    // oprettelse af en opgave eller delopgave
    public void createTask(Task task, int requesterId) {

        // brugerne skal have adgang til projektet + opgavens input skal være gyldigt
        projectService.checkAccess(task.getProjectId(), requesterId);
        validate(task);

        //hvis opgaven har en forældre, bliver det til en delopgave
        if (task.getParentTaskId() != null) {

            //henter hovedopgaven
            Task parent = taskRepository.findById(task.getParentTaskId());

            if (parent == null) {
                throw new NotFoundException("Task", task.getParentTaskId());
            }

            // delopgave skal høre til samme projket som hovedopgaven
            if (parent.getProjectId() != task.getProjectId()) {
                throw new InvalidInputException("A subtask must belong to the same project as its main task");
            }
        }
        //alt er tjekket igennem med ingen fejl - opgaven gemmes
        taskRepository.create(task);
    }

    //henter alle opaver i et projekt (inkl. del-og hovedopgaver)
    public List<Task> getTasks(int projectId, int requesterId) {

        //adgangstjek
        projectService.checkAccess(projectId, requesterId);

        return taskRepository.findByProjectId(projectId);
    }

    //henter én opgave ud fra id'et
    public Task getTaskById(int taskId, int requesterId) {

        //adgangstjek til opgaven
        checkAccessToTask(taskId,requesterId);

        Task task = taskRepository.findById(taskId);

        if (task == null){
            throw new NotFoundException("Task", taskId);
        }
        return task;
    }

    // opdatere en opgave eller delopgave uden der bliver flyttet rundt i dens placering.
    public void updateTask(Task task, int requesterId) {

        // tjekker adgangen til opgaven og herefter opgavens input
        checkAccessToTask(task.getId(), requesterId);
        validate(task);

        //henter den ønskede opgave
        Task existing = taskRepository.findById(task.getId());

        if (existing == null) {
            throw new NotFoundException("Task", task.getId());
        }

        task.setProjectId(existing.getProjectId());
        task.setParentTaskId(existing.getParentTaskId());

        //opdatere enten hovedopgaven eller delopgaven, hvis adgangen og det ændret er godkendt
        taskRepository.update(task);
    }

    // slette en opgaven
    public void deleteTask(int taskId, int requesterId) {

        //adgangstjek til opgaven
        checkAccessToTask(taskId, requesterId);

        // sletter først delopgaven og derefter hovedopgaven
        taskRepository.deleteByParentTaskId(taskId);
        taskRepository.delete(taskId);
    }

    // tildeler en opgave til en medarbejdere
    public void assignToEmployee(int taskId, int employeeId, BigDecimal allocatedHours, int requesterId) {

        //adgangstjek til opgaven
        checkAccessToTask(taskId, requesterId);

        //timerne skal være udfyldt eller større end 0
        if (allocatedHours == null || allocatedHours.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidInputException("Allocated hours must be more than 0");
        }

        //henter medarbejderen og tjekkes om medarbejderen findes
        Employee employee = employeeRepository.findById(employeeId);

        if (employee == null) {
            throw new NotFoundException("Employee", employeeId);
        }

        //hovedopgave kan un få timer hvis den ingen delopgave(r) har
        if (!taskRepository.findByParentTaskId(taskId).isEmpty()) {
            throw new InvalidInputException("Hours cannot be assigned to a task that has subtasks");
        }

        // tjekker om medarbejderen allerede er tildelt opgaven
        if (isAssigned(taskId, employeeId)) {
            throw new AlreadyExistsException("Employee is already assigned to this task");
        }

        // ovenstående er tjekket og ingen fejl - så gemmes tildeling
        taskAssignmentRepository.create(new TaskAssignment(taskId, employeeId, allocatedHours));
    }

    // fjerner en oåpgave fra en medarbejdere
    public void removeFromEmployee(int taskId, int employeeId, int requesterId) {

        //adgangstjek til opgaven
        checkAccessToTask(taskId, requesterId);

        taskAssignmentRepository.delete(taskId, employeeId);
    }

    // Henter alle tildelinger i et projekt; hver tildeling samles i et map med opgave, medarbejder og timer
    public List<Map<String, Object>> getAllocationsByProject(int projectId, int requesterId) {

        projectService.checkAccess(projectId, requesterId);

        List<Map<String, Object>> allocations = new ArrayList<>();

        //går igennem projektets opgaver
        for (Task task : taskRepository.findByProjectId(projectId)) {

            //henter de medarbejdere, der er tildelt opgaven
            List<TaskAssignment> assignments =
                    taskAssignmentRepository.findByTaskId(task.getId());

            for (TaskAssignment assignment : assignments) {

                //slår medarbejderen op, så navnet vises
                Employee employee = employeeRepository.findById(assignment.getEmployeeId());

                //findes medarbejderen ikke, spronges tildeling over
                if (employee != null) {

                    //alle oplysningerne samles i en map som vises på siden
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

    // Samlede timer for en opgave: har den delopgaver, er det summen af deres timer; ellers dens egne estimerede timer
    public BigDecimal getTotalHours(Task task) {

        //henter opgavens delopgaver
        List<Task> subTasks = taskRepository.findByParentTaskId(task.getId());

        // ingen delopgaver, så bruges opgavens egne timer
        if (subTasks.isEmpty()) {
            //privat metode
            return ownHours(task);
        }
        BigDecimal sum = BigDecimal.ZERO;

        //hvis der er delopgaver lægges disse timer sammen - hvor metoden vil kalde sig selv igen
        for (Task subTask : subTasks) {
            sum = sum.add(getTotalHours(subTask));
        }
        return sum;
    }

    //private metoder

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

        //henter opgavens tildelinger og derefter leder efter medarbejderen
        for (TaskAssignment assignment : taskAssignmentRepository.findByTaskId(taskId)) {
            if (assignment.getEmployeeId() == employeeId) {
                return true;
            }
        }
        return false;
    }

    // tjekker om brugeren er medlem af hovedprojektet - hvis nej kastes en fejlbesked
    private void checkAccessToTask(int taskId, int requesterId) {

        //henter opgaven for at finde hvilket projekt opgaven hører under
        Task task = taskRepository.findById(taskId);

        if (task == null) {
            throw new NotFoundException("Task", taskId);
        }

        projectService.checkAccess(task.getProjectId(), requesterId);
    }

    // Finder de opgaver i projektet, der kan tildeles timer, altså kun opgaver uden delopgaver
    public List<Integer> getAssignableTaskIds(int projectId, int requesterId) {

        projectService.checkAccess(projectId, requesterId);

        List<Integer> assignableTaskIds = new ArrayList<>();

        //går projektets opgaver igennem og beholder dem, der ikke har delopgaver
        for (Task task : taskRepository.findByProjectId(projectId)) {
            if (taskRepository.findByParentTaskId(task.getId()).isEmpty()) {
                assignableTaskIds.add(task.getId());
            }
        }

        return assignableTaskIds;
    }
    // Henter alle tildelinger i alle brugerens projekter (også delprojekter)
    public List<Map<String, Object>> getAllocationsForUser(int requesterId) {

        List<Map<String, Object>> allocations = new ArrayList<>();

        //henter brugerens hovedprojekter; delprojekterne tages med i hjælpemetoden
        List<Project> projects = projectRepository.findTopLevelByUserId(requesterId);

        for (Project project : projects) {
            addAllocationsForProject(project, allocations);
        }

        return allocations;
    }
    // Tilføjer projektets tildelinger til listen og fortsætter med projektets delprojekter
    private void addAllocationsForProject(Project project, List<Map<String, Object>> allocations) {

        //henter de medarbejdere, der er tildelt opgaven
        for (Task task : taskRepository.findByProjectId(project.getId())) {


            List<TaskAssignment> assignments = taskAssignmentRepository.findByTaskId(task.getId());

            for (TaskAssignment assignment : assignments) {

                Employee employee =
                        employeeRepository.findById(assignment.getEmployeeId());

                if (employee != null) {

                    //samler oplysningerne i et map, som siden kan vise
                    Map<String, Object> allocation = new HashMap<>();

                    allocation.put("employeeName", employee.getName());
                    allocation.put("projectName", project.getName());
                    allocation.put("taskName", task.getName());
                    allocation.put("allocatedHours", assignment.getAllocatedHours());

                    allocations.add(allocation);
                }
            }
        }

        //finder delprojekterne, og metoden kalder sig selv for hver af dem
        for (Project subProject : projectRepository.findByParentProjectId(project.getId())) {
            addAllocationsForProject(subProject, allocations);
        }
    }
}
