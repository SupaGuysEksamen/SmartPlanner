package dk.ek.smartplanner.controller;

import java.util.List;

import dk.ek.smartplanner.exception.AlreadyExistsException;
import dk.ek.smartplanner.exception.InvalidInputException;
import dk.ek.smartplanner.model.Employee;
import dk.ek.smartplanner.service.CompetenceService;
import dk.ek.smartplanner.service.EmployeeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class EmployeeController {

    private final EmployeeService employeeService;
    private final CompetenceService competenceService;

    public EmployeeController(EmployeeService employeeService, CompetenceService competenceService) {
        this.employeeService = employeeService;
        this.competenceService = competenceService;
    }

    @GetMapping("/employees")
    public String showEmployees(Model model) {
        model.addAttribute("employees", employeeService.getAllEmployees());

        return "employees";
    }
    @GetMapping("/employees/new")
    public String showCreateForm(Model model) {
        model.addAttribute("employee", new Employee());
        model.addAttribute("competences", competenceService.getAllCompetence());

        return "employee-form";
    }
    @PostMapping("/employees")
    public String createEmployee(@ModelAttribute Employee employee, @RequestParam(required = false) List<Integer> competenceIds, Model model) {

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

    @GetMapping("/employees/{id}")
    public String showEmployee(@PathVariable int id, Model model) {
        Employee employee = employeeService.getEmployee(id);
        if (employee == null) {
            return "redirect:/employees";
        }

        model.addAttribute("employee", employee);

        return "employee-detail";
    }

    @GetMapping("/employees/{id}/edit")
    public String showEditForm(@PathVariable int id, Model model) {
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
    public String updateEmployee(@PathVariable int id, @ModelAttribute Employee employee, @RequestParam(required = false) List<Integer> competenceIds, Model model) {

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
    public String deleteEmployee(@PathVariable int id) {

        employeeService.deleteEmployee(id);

        return "redirect:/employees";
    }
}
