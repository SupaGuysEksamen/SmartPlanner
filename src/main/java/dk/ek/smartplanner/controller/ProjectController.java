package dk.ek.smartplanner.controller;

import java.util.List;
import dk.ek.smartplanner.service.EmployeeService;
import dk.ek.smartplanner.exception.InvalidInputException;
import dk.ek.smartplanner.exception.SmartPlannerException;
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
    private static final int PAGE_SIZE = 10;

    private final ProjectService projectService;
    private final TaskService taskService;
    private final EmployeeService employeeService;

    public ProjectController(ProjectService projectService, TaskService taskService, EmployeeService employeeService) {
        this.projectService = projectService;
        this.taskService = taskService;
        this.employeeService = employeeService;
    }

    private User getLoggedInUser(HttpSession session) {
        return (User) session.getAttribute(SESSION_USER);
    }

    @GetMapping("/projects")
    public String showProjects(
            @RequestParam(required = false, defaultValue = "") String search,
            @RequestParam(required = false, defaultValue = "") String status,
            @RequestParam(defaultValue = "0") int page,
            HttpSession session,
            Model model) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        List<Project> filteredProjects =
                projectService.searchProjects(user.getId(), search, status);

        int totalProjects = filteredProjects.size();
        int totalPages = (int) Math.ceil((double) totalProjects / PAGE_SIZE);

        int pageNumber = Math.max(0, Math.min(page, Math.max(0, totalPages - 1)));

        int start = pageNumber * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, totalProjects);

        List<Project> pageProjects = filteredProjects.subList(start, end);

        model.addAttribute("projects", pageProjects);
        model.addAttribute("searchTerm", search);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("pageNumber", pageNumber);
        model.addAttribute("totalPages", totalPages);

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
    public String createProject(@ModelAttribute Project project, HttpSession session, Model model) {
        User user = getLoggedInUser(session);
        if (user == null) {
            return "redirect:/login";
        }

        try {
            projectService.createProject(project, user.getId());
        } catch (InvalidInputException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "project-form";
        } catch (SmartPlannerException e) {
            return "redirect:/projects";
        }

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

        try {
            Project project = projectService.getProject(id, user.getId());

            model.addAttribute("project", project);
            model.addAttribute("subProjects", projectService.getSubProject(id, user.getId()));
            model.addAttribute("tasks", taskService.getTasks(id, user.getId()));
            model.addAttribute("members", projectService.getMembers(id, user.getId()));
            model.addAttribute("allocations", taskService.getAllocationsByProject(id, user.getId()));
            model.addAttribute("employees", employeeService.getAllEmployees());
            model.addAttribute("assignableTaskIds", taskService.getAssignableTaskIds(id, user.getId()));
        } catch (SmartPlannerException e) {
            return "redirect:/projects";
        }


        return "project-details";
    }

    @GetMapping("/projects/{id}/edit")
    public String showEditForm(@PathVariable int id, HttpSession session, Model model) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        try {
            Project project = projectService.getProject(id, user.getId());
            model.addAttribute("project", project);

        } catch (SmartPlannerException e) {

            return "redirect:/projects";
        }


        return "project-form";
    }

    @PostMapping("/projects/{id}/edit")
    public String updateProject(@PathVariable int id, @ModelAttribute Project project,HttpSession session, Model model) {
        User user = getLoggedInUser(session);
        if(user == null) {
            return "redirect:/login";
        }
        project.setId(id);

        try {
            projectService.updateProject(project, user.getId());
        } catch (InvalidInputException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "project-form";
        } catch (SmartPlannerException e) {
            return "redirect:/projects";
        }

        return "redirect:/projects/" + id;
    }

    @PostMapping("/projects/{id}/delete")
    public String deleteProject(@PathVariable int id, HttpSession session) {

        User user = getLoggedInUser(session);
        if (user == null) {
            return "redirect:/login";
        }

        try {
            projectService.deleteProject(id, user.getId());
        } catch (SmartPlannerException e) {
            return "redirect:/projects";
        }

        return "redirect:/projects";
    }

    @PostMapping("/projects/{id}/members")
    public String addMember(@PathVariable int id, @RequestParam int userId, HttpSession session){
        User user = getLoggedInUser(session);
        if(user == null) {
            return "redirect:/login";
        }

        try {
            projectService.addMember(id, userId, user.getId());
        } catch (SmartPlannerException e) {
            return "redirect:/projects/" + id;
        }


        return "redirect:/projects/" + id;
    }

    @PostMapping("/projects/{id}/members/{userId}/delete")
    public String removeMember(@PathVariable int id, @PathVariable int userId, HttpSession session) {
        User user = getLoggedInUser(session);
        if (user == null) {
            return "redirect:/login";
        }

        try {
            projectService.removeMember(id, userId, user.getId());
        } catch (SmartPlannerException e) {
            return "redirect:/projects/" + id;
        }


        return "redirect:/projects/" + id;
    }
}
