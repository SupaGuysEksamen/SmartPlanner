package dk.ek.smartplanner.repository.impl;

import dk.ek.smartplanner.model.Project;
import dk.ek.smartplanner.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.context.jdbc.Sql.ExecutionPhase.BEFORE_TEST_METHOD;

@SpringBootTest
@ActiveProfiles("test")
@Sql(scripts = "classpath:sql/h2init.sql", executionPhase = BEFORE_TEST_METHOD)
class ProjectRepositoryImplTest {

    @Autowired
    private ProjectRepositoryImpl projectRepository;

    @Test
    void findById_whenIdExists_returnsProject() {

        Project project = projectRepository.findById(1);

        assertThat(project).isNotNull();
        assertThat(project.getName()).isEqualTo("Smart Planner");
        assertThat(project.getStatus()).isEqualTo("PLANNED");
        assertThat(project.getParentProjectId()).isNull();
    }

    @Test
    void findById_whenIdDoesNotExist_returnNull() {
        assertThat(projectRepository.findById(3)).isNull();
    }

    @Test
    void create_savesProjectAndSetsGeneratedId() {
        Project newProject = new Project(0, "Ny projekt", "Test af create",
                LocalDate.of(2026,12,1), LocalDate.of(2026,12,23), "PLANNED", null);

        projectRepository.create(newProject);
        assertThat(newProject.getId()).isEqualTo(2);

        Project found = projectRepository.findById(2);
        assertThat(found).isNotNull();
        assertThat(found.getName()).isEqualTo("Nyt projekt");
        assertThat(found.getEndDate()).isEqualTo(LocalDate.of(2026,12,23));
    }

    @Test
    void update_changesNameAndStatus() {
        Project project = projectRepository.findById(1);
        project.setName("Smart Planner v2");
        project.setStatus("IN_PROGRESS");

        projectRepository.update(project);

        Project updated = projectRepository.findById(1);
        assertThat(updated.getName()).isEqualTo("Smart Planner v2");
        assertThat(updated.getStatus()).isEqualTo("IN_PROGRESS");
    }

    @Test
    void delete_removesOnlyThatProject() {
        Project newProject = new Project(0,"Needs to be deleted", "Test of deletion",
                LocalDate.of(2026,12,1), LocalDate.of(2026,12,23), "PLANNED", null);

        projectRepository.create(newProject);

        projectRepository.delete(newProject.getId());

        assertThat(projectRepository.findById(newProject.getId())).isNull();
        assertThat(projectRepository.findById(1)).isNotNull();
    }

    @Test
    void findByParentProjectId_returnSubProjects() {
        List<Project> subProjects = projectRepository.findByParentProjectId(1);

        assertThat(subProjects.size()).isEqualTo(1);
        assertThat(subProjects.get(0).getName()).isEqualTo("Subproject test");
    }

    @Test
    void findTopLevelByUserId_whenUserHasNoProjects_returnsEmptyList() {
        assertThat(projectRepository.findTopLevelByUserId(99).isEmpty());
    }

    @Test
    void findUsersByProjectId_returnsMembersOfProject() {
        List<User> members = projectRepository.findUsersByProjectId(1);

        assertThat(members.size()).isEqualTo(1);
        assertThat(members.get(0).getName()).isEqualTo("Demo Manager");
        assertThat(members.get(0).getEmail()).isEqualTo("demo@test.dk");
    }

    @Test
    void addUser_makesUserMemberOfProject() {
        assertThat(projectRepository.findUsersByProjectId(2)).isEmpty();

        projectRepository.addUser(2,1);

        List<User> members = projectRepository.findUsersByProjectId(2);
        assertThat(members.size()).isEqualTo(1);
        assertThat(members.get(0).getId()).isEqualTo(1);
    }

    @Test
    void removeUser_removesMembershipFromProject() {
        projectRepository.removeUser(1,1);

        assertThat(projectRepository.findUsersByProjectId(1)).isEmpty();
        assertThat(projectRepository.findTopLevelByUserId(1)).isEmpty();
    }
}