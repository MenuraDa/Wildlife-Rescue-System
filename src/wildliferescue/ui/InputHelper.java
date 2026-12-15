// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.ui;

import wildliferescue.service.Validator;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

// Reads and validates keyboard input
public class InputHelper {
    private final Scanner scanner;

    public InputHelper(Scanner scanner) {
        this.scanner = scanner;
    }

    public String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            return "";
        }
        return scanner.nextLine().trim();
    }

    // Reads CSV-safe text
    public String readText(String prompt, boolean required) {
        while (true) {
            String text = readLine(prompt);
            if (required && text.isEmpty()) {
                System.out.println("  ! This field is required.");
            } else if (!Validator.isSafeText(text)) {
                System.out.println("  ! Please do not use commas (,) or semicolons (;).");
            } else {
                return text;
            }
        }
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt);
            try {
                int value = Integer.parseInt(text);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("  ! Enter a number from " + min + " to " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  ! '" + text + "' is not a whole number.");
            }
        }
    }

    public boolean readYesNo(String prompt) {
        while (true) {
            String text = readLine(prompt + " (Y/N): ").toUpperCase();
            if (text.equals("Y") || text.equals("YES")) {
                return true;
            }
            if (text.equals("N") || text.equals("NO")) {
                return false;
            }
            System.out.println("  ! Please type Y or N.");
        }
    }

    // Numbered choice from enum values
    public <E extends Enum<E>> E readEnum(String title, E[] values) {
        System.out.println(title);
        for (int i = 0; i < values.length; i++) {
            System.out.printf("   %d. %s%n", i + 1, values[i]);
        }
        return values[readInt("  Choose 1-" + values.length + ": ", 1, values.length) - 1];
    }

    public String readPhone(String prompt) {
        while (true) {
            String phone = readLine(prompt).replace(" ", "");
            if (Validator.isValidPhone(phone)) {
                return phone;
            }
            System.out.println("  ! Phone must have 9-12 digits (an optional + at the start).");
        }
    }

    public String readEmail(String prompt) {
        while (true) {
            String email = readLine(prompt);
            if (Validator.isValidEmail(email) && Validator.isSafeText(email)) {
                return email;
            }
            System.out.println("  ! That email address is not valid (leave empty to skip).");
        }
    }

    // Numbered multi-choice; Enter skips
    public List<String> readChoices(String title, List<String> options) {
        List<String> chosen = new ArrayList<>();
        if (options.isEmpty()) {
            return chosen;
        }
        System.out.println(title);
        for (int i = 0; i < options.size(); i++) {
            System.out.printf("   %d. %s%n", i + 1, options.get(i));
        }
        while (true) {
            String text = readLine("  Numbers separated by '/' (e.g. 1/3), or Enter to skip: ");
            if (text.isEmpty()) {
                return chosen;
            }
            chosen.clear();
            boolean ok = true;
            for (String part : text.split("/")) {
                try {
                    int n = Integer.parseInt(part.trim());
                    if (n < 1 || n > options.size()) {
                        ok = false;
                        break;
                    }
                    if (!chosen.contains(options.get(n - 1))) {
                        chosen.add(options.get(n - 1));
                    }
                } catch (NumberFormatException e) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                return chosen;
            }
            System.out.println("  ! Enter numbers from 1 to " + options.size() + ", separated by '/'.");
        }
    }

    // Items separated by '/'
    public List<String> readList(String prompt) {
        while (true) {
            String text = readLine(prompt);
            List<String> items = new ArrayList<>();
            boolean ok = true;
            for (String part : text.split("/")) {
                if (part.isBlank()) {
                    continue;
                }
                if (!Validator.isSafeText(part)) {
                    ok = false;
                    break;
                }
                items.add(part.trim());
            }
            if (ok) {
                return items;
            }
            System.out.println("  ! Separate items with '/', and do not use commas or semicolons.");
        }
    }

    public void pause() {
        readLine("\nPress Enter to continue...");
    }
}
