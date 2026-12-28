import java.util.Scanner;

/**
 * Bus Buddy: Route and Timetable Planner
 * MODULE 3: Arrays and Strings
 *
 * Arrays   : 1D arrays (stop list, gaps), 2D arrays (stops of every route), searching, sorting,
 *            inserting and deleting by shifting elements
 * Strings  : trim, equalsIgnoreCase, compareToIgnoreCase, contains, charAt, substring, split,
 *            toUpperCase, toLowerCase, String.format, String.join, StringBuilder
 */
public class BusBuddyModule3 {

    // ------------------------------------------------------------------ data stored in arrays

    static final String[] ROUTE_ID = {"101", "202", "303"};
    static final String[][] ROUTE_STOPS = {                          // 2D array: one row per route
            {"Bachupally", "Miyapur", "KPHB", "Kukatpally", "Ameerpet"},
            {"Miyapur", "Ameerpet", "Secunderabad"},
            {"Gandimaisamma", "Bachupally", "JNTU", "Kukatpally"}};
    static final int[][] GAPS = {{10, 12, 8, 15}, {20, 25}, {12, 10, 8}};   // minutes between stops
    static final int[] FIRST = {360, 375, 390};                      // first bus (minutes from midnight)
    static final int[] LAST = {1260, 1260, 1200};                    // last bus
    static final int[] EVERY = {30, 45, 40};                         // gap between buses

    static final int MAX_STOPS = 50;
    static String[] stops = new String[MAX_STOPS];                   // list of all distinct stops
    static int stopCount = 0;

    // ------------------------------------------------------------------ small helpers

    static int offset(int r, int i) {                                // minutes from first stop to stop i
        int sum = 0;
        for (int k = 0; k < i; k++) sum += GAPS[r][k];
        return sum;
    }

    static int departureCount(int r) {
        return (LAST[r] - FIRST[r]) / EVERY[r] + 1;
    }

    static String fmt(int minutes) {
        return String.format("%02d:%02d", (minutes / 60) % 24, minutes % 60);
    }

    /** Reads "HH:mm" with String methods. */
    static int parseTime(String s) {
        s = s.trim();
        int colon = s.indexOf(':');
        if (colon <= 0 || colon == s.length() - 1) throw new NumberFormatException("bad time");
        int h = Integer.parseInt(s.substring(0, colon).trim());
        int m = Integer.parseInt(s.substring(colon + 1).trim());
        if (h < 0 || h > 23 || m < 0 || m > 59) throw new NumberFormatException("bad time");
        return h * 60 + m;
    }

    static int findRoute(String id) {
        for (int r = 0; r < ROUTE_ID.length; r++) {
            if (ROUTE_ID[r].equalsIgnoreCase(id.trim())) return r;
        }
        return -1;
    }

    // ------------------------------------------------------------------ array: build, search, sort

    /** Linear search in the stops array (ignores upper/lower case). */
    static int indexOfStop(String name) {
        for (int i = 0; i < stopCount; i++) {
            if (stops[i].equalsIgnoreCase(name)) return i;
        }
        return -1;
    }

    /** Collects the distinct stops of all routes into the 'stops' array, then sorts them. */
    static void loadStops() {
        for (int r = 0; r < ROUTE_STOPS.length; r++) {
            for (int i = 0; i < ROUTE_STOPS[r].length; i++) {
                if (indexOfStop(ROUTE_STOPS[r][i]) < 0) stops[stopCount++] = ROUTE_STOPS[r][i];
            }
        }
        insertionSort();
    }

    /** Insertion sort: A to Z, ignoring case. */
    static void insertionSort() {
        for (int i = 1; i < stopCount; i++) {
            String key = stops[i];
            int j = i - 1;
            while (j >= 0 && stops[j].compareToIgnoreCase(key) > 0) {
                stops[j + 1] = stops[j];
                j--;
            }
            stops[j + 1] = key;
        }
    }

    static void showStops() {
        System.out.println("\nAvailable stops (" + stopCount + "):");
        for (int i = 0; i < stopCount; i++) System.out.println("  " + (i + 1) + ". " + stops[i]);
    }

    // ------------------------------------------------------------------ strings: search and clean

    static int searchStops(String keyword) {
        String k = keyword.trim().toLowerCase();
        int found = 0;
        if (k.length() == 0) return 0;
        for (int i = 0; i < stopCount; i++) {
            if (stops[i].toLowerCase().contains(k)) {
                System.out.println("  - " + stops[i]);
                found++;
            }
        }
        return found;
    }

    /** Checks that a stop name has only letters and spaces, then writes it as "Capitalised Words". */
    static String cleanName(String raw) {
        String name = raw.trim();
        if (name.length() == 0) return null;
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (!Character.isLetter(c) && c != ' ') return null;
        }
        String[] words = name.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            if (i > 0) sb.append(' ');
            sb.append(words[i].substring(0, 1).toUpperCase()).append(words[i].substring(1).toLowerCase());
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ array: insert and delete

    static void addStop(String raw) {
        String name = cleanName(raw);
        if (name == null) {
            System.out.println("Invalid name. Use letters and spaces only.");
            return;
        }
        if (indexOfStop(name) >= 0) {
            System.out.println("'" + name + "' already exists.");
            return;
        }
        if (stopCount == MAX_STOPS) {
            System.out.println("The stop list is full.");
            return;
        }
        int pos = 0;                                                  // find where the name belongs (sorted order)
        while (pos < stopCount && stops[pos].compareToIgnoreCase(name) < 0) pos++;
        for (int i = stopCount; i > pos; i--) stops[i] = stops[i - 1];   // shift right to make space
        stops[pos] = name;
        stopCount++;
        System.out.println("Added '" + name + "' at position " + (pos + 1) + ".");
    }

