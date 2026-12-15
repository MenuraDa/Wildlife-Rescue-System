// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.service;

import wildliferescue.exception.FileOperationException;
import wildliferescue.exception.InvalidAnimalTypeException;
import wildliferescue.exception.InvalidCsvDataException;
import wildliferescue.exception.InvalidPriorityException;
import wildliferescue.exception.InvalidTeamException;
import wildliferescue.exception.MissingLocationException;
import wildliferescue.model.AnimalCategory;
import wildliferescue.model.Condition;
import wildliferescue.model.CsvConvertible;
import wildliferescue.model.Equipment;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.LocationRisk;
import wildliferescue.model.PriorityLevel;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.TeamStatus;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Handles all file reading and writing
public class FileManager {
    public static final String TEAM_HEADER =
            "teamId,teamName,members,animalCategories,skills,equipment,status,maxIncidents";
    public static final String INCIDENT_HEADER =
            "incidentId,animalType,species,condition,location,locationRisk,numberOfAnimals,immediateDanger,"
            + "specialRequirements,reporterName,reporterPhone,reporterEmail,priorityScore,priorityLevel,"
            + "status,assignedTeamId,assignedBy,reportedAt";
    public static final String INCOMING_HEADER =
            "animalType,species,condition,location,locationRisk,numberOfAnimals,immediateDanger,"
            + "specialRequirements,reporterName,reporterPhone,reporterEmail";

    private final Path dataFolder;
    private final Path reportFolder;

    public FileManager(String dataFolder, String reportFolder) {
        this.dataFolder = Paths.get(dataFolder);
        this.reportFolder = Paths.get(reportFolder);
    }

    public Path getTeamFile() { return dataFolder.resolve("teams.csv"); }
    public Path getIncidentFile() { return dataFolder.resolve("incidents.csv"); }
    public Path getIncomingFile() { return dataFolder.resolve("incoming_reports.csv"); }
    public Path getLogFile() { return dataFolder.resolve("activity_log.txt"); }

    // Reading

