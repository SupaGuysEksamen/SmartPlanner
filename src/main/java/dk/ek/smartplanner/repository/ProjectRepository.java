package dk.ek.smartplanner.repository;

import dk.ek.smartplanner.model.Project;
import dk.ek.smartplanner.model.User;
import java.util.List;

public interface ProjectRepository extends CrudRepository<Project> {

    List<Project> findByParentProjectId(int projectId);

    List<Project> findTopLevelByUserId(int userId);

    List<User> findUsersByProjectId(int projectId);

    void addUser(int projectId, int userId);

    void removeUser(int projectId, int userId);

    void deleteByParentProjectId(int parentProjectId);
}
