package dk.ek.smartplanner.controller;

import dk.ek.smartplanner.exception.AlreadyExistsException;
import dk.ek.smartplanner.exception.InvalidLoginException;
import dk.ek.smartplanner.model.User;
import dk.ek.smartplanner.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void showLogin_returnsLoginView() throws Exception {

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    void home_redirectsToLogin() throws Exception {

        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void login_withValidCredentials_saveUserInSessionAndRedirectsToDashboard() throws Exception {

        User user = new User(1, "Bente Larsen", "Bente.Larsen@mail.dk","password444","EMPLOYEE");

        when(userService.Login("Bente.Larsen@mail.dk","password444")).thenReturn(user);

        mockMvc.perform(post("/login").param("email","Bente.Larsen@mail.dk").param("password","password444"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andExpect(request().sessionAttribute("user",user));

    }

    @Test
    void login_withWrongPassword_showErrorMessage() throws Exception {

        when(userService.Login("Lars.Henriksen@mail.dk","wrong123")).thenThrow(new InvalidLoginException());

        mockMvc.perform(post("/login")
                        .param("email", "Lars.Henriksen@mail.dk")
                        .param("password","wrong123"))
                .andExpect(status().isOk()).andExpect(view().name("login"))
                .andExpect(model().attribute("errorMessage", "Forkert e-maill eller kodeord"))
                .andExpect(request().sessionAttributeDoesNotExist("user"));
    }

    @Test
    void logout_invalidatesSessionAndRedirectsToLogin() throws Exception {

        User user = new User(1, "Lars Henriksen", "Lars.Henriksen@mail.dk","password123","EMPLOYEE");

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", user);

        mockMvc.perform(post("/logout")
                .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        assertTrue(session.isInvalid());
    }

    @Test
    void showCreateUserForm_ifNotLoggedIn_redirectsLogin() throws Exception {

        mockMvc.perform(get("/users/new"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void showCreateUserForm_ifNotAdmin_redirectsDashboard() throws Exception {

        User user = new User(1, "Bente Larsen", "Bente.Larsen@mail.dk","password444","EMPLOYEE");

        mockMvc.perform(get("/users/new").sessionAttr("user",user))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));

    }

    @Test
    void showCreateUserForm_ifAdmin_returnsUserFormView() throws Exception {

        User admin = new User(2,"Admin Bente","BenteAdmin@mail.dk","password321","IT_ADMIN");

        mockMvc.perform(get("/users/new").sessionAttr("user", admin))
                .andExpect(status().isOk())
                .andExpect(view().name("user-form"))
                .andExpect(model().attribute("success",false));

    }

    @Test
    void createUser_ifNotAdmin_redirectToDashboardAndDoesNotRegister() throws Exception {

        User user = new User(1, "Bente Larsen", "Bente.Larsen@mail.dk","password444","EMPLOYEE");

        mockMvc.perform(post("/users")
                .sessionAttr("user", user)
                        .param("name", "Bente Larsen")
                        .param("email", "Bente.Larsen@mail.dk")
                        .param("password", "password444")
                        .param("role", "EMPLOYEE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));

        verify(userService, never()).register(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void createUser_ifEmailAlreadyExist_showsErrorMessageAndKeepsInput() throws Exception {
        User admin = new User(2,"Admin Bente","BenteAdmin@mail.dk","password321","IT_ADMIN");

        doThrow(new AlreadyExistsException("This email already exists")).when(userService).register("Lars Henriksen", "Lars.Henriksen@mail.dk","password321", "EMPLOYEE");

        mockMvc.perform(post("/users")
                .sessionAttr("user", admin)
                        .param("name","Lars Henriksen")
                        .param("email","Lars.Henriksen@mail.dk")
                        .param("password","password321")
                        .param("role","EMPLOYEE"))
                .andExpect(status().isOk())
                .andExpect(view().name("user-form"))
                .andExpect(model().attribute("errorMessage","This email already exists"))
                .andExpect(model().attribute("name", "Lars Henriksen"))
                .andExpect(model().attribute("email","Lars.Henriksen@mail.dk"))
                .andExpect(model().attribute("selectedRole", "EMPLOYEE"));
    }
}