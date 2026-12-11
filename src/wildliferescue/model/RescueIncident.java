package wildliferescue.model;

import wildliferescue.exception.InvalidPriorityException;
import wildliferescue.exception.MissingLocationException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// A reported rescue incident
public class RescueIncident implements CsvConvertible, Comparable<RescueIncident> {
    public static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String incidentId;
    private final Animal animal;  // composition
    private final Condition condition;
    private final String location;
    private final LocationRisk locationRisk;
    private final int numberOfAnimals;
    private final boolean immediateDanger;
    private final List<String> specialRequirements;
    private final Reporter reporter;
    private final LocalDateTime reportedAt;

    private int priorityScore;
    private PriorityLevel priorityLevel;
    private IncidentStatus status;
    private RescueTeam assignedTeam;  // 0..1
    private String assignedBy = "";  // coordinator name

    public RescueIncident(String incidentId, AnimalCategory category, String species,
                          Condition condition, String location, LocationRisk locationRisk,
                          int numberOfAnimals, boolean immediateDanger,
                          List<String> specialRequirements, Reporter reporter,
                          LocalDateTime reportedAt) throws MissingLocationException {
        if (location == null || location.isBlank()) {
            throw new MissingLocationException("Location is required for incident " + incidentId);
        }
        if (numberOfAnimals < 1) {
            throw new IllegalArgumentException("Number of animals must be at least 1");
        }
        this.incidentId = incidentId;
        this.animal = createAnimal(category, species);
        this.condition = condition;
        this.location = location.trim();
        this.locationRisk = locationRisk;
        this.numberOfAnimals = numberOfAnimals;
        this.immediateDanger = immediateDanger;
        this.specialRequirements = new ArrayList<>(specialRequirements);
        this.reporter = reporter;
        this.reportedAt = reportedAt;
        this.status = IncidentStatus.PENDING_ASSIGNMENT;
    }

    // Composition: the incident creates its Animal
    private Animal createAnimal(AnimalCategory category, String species) {
        switch (category) {
            case BIRD:
                return new Bird(species);
            case REPTILE:
                return new Reptile(species);
            default:
                return new Mammal(species);
        }
    }

    // priority
    public void setPriority(int score, PriorityLevel level) throws InvalidPriorityException {
        if (score < 0 || score > 100) {
            throw new InvalidPriorityException("Priority score must be 0-100 but was " + score);
        }
        if (level == null) {
            throw new InvalidPriorityException("Priority level is missing for " + incidentId);
        }
        this.priorityScore = score;
        this.priorityLevel = level;
    }

    // Skill from the animal + skill from the location
    public List<String> getRequiredSkills() {
        List<String> needed = new ArrayList<>();
        needed.add(animal.getRequiredSkill());
        if (locationRisk.getRequiredSkill() != null) {
            needed.add(locationRisk.getRequiredSkill());
        }
        return needed;
    }

    // status / team
    // Called by RescueTeam.assignIncident()
    void setAssignedTeam(RescueTeam team) {
        this.assignedTeam = team;
        this.status = IncidentStatus.ASSIGNED;
    }

    // Used when loading from CSV
    public void restoreState(IncidentStatus savedStatus, RescueTeam team, String savedAssignedBy) {
        this.assignedBy = (savedAssignedBy == null) ? "" : savedAssignedBy;
        if (team != null && (savedStatus == IncidentStatus.ASSIGNED || savedStatus == IncidentStatus.IN_PROGRESS)) {
            team.assignIncident(this);
        } else {
            this.assignedTeam = team;  // completed: record only
        }
        this.status = savedStatus;
    }

    public void setAssignedBy(String coordinatorName) {
        this.assignedBy = coordinatorName;
    }

    public void updateStatus(IncidentStatus newStatus) {
        if (status == IncidentStatus.COMPLETED) {
            throw new IllegalStateException("Incident " + incidentId + " is already completed");
        }
        if ((newStatus == IncidentStatus.IN_PROGRESS || newStatus == IncidentStatus.COMPLETED)
                && assignedTeam == null) {
            throw new IllegalStateException("Incident " + incidentId + " has no team assigned yet");
        }
        if (newStatus == IncidentStatus.PENDING_ASSIGNMENT && assignedTeam != null) {
            assignedTeam.releaseIncident(this);
            assignedTeam = null;
        }
        if (newStatus == IncidentStatus.COMPLETED) {
            assignedTeam.releaseIncident(this);
        }
        this.status = newStatus;
    }

