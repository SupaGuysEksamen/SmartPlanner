package dk.ek.smartplanner.controller;

import java.util.List;

import dk.ek.smartplanner.exception.AlreadyExistsException;
import dk.ek.smartplanner.exception.InvalidInputException;
import dk.ek.smartplanner.model.Employee;
import dk.ek.smartplanner.model.User;
import dk.ek.smartplanner.service.CompetenceService;
import dk.ek.smartplanner.service.EmployeeService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class EmployeeController {

    private static final String SESSION_USER = "user";
    private final EmployeeService employeeService;
    private final CompetenceService competenceService;

    public EmployeeController(EmployeeService employeeService, CompetenceService competenceService) {
        this.employeeService = employeeService;
        this.competenceService = competenceService;
    }

    private User getLoggedInUser(HttpSession session) {
        return (User) session.getAttribute(SESSION_USER);
    }


    @GetMapping("/employees")
    public String showEmployees(HttpSession session, Model model) {

        if (getLoggedInUser(session) == null) {
            return "redirect:/login";
        }
        List<Employee> employees = employeeService.getAllEmployees();

        model.addAttribute("employees", employees);
        model.addAttribute("employeeCompetences", employeeService.getCompetencesForEmployees(employees));

        return "employees";
    }
    @GetMapping("/employees/new")
    public String showCreateForm(HttpSession session, Model model) {

        if(getLoggedInUser(session) == null) {
            return "redirect:/login";
        }
        model.addAttribute("employee", new Employee());
        model.addAttribute("competences", competenceService.getAllCompetence());

        return "employee-form";
    }
    @PostMapping("/employees")
    public String createEmployee(@ModelAttribute Employee employee, @RequestParam(required = false) List<Integer> competenceIds,HttpSession session, Model model) {

        if(getLoggedInUser(session) == null) {
            return "redirect:/login";
        }

        try {
            employeeService.createEmployee(employee, competenceIds);

        } catch (InvalidInputException | AlreadyExistsException e) {

            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("competences", competenceService.getAllCompetence());
            model.addAttribute("selectedCompetenceIds", competenceIds);

            return "employee-form";
        }

        return "redirect:/employees";
    }

    @GetMapping("/employees/{id}/edit")
    public String showEditForm(@PathVariable int id,HttpSession session, Model model) {

        if(getLoggedInUser(session) == null) {
            return "redirect:/login";
        }
        Employee employee = employeeService.getEmployee(id);
        if (employee == null) {
            return "redirect:/employees";
        }

        model.addAttribute("employee", employee);
        model.addAttribute("selectedCompetenceIds", employeeService.getCompetenceIds(id));
        model.addAttribute("competences", competenceService.getAllCompetence());

        return "employee-form";
    }

    @PostMapping("/employees/{id}/edit")
    public String updateEmployee(@PathVariable int id, @ModelAttribute Employee employee, @RequestParam(required = false) List<Integer> competenceIds,HttpSession session, Model model) {

        if(getLoggedInUser(session) == null) {
            return "redirect:/login";
        }

        employee.setId(id);

        try {
            employeeService.updateEmployee(employee, competenceIds);
        } catch (InvalidInputException | AlreadyExistsException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("competences", competenceService.getAllCompetence());
            model.addAttribute("selectedCompetenceIds", competenceIds);
            return "employee-form";
        }
        return "redirect:/employees";
    }

    @PostMapping("/employees/{id}/delete")
    public String deleteEmployee(@PathVariable int id, HttpSession session) {

        if(getLoggedInUser(session) == null) {
            return "redirect:/login";
        }
        employeeService.deleteEmployee(id);

        return "redirect:/employees";
    }
}
