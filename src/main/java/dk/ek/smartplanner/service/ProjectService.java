package dk.ek.smartplanner.service;

import dk.ek.smartplanner.exception.AlreadyExistsException;
import dk.ek.smartplanner.exception.InvalidInputException;
import dk.ek.smartplanner.exception.NotFoundException;
import dk.ek.smartplanner.exception.UnauthorizedAccessException;
import dk.ek.smartplanner.model.Project;
import dk.ek.smartplanner.model.User;
import dk.ek.smartplanner.repository.ProjectRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProjectService{

    //giver adgang til projekter i datbasen
    private final ProjectRepository projectRepository;

    // Kontruktør injiceres - får adgang til repositoriesene.
    public ProjectService(ProjectRepository projectRepository){
        this.projectRepository = projectRepository;
    }

    // Oprettelse af et projekt, hvis projektet har en forældre oprettes et delprojekt.
    public void createProject(Project project, int requesterId){

        //tjekker om navn og dato er gyldigt ellers kastes en fejl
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

        //tjekker adgangen
        checkAccess(projectId, requesterId);
        return projectRepository.findById(projectId);
    }

    //Søger i brugerens projekter på navn og/eller status
    public List<Project> searchProjects(int requesterId, String searchTerm, String selectedStatus) {

        List<Project> result = new ArrayList<>();

        //går brugerens projekter igennem
        for (Project project : getProjects(requesterId)) {

            // hvis der ikke er skrevet noget ved navn passer alle, ellers skal navnet indeholde søgeordet (store og små bogstaver er ligegyldige)
            boolean matchesName = searchTerm == null
                    || searchTerm.isBlank()
                    || project.getName().toLowerCase().contains(searchTerm.trim().toLowerCase());

            //hvis der ingen status er valgt vil alle projekter passe, ellers skal projektets status passe
            boolean matchesStatus = selectedStatus == null
                    || selectedStatus.isBlank()
                    || selectedStatus.equals(project.getStatus());

            //projektet kommer kun med i resultatet, hvis både navn og status passer
            if (matchesName && matchesStatus) {
                result.add(project);
            }
        }

        return result;
    }
    // henter et delprojekt vha. hvoedprojekts-id'et
    public List<Project> getSubProject( int parentProjectId, int requesterId){

        //tjekker adgangen til hovedprojektet ellers kastes en fejlbesked
        checkAccess(parentProjectId, requesterId);
        return projectRepository.findByParentProjectId(parentProjectId);
    }

    // opdatere et projekt/delprojekt - uden det ændre projektets placering til en forældre eller som hovedprojekt.
    public void updateProject(Project project, int requesterId){

        // to private metoder (validere projekt input og tjekker adgangen af brugeren)
        checkAccess(project.getId(),requesterId);
        validate(project);

        //henter det gemte projekt, så beholdes forældreprojektet - og kan ikke ændres
        Project existing = projectRepository.findById(project.getId());
        project.setParentProjectId(existing.getParentProjectId());

        projectRepository.update(project);
    }

    // slette et projekt og delprojekt
    public void deleteProject(int projectId, int requesterId){

        //tjekker adgangen til hovedprojketet
        checkAccess(projectId, requesterId);
        projectRepository.delete(projectId);
    }


    // tilføje en medarbejder til et hovedprojekt
    public void addMember(int projectId, int userId, int requesterId){

        //adgangstjek
        checkAccess(projectId, requesterId);
        requireTopLevel(projectId);

        // if statement for at tjekke om medarbejderen allerede er en del af projektet, hvis ja så en fejlbesked
        if (isMember(projectId, userId)){
            throw new AlreadyExistsException("User is already a member of this project");
        }

        projectRepository.addUser(projectId,userId);
    }

    // fjerner en medarbejder fra et hovedprojekt
    public void removeMember(int projectId, int userId, int requesterId){

        // tjekker brugerens adgagn til hovedprojektet
        checkAccess(projectId, requesterId);
        requireTopLevel(projectId);
        projectRepository.removeUser(projectId, userId);
    }


    //Tjekker om navn er udfyldt og slutdato er efter startdato (begge datoer er et MUST)
    private void validate(Project project){

        //navn må ik være null, tomt eller kun mellemrum
        if (project.getName() == null || project.getName().isBlank()){
            throw new InvalidInputException("Project name cannot be empty");
        }

        //start-og slutdato er påkrævet
        if (project.getStartDate() == null) {
            throw new InvalidInputException("Start date is required");
        }

        if (project.getEndDate() == null) {
            throw new InvalidInputException("End date is required");
        }

        //slutdato må ikke være før startdato
        if (project.getEndDate().isBefore(project.getStartDate())) {
            throw new InvalidInputException("End date must be after start date");
        }
    }


    //finder hovedprojektet ved at gå op gennem delprojekter indtil der ikke er en forældre tilbage
    private Project findTopLevelProject(int projectId) {

        //henter projektet der bliver søgt efter
        Project project = projectRepository.findById(projectId);

        if (project == null) {
            throw new NotFoundException("Project", projectId);
        }

        //går et led op i projekterhierakiet indtil et projekt ikke har en forældre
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

        //henter brugerens hovedprojekter og derfter leder efter det ønskede projekt
        for (Project project : projectRepository.findTopLevelByUserId(userId)) {
            if (project.getId() == topLevelProjectId) {
                return true;
            }
        }
        return false;
    }

    // tjekker om brugeren har adgang, tjekker om adgangen er til hovedprojektet
    public void checkAccess(int projectId, int requesterId){
        // finder hovedprojketet derefter tjekkes om brugeren er medlem af projektet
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