package dk.ek.smartplanner.controller;

import dk.ek.smartplanner.model.Project;
import dk.ek.smartplanner.model.User;
import dk.ek.smartplanner.service.ProjectService;
import dk.ek.smartplanner.service.TaskService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class ProjectController {

    private static final String SESSION_USER = "user";

    private final ProjectService projectService;
    private final TaskService taskService;

    public ProjectController(ProjectService projectService, TaskService taskService) {
        this.projectService = projectService;
        this.taskService = taskService;
    }

    private User getLoggedInUser(HttpSession session) {
        return (User) session.getAttribute(SESSION_USER);
    }

    @GetMapping("/projects")
    public String showProjects(HttpSession session, Model model)  {
        User user = getLoggedInUser(session);
        if(user == null) {
            return "redirect:/login";
        }

        model.addAttribute("projects", projectService.getProjects(user.getId()));

        return "projects";
    }

    @GetMapping("/projects/new")
    public String showCreateForm(@RequestParam(required = false) Integer parentProjectId, HttpSession session, Model model) {

        User user = getLoggedInUser(session);
        if(user == null) {
            return "redirect:/login";
        }

        Project project = new Project();
        project.setParentProjectId(parentProjectId);

        model.addAttribute("project", project);

        return "project-form";
    }

    @PostMapping("/projects")
    public String createProject(@ModelAttribute Project project, HttpSession session) {
        User user = getLoggedInUser(session);
        if (user == null) {
            return "redirect:/login";
        }

        projectService.createProject(project, user.getId());

        if (project.getParentProjectId() != null) {
            return "redirect:/projects/" + project.getParentProjectId();
        }

        return "redirect:/projects";
    }

    @GetMapping("/projects/{id}")
    public String showProject(@PathVariable int id, HttpSession session, Model model) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        Project project = projectService.getProject(id, user.getId());

        model.addAttribute("project", project);
        model.addAttribute("subProjects", projectService.getSubProject(id, user.getId()));
        model.addAttribute("tasks", taskService.getTasks(id, user.getId()));
        model.addAttribute("members", projectService.getMembers(id, user.getId()));
        model.addAttribute("allocations", taskService.getAllocationsByProject(id, user.getId()));

        return "project-details";
    }

    @GetMapping("/projects/{id}/edit")
    public String showEditForm(@PathVariable int id, HttpSession session, Model model) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        Project project = projectService.getProject(id, user.getId());

        model.addAttribute("project", project);

        return "project-form";
    }

    @PostMapping("/projects/{id}/edit")
    public String updateProject(@PathVariable int id, @ModelAttribute Project project,HttpSession session) {
        User user = getLoggedInUser(session);
        if(user == null) {
            return "redirect:/login";
        }
        project.setId(id);

        projectService.updateProject(project, user.getId());

        return "redirect:/projects/" + id;
    }

    @PostMapping("/projects/{id}/delete")
    public String deleteProject(@PathVariable int id, HttpSession session) {

        User user = getLoggedInUser(session);
        if (user == null) {
            return "redirect:/login";
        }
        projectService.deleteProject(id, user.getId());

        return "redirect:/projects";
    }

    @PostMapping("/projects/{id}/members")
    public String addMember(@PathVariable int id, @RequestParam int userId, HttpSession session){
        User user = getLoggedInUser(session);
        if(user == null) {
            return "redirect:/login";
        }

        projectService.addMember(id, userId, user.getId());

        return "redirect:/projects/" + id;
    }

    @PostMapping("/projects/{id}/members/{userId}/delete")
    public String removeMember(@PathVariable int id, @PathVariable int userId, HttpSession session) {
        User user = getLoggedInUser(session);
        if (user == null) {
            return "redirect:/login";
        }
        projectService.removeMember(id, userId, user.getId());

        return "redirect:/projects/" + id;
    }
}
