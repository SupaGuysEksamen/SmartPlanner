package dk.ek.smartplanner.service;


import ch.qos.logback.classic.joran.sanity.IfNestedWithinSecondPhaseElementSC;
import dk.ek.smartplanner.model.Project;
import dk.ek.smartplanner.model.Task;
import dk.ek.smartplanner.model.TaskAssignment;
import dk.ek.smartplanner.repository.ProjectRepository;
import dk.ek.smartplanner.repository.TaskAssignmentRepository;
import dk.ek.smartplanner.repository.TaskRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskAssignmentRepository taskAssignmentRepository;
    private final ProjectRepository projectRepository;

    public TaskService(TaskRepository taskRepository, TaskAssignmentRepository taskAssignmentRepository, ProjectRepository projectRepository) {

        this.taskRepository = TaskRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.projectRepository = projectRepository;
    }

    // oprettelse, håndtering af opgaver og delopgaver

    ///Oprettelse af opgave - hvis den har en forælder, oprettes en delopgave
    public void AddTask(Task task, int requesterId) {
        checkAcces(task.getProjectId(), requesterId);
        validate(task);

        if (task.getParentTaskId() != null) {
            Task parent = taskRepository.findById(task.getParentTaskId());

            // En delopgave skal høre til samme projekt som sin forælder
            if (parent.getProjectId() != task.getProjectId()) {
                throw new IllegalArgumentException("CUSTOM EXCEPTION");
            }
        }
        taskRepository.create(task);
    }

    /// Projektets hovedopgaver
    public List<Task> getTasksByProject(int projectId, int requesterId) {
        checkAccess(projectId, requesterId);

        List<Task> mainTasks = new ArrayList<>();
        for (Task task : taskRepository.findByProjectId(projectId)) {
            if (task.getParentTaskId() == null) {
                mainTasks.add(task);
            }
        }
        return mainTasks;
    }
    /// Delopgaver hentes og vises med getSubTasks
    public List<Task> getSubTasks(int parentTaskId, int requesterId) {
        checkAccessToTask(parentTaskId, requesterId);
        return taskRepository.findByParentTaskId(parentTaskId);
    }

    /// opdater opgaver og eller delopgaver
    public void updateTask(Task task, int requesterId) {
        checkAccessToTask(task.getId(), requesterId);
        validate(task);

        // Projekt og forælder kan ikke ændres her. Så kan en opgave aldrig blive sin egen forælder.
        Task existing = taskRepository.findById(task.getId());
        task.setProjectId(existing.getProjectId());
        task.setParentTaskId(existing.getParentTaskId());

        taskRepository.update(task);
    }
    /// Sletter opgaven. Delopgaver og tildelinger slettes med (ON DELETE CASCADE i databasen).
    public void deleteTask(int taskId, int requesterId) {
        checkAccessToTask(taskId, requesterId);
        taskRepository.delete(taskId);
    }

    // Opgavetildeling til medarbejdere

    /// Tildeler en medarbejder en opgave med et antal timer.
    public void assignToEmployee(int taskId, int employeeId, BigDecimal allocatedHours, int requesterId) {
        checkAccessToTask(taskId, requesterId);

        if (allocatedHours == null || allocatedHours.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
        // Regel: tildeling sker på det nederste niveau, så timerne ikke tælles dobbelt
        if (!taskRepository.findByParentTaskId(taskId).isEmpty()) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
        if (isAssigned(taskId, employeeId)) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }

        taskAssignmentRepository.create(new TaskAssignment(taskId, employeeId, allocatedHours));
    }

    ///Fjerner en medarbejder fra en given opgave hertil også meaarbejderens timer
    public void removeFromEmployee(int taskId, int employeeId, int requesterId) {
        checkAccessToTask(taskId, requesterId);
        taskAssignmentRepository.delete(taskId, employeeId);
    }

    public List<TaskAssignment> getAssignments(int taskId) {
        return taskAssignmentRepository.findByTaskId(taskId);
    }

    // Estimeringloggiken af opgaver og delopgaver

    /// Har opgaven delopgaver, er timerne summen af delopgavernes. Ellers er det opgavens eget estimat.
    public BigDecimal getEffectiveHours(Task task) {
        List<Task> subTasks = taskRepository.findByParentTaskId(task.getId());

        if (subTasks.isEmpty()) {
            return ownHours(task);
        }

        BigDecimal sum = BigDecimal.ZERO;
        for (Task subTask : subTasks) {
            sum = sum.add(getEffectiveHours(subTask));   // hver delopgave spørger igen om sine delopgaver
        }
        return sum;
    }

    // private hjælpemetoder

    /// Opgavens eget estimat. Er det tomt, regnes det som 0.
    private BigDecimal ownHours(Task task) {
        if (task.getEstimatedHours() == null) {
            return BigDecimal.ZERO;
        }
        return task.getEstimatedHours();
    }

    /// Tjekker navn, estimat og datoer.
    private void validate(Task task) {
        if (task.getName() == null || task.getName().isBlank()) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
        // BigDecimal sammenlignes med compareTo, ikke med < (negativt tal betyder "mindre end")
        if (task.getEstimatedHours() != null && task.getEstimatedHours().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
        if (task.getStartDate() != null && task.getEndDate() != null
                && task.getEndDate().isBefore(task.getStartDate())) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
    }

    /// Er medarbejderen allerede tildelt opgaven?
    private boolean isAssigned(int taskId, int employeeId) {
        for (TaskAssignment assignment : taskAssignmentRepository.findByTaskId(taskId)) {
            if (assignment.getEmployeeId() == employeeId) {
                return true;
            }
        }
        return false;
    }

    /// Tjekker adgang ud fra opgavens projekt.
    private void checkAccessToTask(int taskId, int requesterId) {
        Task task = taskRepository.findById(taskId);
        checkAccess(task.getProjectId(), requesterId);
    }


    /// Tjekker om brugeren har adgang, hvis kun brugeren er medlem af projektets hovedprojekt.
    private void checkAccess(int projectId, int requesterId) {
        Project project = projectRepository.findById(projectId);

        // Gå op til hovedprojektet (det uden forælder)
        while (project.getParentProjectId() != null) {
            project = projectRepository.findById(project.getParentProjectId());
        }

        for (Project myProject : projectRepository.findTopLevelByUserId(requesterId)) {
            if (myProject.getId() == project.getId()) {
                return;
            }
        }
        throw new IllegalArgumentException("CUSTOM EXCEPTION");
    }
}
