// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.service;

import wildliferescue.exception.DuplicateIncidentException;
import wildliferescue.exception.FileOperationException;
import wildliferescue.exception.InvalidCsvDataException;
import wildliferescue.exception.InvalidTeamException;
import wildliferescue.exception.RescueSystemException;
import wildliferescue.model.AnimalCategory;
import wildliferescue.model.Condition;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.LocationRisk;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueCoordinator;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.TeamStatus;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.TreeMap;

// Holds incidents and teams and runs the use cases
public class IncidentManager {
    private final Map<String, RescueIncident> incidents = new TreeMap<>();
    private final Map<String, RescueTeam> teams = new LinkedHashMap<>();
    private final PriorityCalculator priorityCalculator = new PriorityCalculator();
    private final TeamMatcher teamMatcher = new TeamMatcher();
    private final FileManager fileManager;
    private int nextIncidentNumber = 1;

    public IncidentManager(FileManager fileManager) {
        this.fileManager = fileManager;
    }

    // loading

    // Load teams before incidents
    public List<String> loadTeams() throws FileOperationException {
        List<String> problems = new ArrayList<>();
        for (String line : fileManager.readDataLines(fileManager.getTeamFile())) {
            try {
                RescueTeam team = fileManager.parseTeam(line);
                if (teams.containsKey(team.getTeamId())) {
                    throw new InvalidTeamException("Duplicate team ID " + team.getTeamId());
                }
                teams.put(team.getTeamId(), team);
            } catch (RescueSystemException e) {
                problems.add(e.getMessage());
            }
        }
        return problems;
    }

    public synchronized void addIncident(RescueIncident incident) throws DuplicateIncidentException {
        if (incidents.containsKey(incident.getIncidentId())) {
            throw new DuplicateIncidentException("Duplicate incident ID " + incident.getIncidentId());
        }
        incidents.put(incident.getIncidentId(), incident);
        updateNextNumber(incident.getIncidentId());
    }

