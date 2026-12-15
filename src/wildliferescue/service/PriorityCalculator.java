// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.service;

import wildliferescue.exception.InvalidPriorityException;
import wildliferescue.model.PriorityLevel;
import wildliferescue.model.RescueIncident;

// Calculates priority score (0-100) and level
public class PriorityCalculator {
    public static final int DANGER_POINTS = 30;
    public static final int POINTS_PER_ANIMAL = 4;
    public static final int MAX_ANIMAL_POINTS = 20;

    public int calculateScore(RescueIncident incident) {
        int score = incident.getCondition().getPoints();
        if (incident.isImmediateDanger()) {
            score += DANGER_POINTS;
        }
        score += Math.min(incident.getNumberOfAnimals() * POINTS_PER_ANIMAL, MAX_ANIMAL_POINTS);
        score += incident.getLocationRisk().getPoints();
        return Math.min(score, 100);
    }

    public PriorityLevel classify(int score) {
        if (score >= 70) {
            return PriorityLevel.CRITICAL;
        } else if (score >= 50) {
            return PriorityLevel.HIGH;
        } else if (score >= 30) {
            return PriorityLevel.MEDIUM;
        }
        return PriorityLevel.LOW;
    }

    // Sets score and level on the incident
    public PriorityLevel assess(RescueIncident incident) throws InvalidPriorityException {
        int score = calculateScore(incident);
        PriorityLevel level = classify(score);
        incident.setPriority(score, level);
        return level;
    }
}
