// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.model;

// Person who reports an incident
public class Reporter extends Person {
    private String email;

    public Reporter(String name, String phone, String email) {
        super(name, phone);
        this.email = (email == null) ? "" : email.trim();
    }

    public String getEmail() {
        return email;
    }

    @Override
    public String getRole() {
        return "Reporter";
    }
}
