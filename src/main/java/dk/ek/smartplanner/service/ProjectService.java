package dk.ek.smartplanner.service;

import dk.ek.smartplanner.model.Project;
import dk.ek.smartplanner.repository.ProjectRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    // oprettelse, håndtering af Projekter og delprojekter

    /// Opretter et projekt. Har det en forælder, bliver det til et delprojekt.
    public void createProject(Project project, int requesterId) {
        validate(project);

        if (project.getParentProjectId() == null) {
            // Hovedprojekt: den, der opretter det, bliver medlem
            projectRepository.create(project);
            projectRepository.addUser(project.getId(), requesterId);
        } else {
            // Delprojekt: brugeren skal have adgang til forælderen
            checkAccess(project.getParentProjectId(), requesterId);
            projectRepository.create(project);
        }
    }

    /// Viser den brugerens hovedprojekter - forside.
    public List<Project> getProjects(int requesterId) {
        return projectRepository.findTopLevelByUserId(requesterId);
    }

    public Project getProject(int projectId, int requesterId) {
        checkAccess(projectId, requesterId);
        return projectRepository.findById(projectId);
    }

    public List<Project> getSubProjects(int parentProjectId, int requesterId) {
        checkAccess(parentProjectId, requesterId);
        return projectRepository.findByParentProjectId(parentProjectId);
    }

    public void updateProject(Project project, int requesterId) {
        checkAccess(project.getId(), requesterId);
        validate(project);

        // Forælderen kan ikke ændres her. Så kan et projekt aldrig blive sin egen forælder.
        Project existing = projectRepository.findById(project.getId());
        project.setParentProjectId(existing.getParentProjectId());

        projectRepository.update(project);
    }

    /// Sletter projektet. Delprojekter og opgaver slettes med (ON DELETE CASCADE i databasen).
    public void deleteProject(int projectId, int requesterId) {
        checkAccess(projectId, requesterId);
        projectRepository.delete(projectId);
    }

    //  Medlemslogik til projekter

    /// Giver en bruger adgang til et hovedprojekt og alt under det
    public void addMember(int projectId, int userId, int requesterId) {
        checkAccess(projectId, requesterId);
        requireTopLevel(projectId);

        if (isMember(projectId, userId)) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
        projectRepository.addUser(projectId, userId);
    }
    /// Fjerner en brugers adgang til hovedprojektet og til alt under
    public void removeMember(int projectId, int userId, int requesterId) {
        checkAccess(projectId, requesterId);
        requireTopLevel(projectId);
        projectRepository.removeUser(projectId, userId);
    }

    //  private hjælpemetoder

    /// Tjekker, at navnet er udfyldt, og at slutdatoen ikke ligger før startdatoen
    private void validate(Project project) {
        if (project.getName() == null || project.getName().isBlank()) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
        if (project.getStartDate() != null && project.getEndDate() != null
                && project.getEndDate().isBefore(project.getStartDate())) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
    }

    /// Finder hovedprojektet ved at gå op gennem forældrene
    private Project findTopLevelProject(int projectId) {
        Project project = projectRepository.findById(projectId);
        while (project.getParentProjectId() != null) {
            project = projectRepository.findById(project.getParentProjectId());
        }
        return project;
    }

    /// Tjekker om brugeren er medlem af dette hovedprojekt
    private boolean isMember(int topLevelProjectId, int userId) {
        for (Project project : projectRepository.findTopLevelByUserId(userId)) {
            if (project.getId() == topLevelProjectId) {
                return true;
            }
        }
        return false;
    }

    /// Tjekker om brugeren har adgang, = kun hvis brugeren er medlem af projektets hovedprojekt
    private void checkAccess(int projectId, int requesterId) {
        Project topLevel = findTopLevelProject(projectId);
        if (!isMember(topLevel.getId(), requesterId)) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
    }

    /// Medlemmer styres kun på hovedprojektet.
    private void requireTopLevel(int projectId) {
        Project project = projectRepository.findById(projectId);
        if (project.getParentProjectId() != null) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
    }
}