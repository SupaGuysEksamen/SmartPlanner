package dk.ek.smartplanner.service;

import dk.ek.smartplanner.exception.NotFoundException;
import dk.ek.smartplanner.exception.UnauthorizedAccessException;
import dk.ek.smartplanner.model.*;
import dk.ek.smartplanner.repository.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

//Service til dashboard: udregner timer, arbejdsbelastningen og status for en projektleders projekter.
@Service
public class DashboardService {

    // opgave statusværdier defineres her
    private static final String DONE = "DONE";
    private static final String TODO = "TODO";

    // projektstatuser til projektets dashboard; lavet til konstanter, så det ikke staves forskelligt flere steder.
    private static final String STATUS_NO_TASKS = "Ingen opgaver";
    private static final String STATUS_FINISHED = "Afsluttet";
    private static final String STATUS_OVERDUE = "Forsinket";
    private static final String STATUS_CLOSE_TO_DEADLINE = "Tæt på deadline";
    private static final String STATUS_NOT_STARTED = "Ikke påbegyndt";
    private static final String STATUS_IN_PROGRESS = "I gang";

    // Definere mængde på hvor mange timer en ansat har om ugen (37 timer)
    // nemmere at ændre her end ned i koden - hertil udregnes procentdelen udfra de 37 timer
    private static final BigDecimal WEEKLY_CAPACITY = BigDecimal.valueOf(37);

    // Definere hvornår statussen "TÆT PÅ DEADLINE" hvilket vil være 5 dage indtil deadlinen.
    // gør det nemmere at ændre antal af dage senere end at lede i kode, hvis programmet udvides.
    private static final int DAYS_CLOSE_TO_DEADLINE = 5;

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final TaskAssignmentRepository taskAssignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final TaskService taskService;
    private final CompetenceRepository competenceRepository;

    // kontruktør injiceres - giver adgang til nedenstående services og repositories
    public DashboardService(ProjectRepository projectRepository, TaskRepository taskRepository, TaskAssignmentRepository taskAssignmentRepository,
                            EmployeeRepository employeeRepository, TaskService taskService, CompetenceRepository competenceRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.employeeRepository = employeeRepository;
        this.taskService = taskService;
        this.competenceRepository = competenceRepository;
    }

    // Samlede timer for projektet og dets tilhørende delprojekter.
    public BigDecimal calculateTotalHours(int projectId, int requesterId) {

        //først tjekker vi om brugeren har adgang til projektet
        checkAccess(projectId, requesterId);

        //vi starter total timerne med 0
        BigDecimal total = BigDecimal.ZERO;

        // Nu henter vi hovedopgaverne og lægge de timer til totalen
        for (Task task : getMainTasks(projectId)) {

            BigDecimal hours = taskService.getTotalHours(task);

            total = total.add(hours);
        }

        return total;
    }

