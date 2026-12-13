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

    //giver adgang til brugere i databasen
    private final UserRepository userRepository;

    //krypteret (hasher) adgangskoder og sammenligner en indtastet adgangskode med den gemte
    //OBS adgangskoder gemmes aldrig som en almindeligtekst
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    // Konstruktør: spring giver klassen repositoriesene når service oprettes
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Opretter en ny bruger
    public void register(String name, String email, String password, String role) {

        //tjekker navn og password er udfyldt.
        validateInput(name, email, password);
        validateRole(role);

        //email skal være unik, så det tjekkes om en anden medarbjedere allerede bruger emailen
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

    //logger en bruger ind: finder brugeren på email og sammenligner adgangskoden
    public User Login(String email, String password) {

        //henter brugeren udfra emailen
        User user = userRepository.findByEmail(email);

        //samme fejl hvis loginen fejler, så man ikke ved om det er email eller adgangskode
        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new InvalidLoginException();
        }

        return user;
    }

    //henter en bruger ud fra id - ikke fundet = fejlbesked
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