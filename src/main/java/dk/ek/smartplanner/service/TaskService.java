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
public class TaskService{
    private final TaskRepository taskRepository;
    private final TaskAssignmentRepository taskAssignmentRepository;
    private final ProjectRepository projectRepository;

    public TaskService(TaskRepository taskRepository, TaskAssignmentRepository taskAssignmentRepository, ProjectRepository projectRepository ){
        this.taskRepository = taskRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.projectRepository = projectRepository;
    }

    // oprettelse af en opgave eller delopgave
    public void createTask (Task task, int requesterId){

        // private metoder
        checkAccess(task.getProjectId(), requesterId);
        validate(task);

        if (task.getParentTaskId() != null) {
            Task parent = taskRepository.findByParentTaskId(task.getParentTaskId());

            if (parent.getProjectId() != task.getProjectId()){
                throw new IllegalArgumentException("CUSTOM EXCEPTION - delopgaven skal høre til hovedopgaven ");
            }
        }
        taskRepository.create(task);
    }

    // finder/viser alle hovedopgaver inden for et projekt
    public List<Task> getTaskByProject(int projectId, int requesterId){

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

    //henter alle delopgaver til en hovedopgave
    public List<Task> getSubTasks(int parentTaskId, int requesterId){
        //privat metode
        checkAccessToTask(parentTaskId, requesterId);

        return taskRepository.findByParentTaskId(parentTaskId);
    }

    // opdatere en opgave eller delopgave uden der bliver flyttet rundt i dens placering.
    public void updateTask( Task task, int requesterId){

        //private metoder
        checkAccessToTask(task.getId(), requesterId);
        validate(task);

        Task existing = taskRepository.findById(task.getId());
        task.setProjectId(existing.getProjectId());
        task.setParentTaskId(existing.getParentTaskId());

        //opdatere enten hovedopgaven eller delopgaven, hvis adgangen og det ændret er godkendt
        taskRepository.update(task);
    }

    // slette en opgave - alt under en opgave slettes også via DELETE ON CASCADE i sql
    public void deleteTask(int taskId, int requesterId){
        //privat metode
        checkAccessToTask(taskId, requesterId);

        // sletter opgave hvis adgangen er godkendt
        taskRepository.delete(taskId);
    }

    // tildeler en opgave til en medarbejdere
    public void AssignToEmployee(int taskId, int employeeId, BigDecimal allocatedHours, int requesterId){

        //privat metode
        checkAccessToTask(taskId, requesterId);

        if (allocatedHours == null || allocatedHours.compareTo(BigDecimal.ZERO) <= 0){
            throw new IllegalArgumentException(" CE - tildelte timer skal være mere end 0");
        }

        if (!taskRepository.findByParentTaskId(taskId).isEmpty()){
            throw new IllegalArgumentException (" CE - du kan ikke tildele timer på enopgave hvis opgaven har delopgaver");
        }

        //privat metode
        if (isAssigned(taskId, employeeId)){
            throw new IllegalArgumentException("CE - medarbejderen har tildelt denne opgave");
        }

        taskAssignmentRepository.create( new TaskAssignment(taskId, employeeId, allocatedHours));
    }
    // fjerner en oåpgave fra en medarbejdere
    public void removeFromEmployee( int taskId, int employeeId, int requesterId){
        //privat metode
        checkAccessToTask(taskId(), requesterId);

        taskAssignmentRepository.delete(taskId, employeeId);
    }

    //henter og viser tildelinger til en opgave
    public List<TaskAssignment> getAssignments(int taskId){
        return taskAssignmentRepository.findByTaskId(taskId);
    }

    public BigDecimal getTotalHours(Task task){
        if (getSubTasks.isEmpty()){
            //privat metode
            return ownHours;
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (Task subTask : subTasks) {
            sum = sum.add(getTotalHours(subTask));
        }
        return sum;
    }

    /// Private hjælpemetoder

    //returner opgavens egne estimerede timer eller 0 hvis estimatet er null
    private BigDecimal ownHours(Task task){
        if (task.getEstimatedHours() == null){
            return BigDecimal.ZERO;
        }
        return task.getEstimatedHours();
    }

    // tjekker om at opgave navnet og/eller estimerede timer er ugydlige (negative timer)
    private void validate(Task task){
        if (task.getName() == null || task.getName().isBlank()){
            throw new IllegalArgumentException("CE - navn skal udfyldes"):
        }
        if (task.getEstimatedHours() != null && task.getEstimatedHours().compareTo(BigDecimal.ZERO) <0) {
            throw new IllegalArgumentException ("CE - estimattimerne må ikke være negative");
        }
        if (task.getStartDate() != null && task.getEndDate() != null && task.getEndDate().isBefore(task.getStartDate())){
            throw new IllegalArgumentException(" CE - deadline må ikke være før startup og dato må ikke være null");
        }
    }
    //tjekker om medarbejderen allerede er tildelt opgaven
    private boolean isAssigned( int taskId, int employeeId){
        for (TaskAssignment assignment : taskAssignmentRepository.findByTaskId(taskId)){
            if (assignment.getEmployeeId() == employeeId){
                return true;
            }
        }
        return false;
    }
    // tjekker om brugeren er medlem af hovedprojektet - hvis nej kastes en fejlbesked
    private void checkAccessToTask(int taskId, int requesterId){
        Task task = taskRepository.findById(taskId);
        checkAccess(task.getProjectId(), requesterId);
    }
    private void checkAccess(int projectId, int requesterId) {
        Project project = projectRepository.findById(projectId);

        while (project.getParentProjectId() != null) {
            project = projectRepository.findById(project.getParentProjectId()) {
            }
            for (Project myProject : projectRepository.findTopLevelByUserId(requesterId)) {
                if (myProject.getId() == project.getId()) {
                    return;
                }
            }
            throw new IllegalArgumentException("CE - brugeren har ikke adgang til dette project");
        }
    }
}