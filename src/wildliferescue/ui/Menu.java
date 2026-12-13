package wildliferescue.ui;

import wildliferescue.exception.InvalidAnimalTypeException;
import wildliferescue.exception.MissingLocationException;
import wildliferescue.exception.RescueSystemException;
import wildliferescue.model.AnimalCategory;
import wildliferescue.model.Condition;
import wildliferescue.model.LocationRisk;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.service.IncidentManager;
import wildliferescue.service.Validator;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

// Abstract parent of the three menus
public abstract class Menu {
    protected final IncidentManager manager;
    protected final InputHelper input;

    protected Menu(IncidentManager manager, InputHelper input) {
        this.manager = manager;
        this.input = input;
    }

    protected abstract String getTitle();

    protected abstract String[] getOptions();

    protected abstract boolean handleChoice(int choice);

    public void run() {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("==================================================");
            System.out.println("  " + getTitle());
            System.out.println("==================================================");
            String[] options = getOptions();
            for (int i = 0; i < options.length; i++) {
                System.out.printf("  %2d. %s%n", i + 1, options[i]);
            }
            System.out.println("   0. Back / Log out");
            int choice = input.readInt("Select an option: ", 0, options.length);
            if (choice == 0) {
                running = false;
            } else {
                running = handleChoice(choice);
            }
        }
    }

    // Report Incident (shared)
    protected RescueIncident reportIncident(Reporter reporter) {
        System.out.println("\n--- Report a wildlife incident ---");
        AnimalCategory category = readAnimalCategory();
        String species = input.readText("Species / description (optional, e.g. Pigeon): ", false);
        Condition condition = input.readEnum("Condition of the animal:", Condition.values());
        String location = readLocation();
        LocationRisk risk = input.readEnum("Type of location (environmental risk):", LocationRisk.values());
        int count = input.readInt("Number of animals involved (1-100): ", 1, 100);
        boolean danger = input.readYesNo("Is the animal in immediate danger?");
        Set<String> known = knownEquipment();
        if (!known.isEmpty()) {
            System.out.println("Equipment our teams have: " + known);
        }
        List<String> needs = input.readList(
                "Special requirements, separated by '/' (Enter for none): ");

        try {
            RescueIncident incident = manager.reportIncident(category, species, condition, location,
                    risk, count, danger, needs, reporter);
            System.out.println("\n  Incident reported successfully.");
            System.out.println("  Your incident ID : " + incident.getIncidentId());
            System.out.println("  Priority         : " + incident.getPriorityLevel()
                    + " (score " + incident.getPriorityScore() + "/100)");
            System.out.println("  Handling advice  : " + incident.getAnimal().getHandlingAdvice());
            return incident;
        } catch (RescueSystemException e) {
            System.out.println("  ! Could not report the incident: " + e.getMessage());
            return null;
        }
    }

    protected AnimalCategory readAnimalCategory() {
        while (true) {
            String text = input.readLine("Animal type (Bird / Reptile / Mammal): ");
            try {
                return Validator.parseAnimalCategory(text);
            } catch (InvalidAnimalTypeException e) {
                System.out.println("  ! " + e.getMessage());
            }
        }
    }

    protected String readLocation() {
        while (true) {
            String text = input.readText("Approximate location (e.g. Galle Road near Wellawatte bridge): ", false);
            try {
                return Validator.requireLocation(text);
            } catch (MissingLocationException e) {
                System.out.println("  ! " + e.getMessage());
            }
        }
    }

    private Set<String> knownEquipment() {
        Set<String> names = new TreeSet<>();
        for (RescueTeam t : manager.getAllTeams()) {
            t.getEquipmentList().forEach(e -> names.add(e.getName()));
        }
        return names;
    }

    // View Incident (shared)
    protected void viewIncident() {
        String id = input.readLine("Enter incident ID (e.g. INC-0001): ");
        try {
            System.out.println();
            System.out.println(manager.findIncident(id).toDetails());
        } catch (RescueSystemException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }

    protected void printIncidentTable(List<RescueIncident> list) {
        System.out.println(String.format("%-9s %-9s %-3s %-8s %-10s %-24s %-19s %s",
                "ID", "PRIORITY", "SC", "ANIMAL", "CONDITION", "LOCATION", "STATUS", "TEAM"));
        System.out.println("-".repeat(98));
        if (list.isEmpty()) {
            System.out.println("  (no incidents)");
        }
        for (RescueIncident i : list) {
            System.out.println(i.toSummary());
        }
    }
}
