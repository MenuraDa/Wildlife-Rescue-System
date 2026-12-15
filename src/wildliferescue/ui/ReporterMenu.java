// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.ui;

import wildliferescue.model.Reporter;
import wildliferescue.service.IncidentManager;

// Reporter menu
public class ReporterMenu extends Menu {
    private Reporter reporter;

    public ReporterMenu(IncidentManager manager, InputHelper input) {
        super(manager, input);
    }

    @Override
    protected String getTitle() {
        return "REPORTER MENU" + (reporter == null ? "" : "  -  " + reporter.getName());
    }

    @Override
    protected String[] getOptions() {
        return new String[] {"Report an incident", "View an incident I reported"};
    }

    @Override
    protected boolean handleChoice(int choice) {
        switch (choice) {
            case 1:
                if (reporter == null) {
                    System.out.println("\n--- Your contact details ---");
                    String name = input.readText("Your name: ", true);
                    String phone = input.readPhone("Phone number: ");
                    String email = input.readEmail("Email (optional): ");
                    reporter = new Reporter(name, phone, email);
                }
                reportIncident(reporter);
                break;
            case 2:
                viewIncident();
                break;
            default:
                break;
        }
        input.pause();
        return true;
    }
}
