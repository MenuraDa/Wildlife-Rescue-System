// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue;

import wildliferescue.exception.DuplicateIncidentException;
import wildliferescue.exception.InvalidAnimalTypeException;
import wildliferescue.exception.InvalidCsvDataException;
import wildliferescue.exception.InvalidPriorityException;
import wildliferescue.exception.MissingEquipmentException;
import wildliferescue.exception.MissingLocationException;
import wildliferescue.exception.TeamUnavailableException;
import wildliferescue.model.AnimalCategory;
import wildliferescue.model.Condition;
import wildliferescue.model.Equipment;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.LocationRisk;
import wildliferescue.model.PriorityLevel;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueCoordinator;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.TeamStatus;
import wildliferescue.service.ConcurrentProcessor;
import wildliferescue.service.FileManager;
import wildliferescue.service.IncidentManager;
import wildliferescue.service.PriorityCalculator;
import wildliferescue.service.TeamMatcher;
import wildliferescue.service.Validator;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Automated tests
public class SystemTests {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String id, String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS  " + id + "  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + id + "  " + name);
        }
    }

    private static Reporter reporter() {
        return new Reporter("Test", "0771234567", "");
    }

    private static RescueIncident incident(String id, AnimalCategory c, Condition cond, LocationRisk risk,
                                           int count, boolean danger, List<String> needs) throws Exception {
        return new RescueIncident(id, c, "Test", cond, "Test location", risk, count, danger, needs,
                reporter(), LocalDateTime.now());
    }

    private static RescueTeam team(String id, AnimalCategory c, String skill, String equipment, int max) {
        RescueTeam t = new RescueTeam(id, "Team " + id, max);
        t.addAnimalCategory(c);
        t.addSkill(skill);
        t.addEquipment(new Equipment(equipment));
        return t;
    }

    public static void main(String[] args) throws Exception {
        PriorityCalculator calc = new PriorityCalculator();
        TeamMatcher matcher = new TeamMatcher();
        System.out.println("=== Unit tests: priority ===");

        RescueIncident a = incident("X1", AnimalCategory.MAMMAL, Condition.INJURED, LocationRisk.ROAD_OR_TRAFFIC, 2, true, List.of());
        check("UT01", "Injured+danger+2 animals+road = 30+30+8+20 = 88", calc.calculateScore(a) == 88);
        check("UT02", "Score 88 is CRITICAL", calc.classify(88) == PriorityLevel.CRITICAL);
        RescueIncident b = incident("X2", AnimalCategory.BIRD, Condition.DISPLACED, LocationRisk.OPEN_AREA, 1, false, List.of());
        check("UT03", "Displaced+1+open area = 17 -> LOW", calc.classify(calc.calculateScore(b)) == PriorityLevel.LOW);
        check("UT04", "Boundary values 70/50/30 give CRITICAL/HIGH/MEDIUM",
                calc.classify(70) == PriorityLevel.CRITICAL && calc.classify(50) == PriorityLevel.HIGH
                && calc.classify(30) == PriorityLevel.MEDIUM && calc.classify(29) == PriorityLevel.LOW);
        RescueIncident many = incident("X3", AnimalCategory.BIRD, Condition.INJURED, LocationRisk.OPEN_AREA, 50, false, List.of());
        check("UT05", "Animal points capped at 20 (30+20+3 = 53)", calc.calculateScore(many) == 53);
        boolean thrown = false;
        try {
            a.setPriority(150, PriorityLevel.HIGH);
        } catch (InvalidPriorityException e) {
            thrown = true;
        }
        check("UT06", "Score 150 throws InvalidPriorityException", thrown);

        System.out.println("=== Unit tests: polymorphism / composition ===");
        RescueIncident r = incident("X4", AnimalCategory.REPTILE, Condition.TRAPPED, LocationRisk.WATER, 1, false, List.of());
        check("UT07", "Incident creates a Reptile that needs Reptile handling",
                r.getAnimal().getRequiredSkill().equals("Reptile handling"));
        check("UT08", "Water location adds Water rescue skill", r.getRequiredSkills().contains("Water rescue"));

        System.out.println("=== Unit tests: validation and exceptions ===");
        thrown = false;
        try {
            Validator.parseAnimalCategory("Fish");
        } catch (InvalidAnimalTypeException e) {
            thrown = true;
        }
        check("UT09", "'Fish' throws InvalidAnimalTypeException", thrown);
        check("UT10", "'bird' (lower case) is accepted", Validator.parseAnimalCategory("bird") == AnimalCategory.BIRD);
        thrown = false;
        try {
            new RescueIncident("X5", AnimalCategory.BIRD, "", Condition.INJURED, "  ", LocationRisk.OPEN_AREA,
                    1, false, List.of(), reporter(), LocalDateTime.now());
        } catch (MissingLocationException e) {
            thrown = true;
        }
        check("UT11", "Blank location throws MissingLocationException", thrown);
        thrown = false;
        try {
            Validator.parseInt("abc", "count");
        } catch (InvalidCsvDataException e) {
            thrown = true;
        }
        check("UT12", "'abc' as a number throws InvalidCsvDataException", thrown);
        check("UT13", "Phone 0771234567 valid, 12ab invalid",
                Validator.isValidPhone("0771234567") && !Validator.isValidPhone("12ab"));

        System.out.println("=== Unit tests: team matching ===");
        RescueTeam birdTeam = team("B1", AnimalCategory.BIRD, "Bird handling", "Bird net", 1);
        RescueTeam mammalTeam = team("M1", AnimalCategory.MAMMAL, "Mammal handling", "Animal carrier", 1);
        RescueIncident bird = incident("X6", AnimalCategory.BIRD, Condition.INJURED, LocationRisk.OPEN_AREA, 1, false, List.of("Bird net"));
        List<RescueTeam> found = matcher.findSuitableTeams(bird, List.of(birdTeam, mammalTeam));
        check("UT14", "Only the bird team matches a bird incident", found.size() == 1 && found.get(0) == birdTeam);
        RescueIncident needsCarrier = incident("X7", AnimalCategory.BIRD, Condition.INJURED, LocationRisk.OPEN_AREA, 1, false, List.of("Animal carrier"));
        thrown = false;
        try {
            matcher.validateAssignment(birdTeam, needsCarrier);
        } catch (MissingEquipmentException e) {
            thrown = true;
        }
        check("UT15", "Team without required equipment -> MissingEquipmentException", thrown);
        birdTeam.setStatus(TeamStatus.UNAVAILABLE);
        thrown = false;
        try {
            matcher.validateAssignment(birdTeam, bird);
        } catch (TeamUnavailableException e) {
            thrown = true;
        }
        check("UT16", "Unavailable team -> TeamUnavailableException", thrown);
        birdTeam.setStatus(TeamStatus.AVAILABLE);
        birdTeam.assignIncident(bird);
        check("UT17", "Assignment updates both sides (bi-directional association)",
                bird.getAssignedTeam() == birdTeam && birdTeam.getActiveIncidents().contains(bird)
                && bird.getStatus() == IncidentStatus.ASSIGNED);
        RescueIncident bird2 = incident("X8", AnimalCategory.BIRD, Condition.INJURED, LocationRisk.OPEN_AREA, 1, false, List.of());
        check("UT18", "Team at maximum workload is not suitable", matcher.findSuitableTeams(bird2, List.of(birdTeam)).isEmpty());
        bird.updateStatus(IncidentStatus.COMPLETED);
        check("UT19", "Completing the incident frees the team", birdTeam.getWorkload() == 0
                && birdTeam.getStatus() == TeamStatus.AVAILABLE);
        thrown = false;
        try {
            bird2.updateStatus(IncidentStatus.COMPLETED);
        } catch (IllegalStateException e) {
            thrown = true;
        }
        check("UT20", "Cannot complete an incident with no team", thrown);

        System.out.println("=== Integration tests: manager, files, concurrency ===");
        Path temp = Files.createTempDirectory("rescue-test");
        FileManager files = new FileManager(temp.resolve("data").toString(), temp.resolve("reports").toString());
        IncidentManager manager = new IncidentManager(files);
        manager.registerTeam(team("T1", AnimalCategory.MAMMAL, "Mammal handling", "Animal carrier", 2));
        RescueIncident m1 = manager.reportIncident(AnimalCategory.MAMMAL, "Dog", Condition.INJURED, "Road A",
                LocationRisk.OPEN_AREA, 1, true, List.of("Animal carrier"), reporter());
        check("IT01", "Reported incident gets ID INC-0001 and a priority", m1.getIncidentId().equals("INC-0001")
                && m1.getPriorityLevel() != null);
        thrown = false;
        try {
            manager.addIncident(m1);
        } catch (DuplicateIncidentException e) {
            thrown = true;
        }
        check("IT02", "Adding the same ID again -> DuplicateIncidentException", thrown);
        manager.assignTeam("INC-0001", "T1", new RescueCoordinator("C1", "Coord", "0770000000"));
        IncidentManager reloaded = new IncidentManager(files);
        reloaded.loadTeams();
        List<String> problems = new ConcurrentProcessor(reloaded).loadIncidentsConcurrently();
        RescueIncident back = reloaded.findIncident("INC-0001");
        check("IT03", "Saved assignment is loaded again (file integrity)", problems.isEmpty()
                && back.getAssignedTeam() != null && back.getAssignedTeam().getTeamId().equals("T1")
                && back.getStatus() == IncidentStatus.ASSIGNED);

        // 40 concurrent reports
        List<String> lines = new ArrayList<>();
        lines.add(FileManager.INCOMING_HEADER);
        for (int i = 0; i < 40; i++) {
            lines.add("BIRD,Crow,INJURED,Place " + i + ",OPEN_AREA,1,NO,,Person,0771234567,");
        }
        Files.write(files.getIncomingFile(), lines);
        List<String> results = new ConcurrentProcessor(manager).processIncomingReports();
        Set<String> ids = new HashSet<>();
        Set<String> threads = new HashSet<>();
        for (RescueIncident i : manager.getAllIncidents()) {
            ids.add(i.getIncidentId());
        }
        for (String res : results) {
            threads.add(res.substring(1, res.indexOf(']')));
        }
        check("CT01", "40 concurrent reports -> 41 unique incident IDs", ids.size() == 41
                && manager.getAllIncidents().size() == 41);
        check("CT02", "More than one worker thread was used (" + threads.size() + ")", threads.size() > 1);
        check("CT03", "Incoming file archived after processing", !Files.exists(files.getIncomingFile()));
        List<String> prio = new ConcurrentProcessor(manager).recalculatePriorities(manager.getAllIncidents());
        check("CT04", "Concurrent priority calculation covers all 41 incidents", prio.size() == 41);
        Path report = manager.generateReport();
        check("FT01", "Report file is created", Files.exists(report) && Files.size(report) > 0);

        System.out.println("\nResult: " + passed + " passed, " + failed + " failed");
    }
}
