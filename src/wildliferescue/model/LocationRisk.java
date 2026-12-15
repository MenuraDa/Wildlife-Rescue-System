// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.model;

// Location risk and its priority points
public enum LocationRisk {
    ROAD_OR_TRAFFIC(20, "Traffic control"),
    WATER(18, "Water rescue"),
    HEIGHT(15, "Rope access"),
    INSIDE_BUILDING(8, null),
    OPEN_AREA(3, null);

    private final int points;
    private final String requiredSkill;  // null = none

    LocationRisk(int points, String requiredSkill) {
        this.points = points;
        this.requiredSkill = requiredSkill;
    }

    public int getPoints() {
        return points;
    }

    public String getRequiredSkill() {
        return requiredSkill;
    }
}