    static void removeStop(String raw) {
        int idx = indexOfStop(raw.trim());
        if (idx < 0) {
            System.out.println("Stop not found.");
            return;
        }
        String removed = stops[idx];
        for (int i = idx; i < stopCount - 1; i++) stops[i] = stops[i + 1];   // shift left to close the gap
        stops[--stopCount] = null;
        System.out.println("Removed '" + removed + "'.");
    }

    // ------------------------------------------------------------------ timetable (2D arrays + strings)

    static void showTimetable(String idInput) {
        int r = findRoute(idInput);
        if (r < 0) {
            System.out.println("No such route.");
            return;
        }
        System.out.println("\nRoute " + ROUTE_ID[r] + ": " + String.join(" -> ", ROUTE_STOPS[r]));
        StringBuilder header = new StringBuilder();
        for (String s : ROUTE_STOPS[r]) header.append(String.format("%-15s", s));
        System.out.println(header);
        for (int k = 0; k < departureCount(r); k++) {
            StringBuilder row = new StringBuilder();
            for (int i = 0; i < ROUTE_STOPS[r].length; i++) {
                row.append(String.format("%-15s", fmt(FIRST[r] + k * EVERY[r] + offset(r, i))));
            }
            System.out.println(row);
        }
    }

    static void showNextBuses(String stopName, int time) {
        System.out.println("\nNext buses from " + stopName + " after " + fmt(time) + ":");
        boolean any = false;
        for (int r = 0; r < ROUTE_STOPS.length; r++) {
            int len = ROUTE_STOPS[r].length;
            for (int i = 0; i < len - 1; i++) {
                if (!ROUTE_STOPS[r][i].equalsIgnoreCase(stopName)) continue;
                any = true;
                int diff = time - offset(r, i) - FIRST[r];
                int k = diff <= 0 ? 0 : (diff + EVERY[r] - 1) / EVERY[r];   // first bus not before 'time'
                StringBuilder sb = new StringBuilder();
                for (int n = 0; n < 3 && k < departureCount(r); n++, k++) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(fmt(FIRST[r] + k * EVERY[r] + offset(r, i)));
                }
                System.out.println("  Route " + ROUTE_ID[r] + " (towards " + ROUTE_STOPS[r][len - 1] + "): "
                        + (sb.length() == 0 ? "no more buses today" : sb.toString()));
            }
        }
        if (!any) System.out.println("  No buses leave from this stop.");
    }

    // ------------------------------------------------------------------ strings + arrays together

    /** Turns the route into one String, splits it back into an array, and reverses the array. */
    static void reverseRoute(String idInput) {
        int r = findRoute(idInput);
        if (r < 0) {
            System.out.println("No such route.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ROUTE_STOPS[r].length; i++) {
            if (i > 0) sb.append(" -> ");
            sb.append(ROUTE_STOPS[r][i]);
        }
        String text = sb.toString();
        String[] parts = text.split(" -> ");
        for (int i = 0, j = parts.length - 1; i < j; i++, j--) {
            String temp = parts[i];
            parts[i] = parts[j];
            parts[j] = temp;
        }
        System.out.println("Route " + ROUTE_ID[r] + "       : " + text + "  (" + text.length() + " characters)");
        System.out.println("Return route    : " + String.join(" -> ", parts));
    }

    // ------------------------------------------------------------------ main menu

    static String ask(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.hasNextLine() ? sc.nextLine() : "";
    }

    static String routeList() {
        return String.join(", ", ROUTE_ID);
    }

    public static void main(String[] args) {
        loadStops();
        Scanner sc = new Scanner(System.in);
        System.out.println("=== Bus Buddy - Module 3: Arrays and Strings ===");

        while (true) {
            System.out.println("\n1. View all stops (sorted array)");
            System.out.println("2. Search stops by keyword (strings)");
            System.out.println("3. View route timetable (2D arrays)");
            System.out.println("4. Next buses from a stop");
            System.out.println("5. Add a new stop (array insertion)");
            System.out.println("6. Remove a stop (array deletion)");
            System.out.println("7. Show a route and its return route (string split)");
            System.out.println("0. Exit");
            if (!sc.hasNextLine()) return;
            String choice = ask(sc, "Choose an option: ").trim();

            try {
                switch (choice) {
                    case "1":
                        showStops();
                        break;
                    case "2":
                        System.out.println("Matching stops:");
                        if (searchStops(ask(sc, "Enter part of a stop name: ")) == 0) System.out.println("  (none)");
                        break;
                    case "3":
                        System.out.println("Routes: " + routeList());
                        showTimetable(ask(sc, "Enter route id: "));
                        break;
                    case "4": {
                        int idx = indexOfStop(ask(sc, "Stop name: ").trim());
                        if (idx < 0) { System.out.println("Unknown stop."); break; }
                        showNextBuses(stops[idx], parseTime(ask(sc, "Time (HH:mm): ")));
                        break;
                    }
                    case "5":
                        addStop(ask(sc, "New stop name: "));
                        break;
                    case "6":
                        removeStop(ask(sc, "Stop to remove: "));
                        break;
                    case "7":
                        System.out.println("Routes: " + routeList());
                        reverseRoute(ask(sc, "Enter route id: "));
                        break;
                    case "0":
                        System.out.println("Thank you for using Bus Buddy!");
                        return;
                    default:
                        System.out.println("Please choose a number from the menu.");
                }
            } catch (RuntimeException e) {
                System.out.println("Invalid input. Please use the format HH:mm, for example 08:30.");
            }
        }
    }
}
