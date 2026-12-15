// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.service;

import wildliferescue.exception.InvalidAnimalTypeException;
import wildliferescue.exception.InvalidCsvDataException;
import wildliferescue.exception.InvalidPriorityException;
import wildliferescue.exception.MissingLocationException;
import wildliferescue.model.AnimalCategory;
import wildliferescue.model.PriorityLevel;

import java.util.ArrayList;
import java.util.List;

// Input parsing and validation helpers
public final class Validator {

    private Validator() {
    }

    public static AnimalCategory parseAnimalCategory(String text) throws InvalidAnimalTypeException {
        if (text != null) {
            for (AnimalCategory c : AnimalCategory.values()) {
                if (c.name().equalsIgnoreCase(text.trim())) {
                    return c;
                }
            }
        }
        throw new InvalidAnimalTypeException("Invalid animal type '" + text
                + "'. Allowed: BIRD, REPTILE, MAMMAL");
    }

    public static PriorityLevel parsePriorityLevel(String text) throws InvalidPriorityException {
        try {
            return PriorityLevel.valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new InvalidPriorityException("Invalid priority level '" + text + "'");
        }
    }

    // Text -> enum value
    public static <E extends Enum<E>> E parseEnum(Class<E> type, String text, String field)
            throws InvalidCsvDataException {
        try {
            return Enum.valueOf(type, text.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new InvalidCsvDataException("Invalid value '" + text + "' for " + field);
        }
    }

    public static int parseInt(String text, String field) throws InvalidCsvDataException {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException | NullPointerException e) {
            throw new InvalidCsvDataException("'" + text + "' is not a number for " + field);
        }
    }

    public static boolean parseYesNo(String text, String field) throws InvalidCsvDataException {
        String t = (text == null) ? "" : text.trim().toUpperCase();
        if (t.equals("YES") || t.equals("Y")) {
            return true;
        }
        if (t.equals("NO") || t.equals("N")) {
            return false;
        }
        throw new InvalidCsvDataException("'" + text + "' must be YES or NO for " + field);
    }

    // Location must not be empty
    public static String requireLocation(String text) throws MissingLocationException {
        if (text == null || text.isBlank()) {
            throw new MissingLocationException("Location is required. Please give an approximate location.");
        }
        return text.trim();
    }

    // "a;b;c" -> list
    public static List<String> splitList(String text) {
        List<String> result = new ArrayList<>();
        if (text == null) {
            return result;
        }
        for (String part : text.split(";")) {
            if (!part.isBlank()) {
                result.add(part.trim());
            }
        }
        return result;
    }

    // No commas or semicolons (CSV safe)
    public static boolean isSafeText(String text) {
        return text != null && !text.contains(",") && !text.contains(";");
    }

    public static boolean isValidPhone(String phone) {
        return phone != null && phone.matches("\\+?[0-9]{9,12}");
    }

    public static boolean isValidEmail(String email) {
        return email == null || email.isEmpty() || email.matches("[\\w.+-]+@[\\w-]+\\.[\\w.]+");
    }
}
