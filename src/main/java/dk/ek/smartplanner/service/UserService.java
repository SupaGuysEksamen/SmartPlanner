package dk.ek.smartplanner.service;

import dk.ek.smartplanner.model.User;
import dk.ek.smartplanner.repository.UserRepository;
import org.springframework.stereotype.Service;


@Service
public class UserService{

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository){
        this.userRepository = userRepository;
    }

    //opretter en ny bruger - IKKE MEDARBEJDER
    public void register(String name, String email, String passwordHash){
        // privat metode
        validateInput(name, email, passwordHash);

        if (userRepository.emailExists(email)){
            throw new IllegalArgumentException("CE - emailen er i brug");
        }

        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        userRepository.create(user);
    }

    public User Login(String email, String passwordHash){
        User user = userRepository.findByEmail(email);

        if (user == null || !user.getPasswordHash().equals(passwordHash)){
            throw new IllegalArgumentException(" CE - forkert email eller adgangskode");
        }
        return user;
    }

    public User getById(int id){
        User user = userRepository.findById(id);

        if (user == null){
            throw new IllegalArgumentException("CE brugetr ik fundet");
        }
        return user;
    }

    /// privat hjælpemetode

    private void validateInput(String name, String email, String passwordHash){
        if (name == null || name.isBlank()){
            throw new IllegalArgumentException("CE - navn skal udfyldes");
        }
        if (email == null || email.isBlank() || !email.contains("@")){
            throw new IllegalArgumentException("email skal udfyldes og skal have @");
        }
        if (passwordHash == null || passwordHash.isBlank()){
            throw new IllegalArgumentException ("CE - adgangskode skal udfyldes");
        }
    }
}