    // getters
    public String getIncidentId() { return incidentId; }
    public Animal getAnimal() { return animal; }
    public Condition getCondition() { return condition; }
    public String getLocation() { return location; }
    public LocationRisk getLocationRisk() { return locationRisk; }
    public int getNumberOfAnimals() { return numberOfAnimals; }
    public boolean isImmediateDanger() { return immediateDanger; }
    public List<String> getSpecialRequirements() { return new ArrayList<>(specialRequirements); }
    public Reporter getReporter() { return reporter; }
    public LocalDateTime getReportedAt() { return reportedAt; }
    public int getPriorityScore() { return priorityScore; }
    public PriorityLevel getPriorityLevel() { return priorityLevel; }
    public IncidentStatus getStatus() { return status; }
    public RescueTeam getAssignedTeam() { return assignedTeam; }
    public String getAssignedBy() { return assignedBy; }

    // Order: level, then score, then time
    @Override
    public int compareTo(RescueIncident other) {
        int byLevel = this.priorityLevel.compareTo(other.priorityLevel);
        if (byLevel != 0) {
            return byLevel;
        }
        int byScore = Integer.compare(other.priorityScore, this.priorityScore);
        if (byScore != 0) {
            return byScore;
        }
        return this.reportedAt.compareTo(other.reportedAt);
    }

    @Override
    public String toCsv() {
        String teamId = (assignedTeam == null) ? "" : assignedTeam.getTeamId();
        return String.join(CSV_SEPARATOR,
                incidentId,
                animal.getCategory().name(),
                animal.getSpecies(),
                condition.name(),
                location,
                locationRisk.name(),
                String.valueOf(numberOfAnimals),
                immediateDanger ? "YES" : "NO",
                String.join(LIST_SEPARATOR, specialRequirements),
                reporter.getName(),
                reporter.getPhone(),
                reporter.getEmail(),
                String.valueOf(priorityScore),
                priorityLevel == null ? "" : priorityLevel.name(),
                status.name(),
                teamId,
                assignedBy,
                reportedAt.format(TIME_FORMAT));
    }

    // One-line summary
    public String toSummary() {
        String team = (assignedTeam == null) ? "-" : assignedTeam.getTeamId();
        return String.format("%-9s %-9s %-3d %-8s %-10s %-24s %-19s %s",
                incidentId, priorityLevel, priorityScore, animal.getCategory(), condition,
                shorten(location, 24), status, team);
    }

    // Full details
    public String toDetails() {
        StringBuilder sb = new StringBuilder();
        sb.append("Incident ID       : ").append(incidentId).append('\n');
        sb.append("Reported at       : ").append(reportedAt.format(TIME_FORMAT)).append('\n');
        sb.append("Animal            : ").append(animal).append(" x ").append(numberOfAnimals).append('\n');
        sb.append("Condition         : ").append(condition).append('\n');
        sb.append("Location          : ").append(location).append(" [").append(locationRisk).append("]\n");
        sb.append("Immediate danger  : ").append(immediateDanger ? "Yes" : "No").append('\n');
        sb.append("Special needs     : ").append(specialRequirements.isEmpty() ? "None" : specialRequirements).append('\n');
        sb.append("Required skills   : ").append(getRequiredSkills()).append('\n');
        sb.append("Handling advice   : ").append(animal.getHandlingAdvice()).append('\n');
        sb.append("Priority          : ").append(priorityLevel).append(" (score ").append(priorityScore).append("/100)\n");
        sb.append("Status            : ").append(status).append('\n');
        sb.append("Assigned team     : ").append(assignedTeam == null ? "None" : assignedTeam.getTeamId()
                + " - " + assignedTeam.getTeamName()).append('\n');
        if (!assignedBy.isEmpty()) {
            sb.append("Assigned by       : ").append(assignedBy).append('\n');
        }
        sb.append("Reporter          : ").append(reporter.getName()).append(", ").append(reporter.getPhone());
        if (!reporter.getEmail().isEmpty()) {
            sb.append(", ").append(reporter.getEmail());
        }
        return sb.toString();
    }

    private static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }
}
