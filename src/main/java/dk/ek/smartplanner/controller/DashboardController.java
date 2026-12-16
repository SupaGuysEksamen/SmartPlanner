package dk.ek.smartplanner.controller;

import dk.ek.smartplanner.model.Project;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import dk.ek.smartplanner.exception.SmartPlannerException;
import dk.ek.smartplanner.model.User;
import dk.ek.smartplanner.service.DashboardService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class DashboardController {

    private static final String SESSION_USER = "user";

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    private User getLoggedInUser(HttpSession session) {
        return (User) session.getAttribute(SESSION_USER);
    }

    @GetMapping("/dashboard")
    public String showOverview(HttpSession session, Model model) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        List<Project> dashboardProjects = dashboardService.getDashboardProjects(user.getId());

        Map<Integer, BigDecimal> projectHours = dashboardService.getProjectHours(dashboardProjects, user.getId());

        model.addAttribute("dashboardProjects", dashboardProjects);
        model.addAttribute("projectHours", projectHours);
        model.addAttribute("activeProjectCount", dashboardService.getActiveProjectCount(user.getId()));
        model.addAttribute("totalEstimatedHours", dashboardService.calculateTotalHoursForUser(user.getId()));
        model.addAttribute("projectsNearDeadlineCount", dashboardService.getProjectsNearDeadlineCount(user.getId()));
        model.addAttribute("workloadOverview", dashboardService.getWorkloadOverview(user.getId()));
        model.addAttribute("projectStatuses", dashboardService.getProjectStatuses(user.getId()));

        return "dashboard";
    }


    @GetMapping("/projects/{id}/dashboard")
    public String showDashboard(@PathVariable int id, HttpSession session, Model model){

        User user = getLoggedInUser(session);
        if (user == null) {
            return "redirect:/login";
        }

        try {
            model.addAttribute("totalHours", dashboardService.calculateTotalHours(id, user.getId()));

            model.addAttribute("dailyHoursNeeded", dashboardService.calculateDailyHoursNeeded(id, user.getId()));
            model.addAttribute("workloadPerEmployee", dashboardService.calculateWorkloadPerEmployee(id, user.getId()));
            model.addAttribute("workloadPerCompetence", dashboardService.calculateWorkloadPerCompetence(id, user.getId()));
            model.addAttribute("projectStatus", dashboardService.getProjectStatus(id, user.getId()));

        } catch (SmartPlannerException e) {
            return "redirect:/projects";
        }
        return "project-dashboard";
    }
}
