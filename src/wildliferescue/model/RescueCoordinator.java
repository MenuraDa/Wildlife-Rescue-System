// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.model;

// Staff member who assigns teams
public class RescueCoordinator extends Person {
    private final String staffId;

    public RescueCoordinator(String staffId, String name, String phone) {
        super(name, phone);
        this.staffId = staffId;
    }

    public String getStaffId() {
        return staffId;
    }

    @Override
    public String getRole() {
        return "Rescue Coordinator";
    }
}
