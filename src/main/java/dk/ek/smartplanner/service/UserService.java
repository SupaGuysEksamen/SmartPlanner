package dk.ek.smartplanner.service;

import dk.ek.smartplanner.model.User;
import dk.ek.smartplanner.repository.UserRepository;
import org.springframework.stereotype.Service;

// Service for brugere: registrering og login
@Service
public class UserService {

    // Initialisere UserRepository klassen som final
    // Adgang til brugere i databasen
    private final UserRepository userRepository;

    // Konstruktør
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Opretter ny bruger. Kaster en exception, hvis input er ugyldigt, eller emailen allerede er i brug.
    public void register(String name, String email, String passwordHash) {

        // Tjekker at navn, email og kodeord er udfyldt og gyldige
        validateInput(name, email, passwordHash);

        // Hvis emailen allerede er i brug, kaster vi en exception til controlleren,
        // som fanger den og viser fejlen på hjemmesiden
        if (userRepository.emailExists(email)) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }

        // Emailen er ledig, så vi opretter brugeren
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        userRepository.create(user);
    }

    // Tjekker login. Returnerer brugeren, hvis email og kodeord er rigtige, ellers kastes en exception.
    public User login(String email, String passwordHash) {
        User user = userRepository.findByEmail(email);

        // Hvis emailen ikke findes, eller kodeordet er forkert, kaster vi den samme exception i begge tilfælde
        // (Så kan man ikke se, om det er emailen eller kodeordet der er forkert)
        // (user == null tjekkes først, så vi ikke kalder getPassword() på en bruger der ikke findes)
            // login
            if (user == null || !user.getPasswordHash().equals(passwordHash)) {
                throw new IllegalArgumentException("CUSTOM EXCEPTION");
            }

        // Email og kodeord passer, så vi returnerer brugeren
        return user;
    }

    // Henter en bruger ud fra id. Returnerer aldrig null, men kaster en exception, hvis brugeren ikke findes.
    public User getById(int id) {
        User user = userRepository.findById(id);

        // Hvis brugeren ikke findes i databasen, kaster vi en exception
        if (user == null) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }

        return user;
    }


    // Privat metode som kun bruges i UserService. Tjekker at navn, email og kodeord er gyldige.
    private void validateInput(String name, String email, String passwordHash) {

        // Navnet mangler (null) eller består kun af mellemrum (isBlank)
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }

        // Emailen mangler eller ligner ikke en email (skal indeholde @)
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }

        // Kodeordet mangler eller består kun af mellemrum
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
    }
}
