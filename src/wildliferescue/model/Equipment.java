// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.model;

// Rescue equipment item
public class Equipment {
    private final String name;

    public Equipment(String name) {
        this.name = name.trim();
    }

    public String getName() {
        return name;
    }

    // Name match, ignoring case
    public boolean matches(String equipmentName) {
        return name.equalsIgnoreCase(equipmentName.trim());
    }

    @Override
    public String toString() {
        return name;
    }
}