    // Samlede timer delt med antal hverdage indtil projekts deadline
    public BigDecimal calculateDailyHoursNeeded(int projectId, int requesterId) {

        // nu henter vi projektets samlede timer - med adgangstjek i "calculateTotalHours"
        BigDecimal totalHours = calculateTotalHours(projectId, requesterId);

        // nu henter vi selve projektets, så kan vi se slutdatoen
        Project project = projectRepository.findById(projectId);

        // slutdatoen/deadlinen er nødvendig for at regne det daglige timebehov hvis null er timebehovet 0
        if (project == null || project.getEndDate() == null) {
            return BigDecimal.ZERO;
        }

        // tæller hverdage indtil deadlinen
        long days = countWorkdaysLeft(project);

        // Deler timerne med resterende hverdage
        return totalHours.divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP);
    }


    // Samlede tildelte timer pr. medarbejder på tværs af projektet og delprojekterne.
    public Map<Employee, BigDecimal> calculateWorkloadPerEmployee(int projectId, int requesterId) {

        //adgangstjek
        checkAccess(projectId, requesterId);

        //vi henter de samlede timer pr. medarbejder-id
        Map<Integer, BigDecimal> employeeHours = getHoursPerEmployeeId(projectId);

        Map<Employee, BigDecimal> workload = new HashMap<>();

        // vi går igennem hvert id og slår den rigtige medarbejder op i databasen
        for (Map.Entry<Integer, BigDecimal> entry : employeeHours.entrySet()) {

            Employee employee = employeeRepository.findById(entry.getKey());

            if (employee != null) {
                workload.put(employee, entry.getValue());
            }
        }

        return workload;
    }

    // samlede tildelte timer for en kompetence: timerne af alle medarbejder som har kompetencen
    public Map<Competence, BigDecimal> calculateWorkloadPerCompetence(int projectId, int requesterId) {

        checkAccess(projectId, requesterId);

        // vi henter de samlede timer for medarbejderen i projektet
        Map<Integer, BigDecimal> employeeHours = getHoursPerEmployeeId(projectId);

        Map<Competence, BigDecimal> workload = new HashMap<>();

        // Vi går igennem alle kompetencer, én af gangen
        for (Competence competence : competenceRepository.findAll()) {

            //hver kompetence starter på 0 timer
            BigDecimal totalHours = BigDecimal.ZERO;

            // nu findes medarbejdere der har den givne kompetence.
            List<Employee> employees =
                    employeeRepository.findByCompetenceId(competence.getId());

            // nu kan vi lægge alle medarbejderes timer til den kompetence.
            for (Employee employee : employees) {

                totalHours = totalHours.add(
                        employeeHours.getOrDefault(employee.getId(), BigDecimal.ZERO));
            }

            workload.put(competence, totalHours);
        }

        return workload;
    }


    // Skildre forskellige statusser for hinanden
    public String getProjectStatus(int projectId, int requesterId) {

        checkAccess(projectId, requesterId);

        //vi henter alle projektes opgaver
        List<Task> tasks = getAllTasks(projectId);
        Project project = projectRepository.findById(projectId);

        //tjekker i følgende rækkefølge
        if (tasks.isEmpty()) {
            return STATUS_NO_TASKS;
        }
        if (allTasksHaveStatus(tasks, DONE)) {
            return STATUS_FINISHED;
        }
        if (isOverdue(project)) {
            return STATUS_OVERDUE;
        }

        if (isCloseToDeadline(project)) {
            return STATUS_CLOSE_TO_DEADLINE;
        }
        if (allTasksHaveStatus(tasks, TODO)) {
            return STATUS_NOT_STARTED;
        }
        return STATUS_IN_PROGRESS;
    }

    // private hjælpemetoder


    // Tjekker om brugeren er medlem af projektet, hvis nej kastes en custom exception.
    private void checkAccess(int projectId, int requesterId) {

        //henter projektet der skal tjekkes adgang til
        Project project = projectRepository.findById(projectId);

        if (project == null) {
            throw new NotFoundException("Projektet findes ikke", projectId);
        }

        //Adgangen gives på hovedprojektet så det tjekkes hele vejen igennem deleprojektet optil hvilken hovedprojket den er en del af
        while (project.getParentProjectId() != null) {

            int parentId = project.getParentProjectId();
            project = projectRepository.findById(parentId);

            if (project == null) {
                throw new NotFoundException("Projektet findes ikke", parentId);
            }
        }
        // hovedprojketet hentes udfra brugerens hovedprojekter; findes projektet stopper processen
        // ellers kastes en fejl
        for (Project myProject : projectRepository.findTopLevelByUserId(requesterId)) {

            if (myProject.getId() == project.getId()) {
                return;
            }
        }
        throw new UnauthorizedAccessException();
    }

    // samler alle tildelte timer for en medarbejders-id på tværs af projekter/delprojekter
    private Map<Integer, BigDecimal> getHoursPerEmployeeId(int projectId){
        Map<Integer, BigDecimal> employeeHours = new HashMap<>();

        //går igennem alle projektets opgaver samt. delprojekters opgaver
        for (Task task : getAllTasks(projectId)){

            //henter medarbejdere som er tildelt opgaven plus hvor mange timer der er tildelt opgaven
            List<TaskAssignment> assignments = taskAssignmentRepository.findByTaskId(task.getId());

            for (TaskAssignment assignment : assignments) {

                int employeeId = assignment.getEmployeeId();

                // henter de timer, medarbejderen allerede har fået lagt sammen, starter på 0 timer
                BigDecimal currentHours = employeeHours.getOrDefault(employeeId, BigDecimal.ZERO);

                //vi lægger timerne fra denne tildeling oveni og gemmer og den nye total
                employeeHours.put(employeeId, currentHours.add(assignment.getAllocatedHours()));
            }
        }

        return employeeHours;
    }


    // Samler alle opgaver i projektet og i alle dets delprojekter (rekursivt).
    private List<Task> getAllTasks(int projectId) {

        // henter opgaven der hører til projektet
        List<Task> tasks = new ArrayList<>(taskRepository.findByProjectId(projectId));

        // nu finder vi delprojekterne og metoden kalder sig selv for hver af delprojekterne
        for (Project subProject : projectRepository.findByParentProjectId(projectId)) {
            tasks.addAll(getAllTasks(subProject.getId()));
        }
        return tasks;
    }

    // Alle hovedopgaver som ingen forældre har i dens tilhørende projekter/delprojekter
    // Delopgaver springes over da de bliver lægget til i hovedopgaverne
    private List<Task> getMainTasks(int projectId) {
        List<Task> mainTasks = new ArrayList<>();

        //vi finder hovedopgaverne ved at gå igennem og tjekke opgaverne indtil de ikke har en parentTaskId = hovedopgave
        for (Task task : getAllTasks(projectId)) {
            if (task.getParentTaskId() == null) {
                mainTasks.add(task);
            }
        }
        return mainTasks;
    }


    // Vi tæller fra i dag, eller fra projektets startdato, hvis projektet først starter senere.
    private LocalDate getStartDate(Project project) {
        LocalDate today = LocalDate.now();

        //ligger startdatoen i fremtiden som der tælles fra
        if (project.getStartDate() != null && project.getStartDate().isAfter(today)) {
            return project.getStartDate();
        }
        // ellers tælles fra i dag af
        return today;
    }


    // Tæller hverdage mandag til redag = 5 dage.
    private long countWorkdays(LocalDate start, LocalDate end) {
        long days = 0;
        LocalDate date = start;

        //while loop indtil vi ikke er indenfor deadlinen
        while (!date.isAfter(end)) {
            DayOfWeek day = date.getDayOfWeek();

            //Vi tæller kun dagene der ikke er lørdag og søndag.
            if (day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY) {
                days++;
            }

            // går videre til den næste dag
            date = date.plusDays(1);
        }
        return days;
    }

    // Finder, hvor mange hverdage der er tilbage til deadlinen ( der skal være minndst 1 dag)
    private long countWorkdaysLeft(Project project) {

        //finder dagen vi starter med at tælle hverdagene fra feem mod deadline
        LocalDate start = getStartDate(project);
        long days = countWorkdays(start, project.getEndDate());

        //ingen hverdage tilbage = overskredet deadline
        //returnere altid 1, så der aldrig divideres med 0.
        if (days < 1) {
            return 1;
        }
        return days;
    }


    // Har alle opgaver den givne status? Én opgave med en anden status giver et false.
    private boolean allTasksHaveStatus(List<Task> tasks, String status) {
        for (Task task : tasks) {

            //tjekker hver opgave, hvis en opgave ikke passer tjekkes der ikke flere efterfølgende
            if (!status.equals(task.getStatus())) {
                return false;
            }
        }
        return true;
    }

    // Er deadline passeret? uden en deadline kan projektet ikke være forsinket.
    private boolean isOverdue(Project project) {
        if (project.getEndDate() == null) {
            return false;
        }
        //slutdateoen skal ligge før dagen
        return project.getEndDate().isBefore(LocalDate.now());
    }

    // Er der få hverdage tilbage ift deadlinen.
    private boolean isCloseToDeadline(Project project) {
        if (project.getEndDate() == null) {
            return false;
        }

        //tæller hverdagene fra i dag af til deadline, og sammenligner med grænseværdien (5dage)
        long workdaysLeft = countWorkdays(LocalDate.now(), project.getEndDate());
        return workdaysLeft <= DAYS_CLOSE_TO_DEADLINE;
    }

    //returnere brugerens hovedprojekter (vises på dashboardet
    public List<Project> getDashboardProjects(int requesterId) {

        return projectRepository.findTopLevelByUserId(requesterId);
    }

    // tæller hvor mange af brugerens projekter som ikker er afsluttet/færdige
    public int getActiveProjectCount(int requesterId) {

        int count = 0;

        //henter statussen for hver projekt og tæller dem der ikke er afsluttet
        for (Project project : getDashboardProjects(requesterId)) {


            if (!getProjectStatus(project.getId(), requesterId).equals(STATUS_FINISHED)) {
                count++;
            }
        }
        return count;
    }

    // samler de totale timer på tværs af brugerens hovedprojekter
    public BigDecimal calculateTotalHoursForUser(int requesterId) {

        BigDecimal total = BigDecimal.ZERO;

        //henter hver projekts samlede timer og lægger dem sammen
        for (Project project : getDashboardProjects(requesterId)) {

            total = total.add(calculateTotalHours(project.getId(), requesterId));
        }

        return total;
    }

    // tæller de ikke færdiggjorte projekter som nærmere sig deadlinedagen uden de er OVERDUE
    public int getProjectsNearDeadlineCount(int requesterId) {

        int count = 0;

        // projekter tælles hvis de er tæt på deadline når de ikke er afsluttet.
        for (Project project : getDashboardProjects(requesterId)) {

            if (!isOverdue(project) && isCloseToDeadline(project) && !getProjectStatus(project.getId(), requesterId).equals(STATUS_FINISHED)) {
                count++;
            }
        }

        return count;
    }

    //udregner den ugentlige arbejdsbelasting for medarbejdere inklusiv procentdelen af de 37 timer
    public List<WorkloadOverview> getWorkloadOverview(int requesterId) {

        //starter med at alle medarbejderes timer 0 (LinkedHashMap holder styr på rækkefølgen fra database over medarbejder)
        Map<Employee, BigDecimal> weeklyHoursByEmployee = new LinkedHashMap<>();

        for (Employee employee : employeeRepository.findAll()) {

            //tilføjer timer hvis en medarbejder er tildelt timer i projekterne
            weeklyHoursByEmployee.put(employee, BigDecimal.ZERO);
        }

        //henter brugerens projekter
        List<Project> projects = getDashboardProjects(requesterId);

        for (Project project : projects) {

            LocalDate startDate = project.getStartDate();
            LocalDate endDate = project.getEndDate();

            // springer projekter over hvis datoerne er ugyldige
            if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
                continue;
            }

            // omdanner projektets dage om til uger
            long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;

            BigDecimal projectWeeks = BigDecimal.valueOf(days).divide(BigDecimal.valueOf(7), 4, RoundingMode.HALF_UP);

            Map<Employee, BigDecimal> projectWorkload = calculateWorkloadPerEmployee(project.getId(), requesterId);

            //automatisk fordeler en medarbejders ugentlige timer ud på projektets periode
            for (Employee employee : projectWorkload.keySet()) {

                BigDecimal hours = projectWorkload.get(employee);

                BigDecimal weeklyHours = hours.divide(projectWeeks, 2, RoundingMode.HALF_UP);

                BigDecimal currentWeeklyHours = weeklyHoursByEmployee.get(employee);

                //findes medarbejderen ikke i projektet, startes der på 0
                if (currentWeeklyHours == null) {
                    currentWeeklyHours = BigDecimal.ZERO;
                }

                //Vi lægger projketets ugentlige timer oveni medarbejderens ugentlige totale timer
                weeklyHoursByEmployee.put(employee, currentWeeklyHours.add(weeklyHours));
            }
        }

        //omdanner the ugentligt timer om til procenter for hver medarbejdere
        List<WorkloadOverview> overview = new ArrayList<>();

        for (Employee employee : weeklyHoursByEmployee.keySet()) {

            BigDecimal weeklyHours = weeklyHoursByEmployee.get(employee);

            // vi henter den tidligere definerede ugentlige maksimum på 37 timer (private static final)
            BigDecimal workloadPercentage = weeklyHours.multiply(BigDecimal.valueOf(100)).divide(WEEKLY_CAPACITY, 1, RoundingMode.HALF_UP);

            //samler tallene i et objekt som dashboardet kan vise
            WorkloadOverview workload = new WorkloadOverview(employee.getName(), weeklyHours, WEEKLY_CAPACITY, workloadPercentage);

            overview.add(workload);
    }
        return overview;
}

    // viser det totale projekt timer for et given projekt.
    public Map<Integer, BigDecimal> getProjectHours(
            List<Project> projects, int requesterId) {

        Map<Integer, BigDecimal> projectHours = new HashMap<>();

        for (Project project : projects) {
            BigDecimal hours = calculateTotalHours(
                    project.getId(), requesterId);

            projectHours.put(project.getId(), hours);
        }

        return projectHours;
    }

}