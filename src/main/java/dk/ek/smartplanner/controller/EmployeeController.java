package dk.ek.smartplanner.controller;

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
        model.addAttribute("employees", employeeService.getEmployees());

        return "employees";
    }

    @GetMapping("/employees/{id}")
    public String showEmployee(@PathVariable int id, Model model) {
        Employee employee = employeeService.getEmployee(id);
        if (employee == null) {
            return "redirect:/employees";
        }
        model.addAttribute("employee", employee);
        model.addAttribute("competences",competenceService.getEmployeeCompetences(id));
        model.addAttribute("allCompetences", competenceService.getAllCompetences());

        return "employee-detail";
    }
    @GetMapping("/employees/create")
    public String showCreateForm(Model model) {
        model.addAttribute("employee", new Employee());

        return "employee-form";
    }

    @PostMapping("/employees/{id}/edit")
    public String updateEmployee(@PathVariable int id, @ModelAttribute Employee employee) {

        employee.setId(id);

        employeeService.updateEmployee(employee);

        return "redirect:/employees/" + id;
    }

    @PostMapping("/employees/{id}/delete")
    public String deleteEmployee(@PathVariable int id) {
        employeeService.deleteEmployee(id);

        return "redirect:/employees";
    }

    @PostMapping("/employees/{id}/competenes")
    public String addCompetence(@PathVariable int id, @RequestParam int competenceId){
        employeeService.addCompetence(id, competenceId);

        return "redirect:/employees/" + id;
    }

    @PostMapping("/employees/{id}/competences/{competenceId}/delete")
    public String removeCompetence(@PathVariable int id, @PathVariable int competenceId) {

        employeeService.removeCompetence(id, competenceId);

        return "redirect:/employees/" + id;
    }
}
