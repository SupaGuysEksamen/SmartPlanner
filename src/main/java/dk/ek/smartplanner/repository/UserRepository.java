package dk.ek.smartplanner.repository;

import dk.ek.smartplanner.model.User;

public interface UserRepository {

    void create(User user);

    User findById(int id);

    User findByEmail(String email);

    boolean emailExists(String email);
}
