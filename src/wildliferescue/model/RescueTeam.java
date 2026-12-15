// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.model;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// A rescue team profile
public class RescueTeam implements CsvConvertible {
    private final String teamId;
    private String teamName;
    private final List<String> members = new ArrayList<>();
    private final EnumSet<AnimalCategory> animalCategories = EnumSet.noneOf(AnimalCategory.class);
    private final List<String> skills = new ArrayList<>();
    private final List<Equipment> equipmentList = new ArrayList<>();
    private TeamStatus status;
    private int maxIncidents;
    private final List<RescueIncident> activeIncidents = new ArrayList<>();

    public RescueTeam(String teamId, String teamName, int maxIncidents) {
        this.teamId = teamId;
        this.teamName = teamName;
        this.maxIncidents = maxIncidents;
        this.status = TeamStatus.AVAILABLE;
    }

    // add details
    public void addMember(String member) {
        members.add(member.trim());
    }

    public void addAnimalCategory(AnimalCategory category) {
        animalCategories.add(category);
    }

    public void addSkill(String skill) {
        skills.add(skill.trim());
    }

    public void addEquipment(Equipment equipment) {
        equipmentList.add(equipment);
    }

    // checks
    public boolean canHandle(AnimalCategory category) {
        return animalCategories.contains(category);
    }

    public boolean hasSkill(String skill) {
        for (String s : skills) {
            if (s.equalsIgnoreCase(skill)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasEquipment(String equipmentName) {
        for (Equipment e : equipmentList) {
            if (e.matches(equipmentName)) {
                return true;
            }
        }
        return false;
    }

    public synchronized boolean hasCapacity() {
        return activeIncidents.size() < maxIncidents;
    }

    // Not unavailable and below max workload
    public synchronized boolean canTakeIncident() {
        return status != TeamStatus.UNAVAILABLE && hasCapacity();
    }

    // assignment
    public synchronized void assignIncident(RescueIncident incident) {
        if (!activeIncidents.contains(incident)) {
            activeIncidents.add(incident);
        }
        incident.setAssignedTeam(this);  // update both sides
        status = TeamStatus.ASSIGNED;
    }

    public synchronized void releaseIncident(RescueIncident incident) {
        activeIncidents.remove(incident);
        if (activeIncidents.isEmpty() && status == TeamStatus.ASSIGNED) {
            status = TeamStatus.AVAILABLE;
        }
    }

    public synchronized void setStatus(TeamStatus newStatus) {
        if (newStatus == TeamStatus.AVAILABLE && !activeIncidents.isEmpty()) {
            status = TeamStatus.ASSIGNED;
        } else {
            status = newStatus;
        }
    }

    // getters
    public String getTeamId() {
        return teamId;
    }

    public String getTeamName() {
        return teamName;
    }

    public List<String> getMembers() {
        return new ArrayList<>(members);  // copy
    }

    public Set<AnimalCategory> getAnimalCategories() {
        return EnumSet.copyOf(animalCategories);
    }

    public List<String> getSkills() {
        return new ArrayList<>(skills);
    }

    public List<Equipment> getEquipmentList() {
        return new ArrayList<>(equipmentList);
    }

    public synchronized TeamStatus getStatus() {
        return status;
    }

    public int getMaxIncidents() {
        return maxIncidents;
    }

    public synchronized int getWorkload() {
        return activeIncidents.size();
    }

    public synchronized List<RescueIncident> getActiveIncidents() {
        return new ArrayList<>(activeIncidents);
    }

    @Override
    public String toCsv() {
        List<String> cats = new ArrayList<>();
        for (AnimalCategory c : animalCategories) {
            cats.add(c.name());
        }
        List<String> eq = new ArrayList<>();
        for (Equipment e : equipmentList) {
            eq.add(e.getName());
        }
        // ASSIGNED is rebuilt on load
        TeamStatus saved = (status == TeamStatus.UNAVAILABLE) ? TeamStatus.UNAVAILABLE : TeamStatus.AVAILABLE;
        return String.join(CSV_SEPARATOR,
                teamId, teamName,
                String.join(LIST_SEPARATOR, members),
                String.join(LIST_SEPARATOR, cats),
                String.join(LIST_SEPARATOR, skills),
                String.join(LIST_SEPARATOR, eq),
                saved.name(),
                String.valueOf(maxIncidents));
    }

    @Override
    public String toString() {
        return String.format("%-6s %-18s %-11s workload %d/%d | animals %s | skills %s | equipment %s",
                teamId, teamName, getStatus(), getWorkload(), maxIncidents,
                animalCategories, skills, equipmentList);
    }
}
