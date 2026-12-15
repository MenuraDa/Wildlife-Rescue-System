// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.model;

// Abstract parent of Reporter and RescueCoordinator
public abstract class Person {
    private String name;
    private String phone;

    protected Person(String name, String phone) {
        this.name = name;
        this.phone = phone;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public abstract String getRole();

    @Override
    public String toString() {
        return getRole() + ": " + name + " (" + phone + ")";
    }
}
