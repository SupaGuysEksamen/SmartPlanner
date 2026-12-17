package dk.ek.smartplanner.controller;

import dk.ek.smartplanner.exception.AlreadyExistsException;
import dk.ek.smartplanner.exception.InvalidInputException;
import dk.ek.smartplanner.exception.InvalidLoginException;
import dk.ek.smartplanner.model.User;
import dk.ek.smartplanner.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class UserController {

    private final UserService userService;

    private static final String SESSION_USER = "user";

    public UserController(UserService userService) {
        this.userService = userService;
    }

    private User getLoggedInUser(HttpSession session) {
        return (User) session.getAttribute(SESSION_USER);
    }

    private boolean isITAdmin(User user) {
        return user != null && "IT_ADMIN".equals(user.getRole());
    }

    @GetMapping("/login")
    public String showLogin() {
        return "login";
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String email,
            @RequestParam String password,
            HttpSession session,
            Model model) {

        User user;

        try {
            user = userService.Login(email, password);
        } catch (InvalidLoginException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "login";
        }

        session.setAttribute(SESSION_USER, user);

        return "redirect:/dashboard";
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();

        return "redirect:/login";
    }

    @GetMapping("/users/new")
    public String showCreateUserForm(HttpSession session, Model model,
                                     @RequestParam(defaultValue = "false") boolean success) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        if (!isITAdmin(user)) {
            return "redirect:/dashboard";
        }

        model.addAttribute("success", success);

        return "user-form";
    }

    @PostMapping("/users")
    public String createUser(
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String role,
            HttpSession session,
            Model model) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        if (!isITAdmin(user)) {
            return "redirect:/dashboard";
        }

        try {
            userService.register(name, email, password, role);

            return "redirect:/users/new?success=true";

        } catch (AlreadyExistsException e) {
            model.addAttribute("errorMessage", e.getMessage());

        } catch (InvalidInputException e) {
            model.addAttribute("errorMessage", e.getMessage());
        }

        model.addAttribute("name", name);
        model.addAttribute("email", email);
        model.addAttribute("selectedRole", role);

        return "user-form";
    }
}