    private void updateNextNumber(String id) {
        try {
            int number = Integer.parseInt(id.substring(id.indexOf('-') + 1));
            nextIncidentNumber = Math.max(nextIncidentNumber, number + 1);
        } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
        }
    }

    // Unique ID (thread safe)
    private synchronized String generateIncidentId() {
        String id;
        do {
            id = String.format("INC-%04d", nextIncidentNumber++);
        } while (incidents.containsKey(id));
        return id;
    }

    // Report Incident
    public RescueIncident reportIncident(AnimalCategory category, String species, Condition condition,
                                         String location, LocationRisk risk, int numberOfAnimals,
                                         boolean danger, List<String> requirements, Reporter reporter)
            throws RescueSystemException {
        String checkedLocation = Validator.requireLocation(location);
        RescueIncident incident;
        synchronized (this) {
            incident = new RescueIncident(generateIncidentId(), category, species, condition, checkedLocation,
                    risk, numberOfAnimals, danger, requirements, reporter, LocalDateTime.now());
            priorityCalculator.assess(incident);
            addIncident(incident);
            saveIncidents();
        }
        fileManager.log("REPORTED " + incident.getIncidentId() + " " + incident.getPriorityLevel()
                + " by " + reporter.getName());
        return incident;
    }

    // Incoming CSV line -> incident
    public RescueIncident reportFromCsvLine(String line) throws RescueSystemException {
        String[] f = line.split(",", -1);
        if (f.length != 11) {
            throw new InvalidCsvDataException("Incoming report needs 11 fields but has " + f.length + ": " + line);
        }
        if (!Validator.isValidPhone(f[9].trim())) {
            throw new InvalidCsvDataException("Invalid reporter phone '" + f[9] + "'");
        }
        int count = Validator.parseInt(f[5], "numberOfAnimals");
        if (count < 1) {
            throw new InvalidCsvDataException("Number of animals must be at least 1");
        }
        return reportIncident(
                Validator.parseAnimalCategory(f[0]),
                f[1],
                Validator.parseEnum(Condition.class, f[2], "condition"),
                f[3],
                Validator.parseEnum(LocationRisk.class, f[4], "location risk"),
                count,
                Validator.parseYesNo(f[6], "immediateDanger"),
                Validator.splitList(f[7]),
                new Reporter(f[8].trim(), f[9].trim(), f[10].trim()));
    }

    // Register Rescue Team
    public synchronized void registerTeam(RescueTeam team) throws RescueSystemException {
        if (teams.containsKey(team.getTeamId())) {
            throw new InvalidTeamException("Team ID " + team.getTeamId() + " already exists");
        }
        if (team.getAnimalCategories().isEmpty()) {
            throw new InvalidTeamException("A team must handle at least one animal category");
        }
        teams.put(team.getTeamId(), team);
        saveTeams();
        fileManager.log("TEAM REGISTERED " + team.getTeamId());
    }

    // Search and Assign Rescue Team
    public List<RescueTeam> searchAvailableTeams(RescueIncident incident) {
        return teamMatcher.findSuitableTeams(incident, getAllTeams());
    }

    public synchronized void assignTeam(String incidentId, String teamId, RescueCoordinator coordinator)
            throws RescueSystemException {
        RescueIncident incident = findIncident(incidentId);
        RescueTeam team = findTeam(teamId);
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new InvalidTeamException("Incident " + incidentId + " is not pending (status "
                    + incident.getStatus() + ")");
        }
        teamMatcher.validateAssignment(team, incident);
        team.assignIncident(incident);
        incident.setAssignedBy(coordinator.getName());
        saveAll();
        fileManager.log("ASSIGNED " + incidentId + " -> " + teamId + " by " + coordinator.getName());
    }

    // Update Incident Status
    public synchronized void updateIncidentStatus(String incidentId, IncidentStatus newStatus)
            throws RescueSystemException {
        RescueIncident incident = findIncident(incidentId);
        incident.updateStatus(newStatus);
        saveAll();
        fileManager.log("STATUS " + incidentId + " -> " + newStatus);
    }

    public synchronized void updateTeamStatus(RescueTeam team, TeamStatus status)
            throws FileOperationException {
        team.setStatus(status);
        saveTeams();
        fileManager.log("TEAM " + team.getTeamId() + " status -> " + team.getStatus());
    }

    // Generate Rescue Report
    public Path generateReport() throws FileOperationException {
        Path file = fileManager.writeReport(getAllIncidents());
        fileManager.log("REPORT generated " + file.getFileName());
        return file;
    }

    // find and list
    public synchronized RescueIncident findIncident(String id) throws InvalidCsvDataException {
        RescueIncident incident = incidents.get(id.trim().toUpperCase());
        if (incident == null) {
            throw new InvalidCsvDataException("No incident with ID " + id);
        }
        return incident;
    }

    public synchronized RescueTeam findTeam(String id) throws InvalidTeamException {
        RescueTeam team = teams.get(id.trim().toUpperCase());
        if (team == null) {
            throw new InvalidTeamException("No team with ID " + id);
        }
        return team;
    }

    public synchronized boolean teamExists(String id) {
        return teams.containsKey(id.trim().toUpperCase());
    }

    public synchronized List<RescueIncident> getAllIncidents() {
        return new ArrayList<>(incidents.values());
    }

    public synchronized List<RescueTeam> getAllTeams() {
        return new ArrayList<>(teams.values());
    }

    public synchronized Map<String, RescueTeam> getTeamMap() {
        return new LinkedHashMap<>(teams);
    }

    // Pending incidents, most urgent first
    public synchronized PriorityQueue<RescueIncident> getPendingQueue() {
        PriorityQueue<RescueIncident> queue = new PriorityQueue<>();
        for (RescueIncident i : incidents.values()) {
            if (i.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                queue.add(i);
            }
        }
        return queue;
    }

    public synchronized List<RescueIncident> getIncidentsForTeam(String teamId) {
        List<RescueIncident> result = new ArrayList<>();
        for (RescueIncident i : incidents.values()) {
            if (i.getAssignedTeam() != null && i.getAssignedTeam().getTeamId().equalsIgnoreCase(teamId)) {
                result.add(i);
            }
        }
        return result;
    }

    public PriorityCalculator getPriorityCalculator() { return priorityCalculator; }
    public TeamMatcher getTeamMatcher() { return teamMatcher; }
    public FileManager getFileManager() { return fileManager; }

    // saving
    public synchronized void saveIncidents() throws FileOperationException {
        fileManager.saveAll(fileManager.getIncidentFile(), FileManager.INCIDENT_HEADER, getAllIncidents());
    }

    public synchronized void saveTeams() throws FileOperationException {
        fileManager.saveAll(fileManager.getTeamFile(), FileManager.TEAM_HEADER, getAllTeams());
    }

    public synchronized void saveAll() throws FileOperationException {
        saveTeams();
        saveIncidents();
    }
}
