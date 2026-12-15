// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.service;

import wildliferescue.exception.InvalidTeamException;
import wildliferescue.exception.MissingEquipmentException;
import wildliferescue.exception.TeamUnavailableException;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// Finds and checks suitable teams
public class TeamMatcher {

    public boolean isSuitable(RescueTeam team, RescueIncident incident) {
        try {
            validateAssignment(team, incident);
            return true;
        } catch (InvalidTeamException | TeamUnavailableException | MissingEquipmentException e) {
            return false;
        }
    }

    // Best first: lowest workload, most specialised
    public List<RescueTeam> findSuitableTeams(RescueIncident incident, List<RescueTeam> teams) {
        List<RescueTeam> suitable = new ArrayList<>();
        for (RescueTeam team : teams) {
            if (isSuitable(team, incident)) {
                suitable.add(team);
            }
        }
        suitable.sort(Comparator.comparingInt(RescueTeam::getWorkload)
                .thenComparingInt(t -> t.getAnimalCategories().size())
                .thenComparing(RescueTeam::getTeamId));
        return suitable;
    }

    // Throws if the team cannot be assigned
    public void validateAssignment(RescueTeam team, RescueIncident incident)
            throws InvalidTeamException, TeamUnavailableException, MissingEquipmentException {
        if (!team.canHandle(incident.getAnimal().getCategory())) {
            throw new InvalidTeamException("Team " + team.getTeamId() + " does not handle "
                    + incident.getAnimal().getCategory() + " incidents");
        }
        for (String skill : incident.getRequiredSkills()) {
            if (!team.hasSkill(skill)) {
                throw new InvalidTeamException("Team " + team.getTeamId() + " lacks the skill: " + skill);
            }
        }
        if (!team.canTakeIncident()) {
            throw new TeamUnavailableException("Team " + team.getTeamId() + " is " + team.getStatus()
                    + " (workload " + team.getWorkload() + "/" + team.getMaxIncidents() + ")");
        }
        for (String item : incident.getSpecialRequirements()) {
            if (!team.hasEquipment(item)) {
                throw new MissingEquipmentException("Team " + team.getTeamId()
                        + " does not have the required equipment: " + item);
            }
        }
    }
}
