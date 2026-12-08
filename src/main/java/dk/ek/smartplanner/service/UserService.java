package dk.ek.smartplanner.service;

import dk.ek.smartplanner.exception.AlreadyExistsException;
import dk.ek.smartplanner.exception.InvalidInputException;
import dk.ek.smartplanner.exception.InvalidLoginException;
import dk.ek.smartplanner.exception.NotFoundException;
import dk.ek.smartplanner.model.User;
import dk.ek.smartplanner.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Opretter en ny bruger
    public void register(String name, String email, String password, String role) {
        validateInput(name, email, password);
        validateRole(role);

        if (userRepository.emailExists(email)) {
            throw new AlreadyExistsException("Email " + email + " is already used");
        }

        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);

        userRepository.create(user);
    }

    public User Login(String email, String password) {
        User user = userRepository.findByEmail(email);

        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new InvalidLoginException();
        }

        return user;
    }

    public User getById(int id) {
        User user = userRepository.findById(id);

        if (user == null) {
            throw new NotFoundException("User", id);
        }

        return user;
    }

    // Validerer brugerens oplysninger
    private void validateInput(String name, String email, String password) {
        if (name == null || name.isBlank()) {
            throw new InvalidInputException("Name cannot be empty");
        }

        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new InvalidInputException("Email cannot be empty and must contain @");
        }

        if (password == null || password.isBlank()) {
            throw new InvalidInputException("Password cannot be empty");
        }
    }

    // Validerer brugerens rolle
    private void validateRole(String role) {
        if (!"PROJECT_MANAGER".equals(role) && !"IT_ADMIN".equals(role)) {
            throw new InvalidInputException("Invalid user role");
        }
    }
}