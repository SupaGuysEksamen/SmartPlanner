package dk.ek.smartplanner.service;

import dk.ek.smartplanner.exception.AlreadyExistsException;
import dk.ek.smartplanner.exception.InvalidInputException;
import dk.ek.smartplanner.exception.NotFoundException;
import dk.ek.smartplanner.exception.UnauthorizedAccessException;
import dk.ek.smartplanner.model.Project;
import dk.ek.smartplanner.model.User;
import dk.ek.smartplanner.repository.ProjectRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProjectService{

    //initialiserere adgangen til databasen
    private final ProjectRepository projectRepository;

    // Kontruktør
    public ProjectService(ProjectRepository projectRepository){
        this.projectRepository = projectRepository;
    }

    /// Håndtering af projekter

    // Oprettelse af et projekt, hvis projektet har en forældre oprettes et delprojekt.
    public void createProject(Project project, int requesterId){

        //private metode (validerer projekt basis information er korrekt og ikke giver fejl)
        validate(project);

        //hvis parentprojectId er null, oprettes et hovedprojekt
        if (project.getParentProjectId() == null){
            projectRepository.create(project);
            projectRepository.addUser(project.getId(), requesterId);

        // Ellsers - hvis projektet som skal oprettes har et forældre Id, oprettes et delprojekt
        } else {
            // private metode (tjekker adgangen til forældreprojektet
            checkAccess(project.getParentProjectId(), requesterId);
            projectRepository.create(project);
        }
    }

    // henter/viser alle brugerens hovedprojekter
    public List<Project> getProjects(int requesterId){
        return projectRepository.findTopLevelByUserId(requesterId);
    }

    // henter/viser et hovedprojekt med et Id
    public Project getProject( int projectId, int requesterId){

        //private metode (tjekker adgangen)
        checkAccess(projectId, requesterId);
        return projectRepository.findById(projectId);
    }

    public List<Project> searchProjects(int requesterId, String searchTerm, String selectedStatus) {

        return projectRepository.findTopLevelByUserId(requesterId).stream()

                .filter(project -> searchTerm == null
                        || searchTerm.isBlank()
                        || project.getName().toLowerCase().contains(searchTerm.trim().toLowerCase()))

                .filter(project -> selectedStatus == null
                        || selectedStatus.isBlank()
                        || selectedStatus.equals(project.getStatus()))

                .toList();
    }
    // henter et delprojekts vha. Id'et
    public List<Project> getSubProject( int parentProjectId, int requesterId){

        //privat
        checkAccess(parentProjectId, requesterId);
        return projectRepository.findByParentProjectId(parentProjectId);
    }

    // opdatere et projekt/delprojekt - uden det ændre projektets placering til en forældre eller som hovedprojekt.
    public void updateProject(Project project, int requesterId){
        // to private metoder (validere projekt input og tjekker adgangen af brugeren)
        checkAccess(project.getId(),requesterId);
        validate(project);

        Project existing = projectRepository.findById(project.getId());
        project.setParentProjectId(existing.getParentProjectId());

        projectRepository.update(project);
    }

    // slette et projekt og delprojekt
    public void deleteProject(int projectId, int requesterId){

        //private metode
        checkAccess(projectId, requesterId);
        projectRepository.delete(projectId);
    }


    ///Håndtering af medarbejdere ift projekter

    // tilføje en medarbejder til et hovedprojekt
    public void addMember(int projectId, int userId, int requesterId){

        //private metode
        checkAccess(projectId, requesterId);
        requireTopLevel(projectId);

        // if statement for at tjekke om medarbejderen allerede er en del af projektet, hvis ja så en fejlbesked
        if (isMember(projectId, userId)){
            throw new AlreadyExistsException("User is already a member of this project");
        }

        projectRepository.addUser(projectId,userId);
    }

    // fjerner en medarbejder fr et projekt
    public void removeMember(int projectId, int userId, int requesterId){

        // private metoder
        checkAccess(projectId, requesterId);
        requireTopLevel(projectId);
        projectRepository.removeUser(projectId, userId);
    }

    /// private metoder

    //Tjekker om navn er udfyldt og slutdato er efter startdato
    private void validate(Project project){

        if (project.getName() == null || project.getName().isBlank()){
            throw new InvalidInputException("Project name cannot be empty");
        }

        if (project.getStartDate() == null) {
            throw new InvalidInputException("Start date is required");
        }

        if (project.getEndDate() == null) {
            throw new InvalidInputException("End date is required");
        }

        if (project.getEndDate().isBefore(project.getStartDate())) {
            throw new InvalidInputException("End date must be after start date");
        }
    }


    //finder hovedprojektet ved at gå op gennem delprojekter indtil der ikke er en forældre tilbage
    private Project findTopLevelProject(int projectId) {

        Project project = projectRepository.findById(projectId);

        if (project == null) {
            throw new NotFoundException("Project", projectId);
        }

        while (project.getParentProjectId() != null) {

            int parentId = project.getParentProjectId();
            project = projectRepository.findById(parentId);

            if (project == null) {
                throw new NotFoundException("Project", parentId);
            }
        }

        return project;
    }


    // Tjekker om brugeren er en del af hovedprojektet
    private boolean isMember(int topLevelProjectId, int userId) {

        for (Project project : projectRepository.findTopLevelByUserId(userId)) {
            if (project.getId() == topLevelProjectId) {
                return true;
            }
        }
        return false;
    }

    // tjekker om brugeren har adgang, tjekker om adgangen er til hovedprojektet
    private void checkAccess(int projectId, int requesterId){
        Project topLevel = findTopLevelProject(projectId);

        if(!isMember(topLevel.getId(), requesterId)) {
            throw new UnauthorizedAccessException();
        }
    }

    // projektet medlemmer kan kun styres på hovedprojektet
    private void requireTopLevel(int projectId){
        Project project = projectRepository.findById(projectId);

        if (project.getParentProjectId() != null) {
            throw new InvalidInputException("Members can only be managed on the main project");
        }
    }

    public List<User> getMembers(int projectId, int requesterId) {
        checkAccess(projectId, requesterId);

        Project topLevelProject = findTopLevelProject(projectId);

        return projectRepository.findUsersByProjectId(topLevelProject.getId());
    }
}