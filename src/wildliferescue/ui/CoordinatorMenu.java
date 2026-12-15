package wildliferescue.ui;

import wildliferescue.exception.MissingEquipmentException;
import wildliferescue.exception.RescueSystemException;
import wildliferescue.exception.TeamUnavailableException;
import wildliferescue.model.AnimalCategory;
import wildliferescue.model.Equipment;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueCoordinator;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.service.ConcurrentProcessor;
import wildliferescue.service.IncidentManager;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// Coordinator menu
public class CoordinatorMenu extends Menu {
    private final RescueCoordinator coordinator;
    private final ConcurrentProcessor processor;

    public CoordinatorMenu(IncidentManager manager, InputHelper input, RescueCoordinator coordinator) {
        super(manager, input);
        this.coordinator = coordinator;
        this.processor = new ConcurrentProcessor(manager);
    }

    @Override
    protected String getTitle() {
        return "RESCUE COORDINATOR MENU  -  " + coordinator.getName();
    }

    @Override
    protected String[] getOptions() {
        return new String[] {
            "Report an incident (phone call / message)",
            "View all incidents",
            "View incident details",
            "View pending incidents (priority order)",
            "Search suitable teams for an incident",
            "Assign a rescue team",
            "Update incident status",
            "Register a rescue team",
            "View all rescue teams",
            "Process incoming reports file   [concurrent]",
            "Recalculate all priorities      [concurrent]",
            "Find teams for all pending      [concurrent]",
            "Generate rescue report"
        };
    }

    @Override
    protected boolean handleChoice(int choice) {
        switch (choice) {
            case 1: reportIncident(new Reporter(coordinator.getName() + " (staff)",
                        coordinator.getPhone(), "")); break;
            case 2: printIncidentTable(manager.getAllIncidents()); break;
            case 3: viewIncident(); break;
            case 4: viewPendingQueue(); break;
            case 5: searchTeams(); break;
            case 6: assignTeam(); break;
            case 7: updateStatus(); break;
            case 8: registerTeam(); break;
            case 9: viewTeams(); break;
            case 10: runConcurrent(10); break;
            case 11: runConcurrent(11); break;
            case 12: runConcurrent(12); break;
            case 13: generateReport(); break;
            default: break;
        }
        input.pause();
        return true;
    }

    private void viewPendingQueue() {
        List<RescueIncident> ordered = new ArrayList<>();
        var queue = manager.getPendingQueue();
        while (!queue.isEmpty()) {
            ordered.add(queue.poll());
        }
        System.out.println("Pending incidents - handle from the top:");
        printIncidentTable(ordered);
    }

    private List<RescueTeam> searchTeams(RescueIncident incident) {
        List<RescueTeam> teams = manager.searchAvailableTeams(incident);
        System.out.println("\nIncident " + incident.getIncidentId() + " needs: animal "
                + incident.getAnimal().getCategory() + ", skills " + incident.getRequiredSkills()
                + ", equipment " + incident.getSpecialRequirements());
        if (teams.isEmpty()) {
            System.out.println("  No suitable team is available. The incident stays PENDING ASSIGNMENT.");
        } else {
            System.out.println("Suitable teams (most suitable first):");
            for (int n = 0; n < teams.size(); n++) {
                System.out.println("  " + (n + 1) + ") " + teams.get(n));
            }
        }
        return teams;
    }

    private void searchTeams() {
        String id = input.readLine("Incident ID: ");
        try {
            searchTeams(manager.findIncident(id));
        } catch (RescueSystemException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }

    private void assignTeam() {
        viewPendingQueue();
        String id = input.readLine("\nIncident ID to assign: ");
        RescueIncident incident;
        try {
            incident = manager.findIncident(id);
        } catch (RescueSystemException e) {
            System.out.println("  ! " + e.getMessage());
            return;
        }
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            System.out.println("  ! This incident is already " + incident.getStatus() + ".");
            return;
        }
        List<RescueTeam> suitable = searchTeams(incident);
        if (suitable.isEmpty()) {
            return;
        }
        String teamId = input.readLine("Team ID to assign (suggested " + suitable.get(0).getTeamId() + "): ");
        if (teamId.isEmpty()) {
            teamId = suitable.get(0).getTeamId();
        }
        try {
            manager.assignTeam(incident.getIncidentId(), teamId, coordinator);
            System.out.println("  Team " + teamId.toUpperCase() + " assigned to " + incident.getIncidentId() + ".");
        } catch (TeamUnavailableException e) {
            System.out.println("  ! Team unavailable: " + e.getMessage());
        } catch (MissingEquipmentException e) {
            System.out.println("  ! Missing equipment: " + e.getMessage());
        } catch (RescueSystemException e) {
            System.out.println("  ! Cannot assign: " + e.getMessage());
        }
    }

    private void updateStatus() {
        String id = input.readLine("Incident ID: ");
        IncidentStatus status = input.readEnum("New status:", IncidentStatus.values());
        try {
            manager.updateIncidentStatus(id, status);
            System.out.println("  Status updated to " + status + ".");
        } catch (RescueSystemException | IllegalStateException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }

    private void registerTeam() {
        System.out.println("\n--- Register a rescue team ---");
        String teamId;
        while (true) {
            teamId = input.readText("Team ID (e.g. T07): ", true).toUpperCase();
            if (!manager.teamExists(teamId)) {
                break;
            }
            System.out.println("  ! Team ID " + teamId + " already exists.");
        }
        String name = input.readText("Team name: ", true);
        int max = input.readInt("Maximum simultaneous incidents (1-10): ", 1, 10);
        RescueTeam team = new RescueTeam(teamId, name, max);

        List<String> members = new ArrayList<>();
        while (members.isEmpty()) {
            members = input.readList("Team members, separated by '/': ");
        }
        members.forEach(team::addMember);

        System.out.println("Animal categories this team can handle:");
        // ask again until at least one category is chosen
        while (team.getAnimalCategories().isEmpty()) {
            for (AnimalCategory c : AnimalCategory.values()) {
                if (input.readYesNo("  " + c + "?")) {
                    team.addAnimalCategory(c);
                }
            }
            if (team.getAnimalCategories().isEmpty()) {
                System.out.println("  ! Select at least one animal category.");
            }
        }
        System.out.println("Skills used by the system: Bird handling, Reptile handling, Mammal handling,"
                + " Water rescue, Rope access, Traffic control");
        input.readList("Rescue skills, separated by '/': ").forEach(team::addSkill);
        for (String e : input.readList("Equipment, separated by '/': ")) {
            team.addEquipment(new Equipment(e));
        }
        try {
            manager.registerTeam(team);
            System.out.println("  Team " + teamId + " registered.");
        } catch (RescueSystemException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }

    private void viewTeams() {
        for (RescueTeam t : manager.getAllTeams()) {
            System.out.println(t);
        }
    }

    private void runConcurrent(int option) {
        long start = System.currentTimeMillis();
        try {
            List<String> results;
            if (option == 10) {
                results = processor.processIncomingReports();
                if (results.isEmpty()) {
                    System.out.println("  No incoming reports found in data/incoming_reports.csv");
                }
            } else if (option == 11) {
                results = processor.recalculatePriorities(manager.getAllIncidents());
            } else {
                results = processor.findTeamsForPending();
            }
            results.forEach(r -> System.out.println("  " + r));
            System.out.println("  Done in " + (System.currentTimeMillis() - start) + " ms using worker threads.");
        } catch (RescueSystemException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }

    private void generateReport() {
        try {
            Path file = manager.generateReport();
            System.out.println("  Report saved to " + file.toAbsolutePath());
        } catch (RescueSystemException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }
}
