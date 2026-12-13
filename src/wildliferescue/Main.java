package wildliferescue;

import wildliferescue.exception.FileOperationException;
import wildliferescue.model.RescueCoordinator;
import wildliferescue.model.RescueTeam;
import wildliferescue.service.ConcurrentProcessor;
import wildliferescue.service.FileManager;
import wildliferescue.service.IncidentManager;
import wildliferescue.ui.CoordinatorMenu;
import wildliferescue.ui.InputHelper;
import wildliferescue.ui.ReporterMenu;
import wildliferescue.ui.RescueTeamMenu;

import java.util.List;
import java.util.Scanner;

// Program entry point
public class Main {

    public static void main(String[] args) {
        FileManager fileManager = new FileManager("data", "reports");
        IncidentManager manager = new IncidentManager(fileManager);
        InputHelper input = new InputHelper(new Scanner(System.in));

        System.out.println("==================================================");
        System.out.println("   URBAN WILDLIFE RESCUE COORDINATION SYSTEM");
        System.out.println("==================================================");
        loadData(manager);

        boolean running = true;
        while (running) {
            System.out.println("\nWho are you?");
            System.out.println("  1. Reporter (member of the public)");
            System.out.println("  2. Rescue Coordinator");
            System.out.println("  3. Rescue Team");
            System.out.println("  0. Exit");
            int choice = input.readInt("Select an option: ", 0, 3);
            switch (choice) {
                case 1:
                    new ReporterMenu(manager, input).run();
                    break;
                case 2:
                    coordinatorLogin(manager, input);
                    break;
                case 3:
                    teamLogin(manager, input);
                    break;
                default:
                    running = false;
            }
        }
        fileManager.log("SYSTEM closed");
        System.out.println("Goodbye. All changes have been saved.");
    }

    private static void loadData(IncidentManager manager) {
        try {
            List<String> teamProblems = manager.loadTeams();
            List<String> incidentProblems = new ConcurrentProcessor(manager).loadIncidentsConcurrently();
            System.out.println("Loaded " + manager.getAllTeams().size() + " rescue teams and "
                    + manager.getAllIncidents().size() + " incidents.");
            for (String p : teamProblems) {
                System.out.println("  (warning) teams.csv: " + p);
            }
            for (String p : incidentProblems) {
                System.out.println("  (warning) incidents.csv: " + p);
            }
            manager.getFileManager().log("SYSTEM started - " + manager.getAllIncidents().size() + " incidents loaded");
        } catch (FileOperationException e) {
            System.out.println("  ! " + e.getMessage());
            System.out.println("  The system will start with empty data.");
        }
    }

    private static void coordinatorLogin(IncidentManager manager, InputHelper input) {
        String staffId = input.readText("Staff ID: ", true).toUpperCase();
        String name = input.readText("Your name: ", true);
        String phone = input.readPhone("Your phone: ");
        new CoordinatorMenu(manager, input, new RescueCoordinator(staffId, name, phone)).run();
    }

    private static void teamLogin(IncidentManager manager, InputHelper input) {
        String teamId = input.readLine("Team ID: ");
        try {
            RescueTeam team = manager.findTeam(teamId);
            new RescueTeamMenu(manager, input, team).run();
        } catch (Exception e) {
            System.out.println("  ! " + e.getMessage());
        }
    }
}
