package dk.ek.smartplanner.service;

import dk.ek.smartplanner.exception.AlreadyExistsException;
import dk.ek.smartplanner.exception.InvalidInputException;
import dk.ek.smartplanner.exception.InvalidLoginException;
import dk.ek.smartplanner.exception.NotFoundException;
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
            throw new AlreadyExistsException("Email " + email + " is already used");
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
            throw new InvalidLoginException();
        }
        return user;
    }

    public User getById(int id){
        User user = userRepository.findById(id);

        if (user == null){
            throw new NotFoundException("User", id);
        }
        return user;
    }

    /// privat hjælpemetode

    private void validateInput(String name, String email, String passwordHash){
        if (name == null || name.isBlank()){
            throw new InvalidInputException("Name cannot be empty");
        }
        if (email == null || email.isBlank() || !email.contains("@")){
            throw new InvalidInputException("Email cannot empty and must contain @");
        }
        if (passwordHash == null || passwordHash.isBlank()){
            throw new InvalidInputException("Password cannot be empty");
        }
    }
}
