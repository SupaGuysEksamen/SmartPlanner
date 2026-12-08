package dk.ek.smartplanner.controller;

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

    @GetMapping("/login")
    public String showlLogin() {
        return "login";
    }

    @PostMapping("/login")
        public String login(@RequestParam String email, @RequestParam String password, HttpSession session, Model model) {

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

}
