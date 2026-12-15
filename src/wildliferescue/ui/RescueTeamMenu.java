// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.ui;

import wildliferescue.exception.RescueSystemException;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.TeamStatus;
import wildliferescue.service.IncidentManager;

import java.util.List;

// Rescue team menu
public class RescueTeamMenu extends Menu {
    private final RescueTeam team;

    public RescueTeamMenu(IncidentManager manager, InputHelper input, RescueTeam team) {
        super(manager, input);
        this.team = team;
    }

    @Override
    protected String getTitle() {
        return "RESCUE TEAM MENU  -  " + team.getTeamId() + " " + team.getTeamName()
                + " [" + team.getStatus() + "]";
    }

    @Override
    protected String[] getOptions() {
        return new String[] {
            "View incidents assigned to my team",
            "View incident details",
            "Update incident status (In progress / Completed)",
            "Change team availability",
            "View my team profile"
        };
    }

    @Override
    protected boolean handleChoice(int choice) {
        switch (choice) {
            case 1:
                printIncidentTable(manager.getIncidentsForTeam(team.getTeamId()));
                break;
            case 2:
                viewIncident();
                break;
            case 3:
                updateStatus();
                break;
            case 4:
                changeAvailability();
                break;
            case 5:
                System.out.println(team);
                System.out.println("Members: " + team.getMembers());
                break;
            default:
                break;
        }
        input.pause();
        return true;
    }

    private void updateStatus() {
        List<RescueIncident> mine = manager.getIncidentsForTeam(team.getTeamId());
        mine.removeIf(i -> i.getStatus() == IncidentStatus.COMPLETED);
        if (mine.isEmpty()) {
            System.out.println("  Your team has no open incidents.");
            return;
        }
        printIncidentTable(mine);
        String id = input.readLine("Incident ID to update: ").toUpperCase();
        boolean isMine = mine.stream().anyMatch(i -> i.getIncidentId().equals(id));
        if (!isMine) {
            System.out.println("  ! " + id + " is not an open incident of your team.");
            return;
        }
        IncidentStatus[] choices = {IncidentStatus.IN_PROGRESS, IncidentStatus.COMPLETED};
        IncidentStatus newStatus = input.readEnum("New status:", choices);
        try {
            manager.updateIncidentStatus(id, newStatus);
            System.out.println("  Status of " + id + " changed to " + newStatus + ".");
        } catch (RescueSystemException | IllegalStateException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }

    private void changeAvailability() {
        TeamStatus[] choices = {TeamStatus.AVAILABLE, TeamStatus.UNAVAILABLE};
        TeamStatus status = input.readEnum("Set team status:", choices);
        try {
            manager.updateTeamStatus(team, status);
            System.out.println("  Team status is now " + team.getStatus() + ".");
        } catch (RescueSystemException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }
}
