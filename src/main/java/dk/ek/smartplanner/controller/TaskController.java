package dk.ek.smartplanner.controller;

import dk.ek.smartplanner.model.Task;
import org.springframework.ui.Model;
import dk.ek.smartplanner.model.User;
import dk.ek.smartplanner.service.EmployeeService;
import dk.ek.smartplanner.service.TaskService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@Controller
public class TaskController {

    private static final String SESSION_USER = "user";

    private final TaskService taskService;
    private final EmployeeService employeeService;


    public TaskController(TaskService taskService, EmployeeService employeeService) {
        this.taskService = taskService;
        this.employeeService = employeeService;
    }

    private User getLoggedInUser(HttpSession session) {
        return (User) session.getAttribute(SESSION_USER);
    }

    @GetMapping("/tasks/new")
    public String showCreateForm(@RequestParam int projectId, @RequestParam(required = false) Integer parentTaskId,HttpSession session, Model model) {

        User user = getLoggedInUser(session);

        if (user == null){
            return "redirect:/login";
        }

        Task task = new Task();
        task.setProjectId(projectId);
        task.setParentTaskId(parentTaskId);

        model.addAttribute("task", task);
        return "task-form";
    }

    @PostMapping("/tasks")
    public String createTask(@ModelAttribute Task task, HttpSession session) {
        User user = getLoggedInUser(session);
        if (user == null) {
            return "redirect:/login";
        }

        taskService.createTask(task, user.getId());
        return "redirect:/projects/" + task.getProjectId();
    }


    @GetMapping("/tasks/{id}")
    public String showTask(@PathVariable int id, HttpSession session, Model model) {
        User user = getLoggedInUser(session);
        if (user == null){
            return "redirect:/login";
        }
        Task task = taskService.getTaskById(id, user.getId());
        model.addAttribute("task", task);
        model.addAttribute("subTasks", taskService.getSubTasks(id,user.getId()));
        model.addAttribute("totalHours", taskService.getTotalHours(task));
        model.addAttribute("assignments", taskService.getAssignments(id));
        model.addAttribute("employees", employeeService.getAllEmployees());
        return "task-details";
    }

    @GetMapping("/tasks/{id}/edit")
    public String showEditForm(@PathVariable int id, HttpSession session, Model model){

        User user = getLoggedInUser(session);

        if (user == null){
            return "redirect:/login";
        }

        Task task = taskService.getTaskById(id, user.getId());
        model.addAttribute("task", task);
        return "task-form";
    }


    @PostMapping("/tasks/{id}/edit")
    public String updateTask(@PathVariable int id, @ModelAttribute Task task, HttpSession session){

        User user = getLoggedInUser(session);

        if (user == null){
            return "redirect:/login";
        }

        task.setId(id);
        taskService.updateTask(task, user.getId());

        Task updated = taskService.getTaskById(id, user.getId());
        return "redirect:/projects/" + updated.getProjectId();
    }

    @PostMapping("/tasks/{id}/delete")
    public String deleteTask(@PathVariable int id, HttpSession session){

        User user = getLoggedInUser(session);

        if (user == null){
            return "redirect:/login";
        }

        int projectId = taskService.getTaskById(id, user.getId()).getProjectId();
        taskService.deleteTask(id, user.getId());
        return "redirect:/projects/" + projectId;
    }

    @PostMapping("/tasks/{id}/assign")
    public String assignToEmployee(@PathVariable int id, @RequestParam int employeeId, @RequestParam BigDecimal allocatedHours, HttpSession session){

        User user = getLoggedInUser(session);

        if (user == null){
            return "redirect:/login";
        }

        int projectId = taskService.getTaskById(id, user.getId()).getProjectId();
        taskService.assignToEmployee(id, employeeId, allocatedHours, user.getId());
        return "redirect:/projects/" + projectId;
    }

    @PostMapping("/tasks/{id}/unassign")
    public String removeFromEmployee(@PathVariable int id, @RequestParam int employeeId, HttpSession session){

        User user = getLoggedInUser(session);

        if (user == null){
            return "redirect:/login";
        }

        int projectId = taskService.getTaskById(id, user.getId()).getProjectId();
        taskService.removeFromEmployee(id, employeeId, user.getId());
        return "redirect:/projects/" + projectId;
    }
}