    // Reads CSV lines, skipping the header
    public List<String> readDataLines(Path file) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        if (!Files.exists(file)) {
            return lines;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file.toFile()))) {
            String line;
            boolean header = true;
            while ((line = reader.readLine()) != null) {
                if (header) {
                    header = false;
                    continue;
                }
                if (!line.isBlank()) {
                    lines.add(line);
                }
            }
        } catch (IOException e) {
            throw new FileOperationException("Could not read " + file + ": " + e.getMessage(), e);
        }
        return lines;
    }

    // CSV line -> RescueTeam
    public RescueTeam parseTeam(String line) throws InvalidCsvDataException, InvalidTeamException {
        String[] f = line.split(",", -1);
        if (f.length != 8) {
            throw new InvalidCsvDataException("Team line needs 8 fields but has " + f.length + ": " + line);
        }
        String teamId = f[0].trim();
        if (teamId.isEmpty() || f[1].isBlank()) {
            throw new InvalidTeamException("Team ID and name are required: " + line);
        }
        int max = Validator.parseInt(f[7], "maxIncidents");
        if (max < 1) {
            throw new InvalidTeamException("Team " + teamId + " must handle at least 1 incident");
        }
        RescueTeam team = new RescueTeam(teamId, f[1].trim(), max);
        for (String m : Validator.splitList(f[2])) {
            team.addMember(m);
        }
        for (String c : Validator.splitList(f[3])) {
            try {
                team.addAnimalCategory(Validator.parseAnimalCategory(c));
            } catch (InvalidAnimalTypeException e) {
                throw new InvalidTeamException("Team " + teamId + ": " + e.getMessage());
            }
        }
        if (team.getAnimalCategories().isEmpty()) {
            throw new InvalidTeamException("Team " + teamId + " has no animal categories");
        }
        for (String s : Validator.splitList(f[4])) {
            team.addSkill(s);
        }
        for (String e : Validator.splitList(f[5])) {
            team.addEquipment(new Equipment(e));
        }
        team.setStatus(Validator.parseEnum(TeamStatus.class, f[6], "team status"));
        return team;
    }

    // CSV line -> RescueIncident
    public RescueIncident parseIncident(String line, Map<String, RescueTeam> teamsById)
            throws InvalidCsvDataException, InvalidAnimalTypeException, MissingLocationException,
                   InvalidPriorityException, InvalidTeamException {
        String[] f = line.split(",", -1);
        if (f.length != 18) {
            throw new InvalidCsvDataException("Incident line needs 18 fields but has " + f.length + ": " + line);
        }
        String id = f[0].trim();
        if (id.isEmpty()) {
            throw new InvalidCsvDataException("Incident ID is missing: " + line);
        }
        AnimalCategory category = Validator.parseAnimalCategory(f[1]);
        Condition condition = Validator.parseEnum(Condition.class, f[3], "condition");
        LocationRisk risk = Validator.parseEnum(LocationRisk.class, f[5], "location risk");
        int count = Validator.parseInt(f[6], "numberOfAnimals");
        if (count < 1) {
            throw new InvalidCsvDataException("Number of animals must be at least 1 in " + id);
        }
        boolean danger = Validator.parseYesNo(f[7], "immediateDanger");
        Reporter reporter = new Reporter(f[9].trim(), f[10].trim(), f[11].trim());
        LocalDateTime time;
        try {
            time = LocalDateTime.parse(f[17].trim(), RescueIncident.TIME_FORMAT);
        } catch (DateTimeParseException e) {
            throw new InvalidCsvDataException("Invalid date '" + f[17] + "' in " + id);
        }

        RescueIncident incident = new RescueIncident(id, category, f[2], condition, f[4], risk,
                count, danger, Validator.splitList(f[8]), reporter, time);

        // saved level must match the score
        int score = Validator.parseInt(f[12], "priorityScore");
        PriorityLevel level = Validator.parsePriorityLevel(f[13]);
        if (new PriorityCalculator().classify(score) != level) {
            throw new InvalidPriorityException("Incident " + id + ": score " + score
                    + " does not match level " + level);
        }
        incident.setPriority(score, level);

        IncidentStatus status = Validator.parseEnum(IncidentStatus.class, f[14], "status");
        RescueTeam team = null;
        String teamId = f[15].trim();
        if (!teamId.isEmpty()) {
            team = teamsById.get(teamId);
            if (team == null) {
                throw new InvalidTeamException("Incident " + id + " refers to unknown team " + teamId);
            }
        }
        if (team == null && status != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new InvalidCsvDataException("Incident " + id + " is " + status + " but has no team");
        }
        incident.restoreState(status, team, f[16].trim());
        return incident;
    }

    // Writing

    // Saves teams or incidents
    public void saveAll(Path file, String header, List<? extends CsvConvertible> items)
            throws FileOperationException {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            try (PrintWriter out = new PrintWriter(new BufferedWriter(new FileWriter(temp.toFile())))) {
                out.println(header);
                for (CsvConvertible item : items) {
                    out.println(item.toCsv());
                }
            }
            // write temp file, then replace
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new FileOperationException("Could not save " + file + ": " + e.getMessage(), e);
        }
    }

    // Adds a line to the activity log
    public synchronized void log(String message) {
        try {
            Files.createDirectories(getLogFile().getParent());
            try (PrintWriter out = new PrintWriter(new FileWriter(getLogFile().toFile(), true))) {
                out.println(LocalDateTime.now().format(RescueIncident.TIME_FORMAT) + " | " + message);
            }
        } catch (IOException e) {
            System.out.println("  (warning) could not write to the log file: " + e.getMessage());
        }
    }

    // Renames the file so it is not imported twice
    public void archiveIncomingFile() throws FileOperationException {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        try {
            Files.move(getIncomingFile(), dataFolder.resolve("processed_reports_" + stamp + ".csv"));
        } catch (IOException e) {
            throw new FileOperationException("Could not archive the incoming file: " + e.getMessage(), e);
        }
    }

    // Writes the rescue report
    public Path writeReport(List<RescueIncident> incidents) throws FileOperationException {
        List<RescueIncident> completed = new ArrayList<>();
        List<RescueIncident> open = new ArrayList<>();
        List<RescueIncident> pending = new ArrayList<>();
        for (RescueIncident i : incidents) {
            if (i.getStatus() == IncidentStatus.COMPLETED) {
                completed.add(i);
            } else if (i.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                pending.add(i);
            } else {
                open.add(i);
            }
        }
        pending.sort(null);  // Critical first
        LocalDateTime now = LocalDateTime.now();
        Path file = reportFolder.resolve("rescue_report_"
                + now.format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt");
        try {
            Files.createDirectories(reportFolder);
            try (PrintWriter out = new PrintWriter(new BufferedWriter(new FileWriter(file.toFile())))) {
                out.println("URBAN WILDLIFE RESCUE - INCIDENT REPORT");
                out.println("Generated: " + now.format(RescueIncident.TIME_FORMAT));
                out.println("Total incidents: " + incidents.size() + "  | Completed: " + completed.size()
                        + "  | In progress/assigned: " + open.size() + "  | Pending: " + pending.size());
                writeSection(out, "COMPLETED RESCUES", completed);
                writeSection(out, "ASSIGNED / IN PROGRESS", open);
                writeSection(out, "PENDING ASSIGNMENT (highest priority first)", pending);
            }
        } catch (IOException e) {
            throw new FileOperationException("Could not write the report: " + e.getMessage(), e);
        }
        return file;
    }

    private void writeSection(PrintWriter out, String title, List<RescueIncident> list) {
        out.println();
        out.println("== " + title + " (" + list.size() + ") ==");
        out.println(String.format("%-9s %-9s %-3s %-8s %-10s %-24s %-19s %s",
                "ID", "PRIORITY", "SC", "ANIMAL", "CONDITION", "LOCATION", "STATUS", "TEAM"));
        if (list.isEmpty()) {
            out.println("  (none)");
        }
        for (RescueIncident i : list) {
            out.println(i.toSummary());
        }
    }
}
