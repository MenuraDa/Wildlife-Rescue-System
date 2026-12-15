// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.model;

// Animal condition and its priority points
public enum Condition {
    INJURED(30),
    TRAPPED(25),
    ABANDONED(15),
    DISPLACED(10);

    private final int points;

    Condition(int points) {
        this.points = points;
    }

    public int getPoints() {
        return points;
    }
}
