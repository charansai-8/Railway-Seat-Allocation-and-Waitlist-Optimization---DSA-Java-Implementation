import java.util.*;

/**
 * ============================================================
 *   RAILWAY SEAT ALLOCATION AND WAITLIST OPTIMIZATION SYSTEM
 *   Single-File Java Console Application
 *   DSA Concepts Used: ArrayList, Queue (LinkedList), Stack,
 *                      Linear Search, Bubble Sort
 * ============================================================
 */
public class RailwayReservationSystem {

    // ─────────────────────────────────────────────────────────
    // CONSTANTS
    // ─────────────────────────────────────────────────────────
    static final int SEATS_PER_COACH = 40;
    static final String[] COACH_NAMES = {"S1", "S2", "S3"};
    // Berth pattern repeats: LB, MB, UB, LB, MB, UB, SL, SU (8 per compartment, 5 compartments = 40)
    static final String[] BERTH_PATTERN = {"LB", "MB", "UB", "LB", "MB", "UB", "SL", "SU"};
    static int pnrCounter = 1000;

    // ─────────────────────────────────────────────────────────
    // TICKET CLASS — stores all passenger + seat details
    // ─────────────────────────────────────────────────────────
    static class Ticket {
        int pnr;
        String passengerName;
        int age;
        String gender;
        String coach;
        int seatNumber;       // 0 if on waitlist
        String berthType;     // "" if on waitlist
        String status;        // "CONFIRMED" or "WAITLIST"
        int waitlistPosition; // 0 if confirmed

        // Constructor for CONFIRMED ticket
        Ticket(String name, int age, String gender, String coach, int seatNumber, String berthType) {
            this.pnr           = ++pnrCounter;
            this.passengerName = name;
            this.age           = age;
            this.gender        = gender;
            this.coach         = coach;
            this.seatNumber    = seatNumber;
            this.berthType     = berthType;
            this.status        = "CONFIRMED";
            this.waitlistPosition = 0;
        }

        // Constructor for WAITLIST ticket
        Ticket(String name, int age, String gender, int waitlistPosition) {
            this.pnr              = ++pnrCounter;
            this.passengerName    = name;
            this.age              = age;
            this.gender           = gender;
            this.coach            = "TBD";
            this.seatNumber       = 0;
            this.berthType        = "TBD";
            this.status           = "WAITLIST";
            this.waitlistPosition = waitlistPosition;
        }

        @Override
        public String toString() {
            if (status.equals("CONFIRMED")) {
                return String.format(
                    "PNR: %d | %-20s | Age: %2d | %s | Coach: %s | Seat: %2d | Berth: %-3s | %s",
                    pnr, passengerName, age, gender, coach, seatNumber, berthType, status
                );
            } else {
                return String.format(
                    "PNR: %d | %-20s | Age: %2d | %s | Waitlist Position: %d | %s",
                    pnr, passengerName, age, gender, waitlistPosition, status
                );
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // DATA STRUCTURE 1 — ArrayList
    // Stores confirmed tickets and seat occupancy per coach
    // ─────────────────────────────────────────────────────────
    // seats[coachIndex][seatIndex] = true means occupied
    static boolean[][] seats = new boolean[3][SEATS_PER_COACH];

    // ArrayList of all confirmed tickets
    static ArrayList<Ticket> confirmedTickets = new ArrayList<>();

    // ─────────────────────────────────────────────────────────
    // DATA STRUCTURE 2 — Queue (LinkedList)
    // Implements the waitlist — FIFO order for fairness
    // ─────────────────────────────────────────────────────────
    static Queue<Ticket> waitlistQueue = new LinkedList<>();
    static int waitlistCount = 0;

    // ─────────────────────────────────────────────────────────
    // DATA STRUCTURE 3 — Stack
    // Stores cancelled ticket history — LIFO (last cancelled shown first)
    // ─────────────────────────────────────────────────────────
    static Stack<Ticket> cancellationHistory = new Stack<>();

    // ─────────────────────────────────────────────────────────
    // HELPER — get berth type for a seat number (1-indexed)
    // ─────────────────────────────────────────────────────────
    static String getBerthType(int seatNumber) {
        // seatNumber is 1-based; pattern repeats every 8 seats
        int index = (seatNumber - 1) % 8;
        return BERTH_PATTERN[index];
    }

    // ─────────────────────────────────────────────────────────
    // HELPER — find first available seat across all coaches
    // Returns int[]{coachIndex, seatIndex} or null if full
    // ─────────────────────────────────────────────────────────
    static int[] findFirstAvailableSeat() {
        for (int c = 0; c < 3; c++) {
            for (int s = 0; s < SEATS_PER_COACH; s++) {
                if (!seats[c][s]) {
                    return new int[]{c, s};
                }
            }
        }
        return null; // All seats full
    }

    // ─────────────────────────────────────────────────────────
    // FEATURE 1 — Book Ticket
    // ─────────────────────────────────────────────────────────
    static void bookTicket(Scanner sc) {
        System.out.println("\n╔══════════════════════════════╗");
        System.out.println("║         BOOK TICKET          ║");
        System.out.println("╚══════════════════════════════╝");

        System.out.print("Enter Passenger Name : ");
        String name = sc.nextLine().trim();
        if (name.isEmpty()) { System.out.println("  [!] Name cannot be empty."); return; }

        System.out.print("Enter Age            : ");
        int age;
        try { age = Integer.parseInt(sc.nextLine().trim()); }
        catch (NumberFormatException e) { System.out.println("  [!] Invalid age."); return; }
        if (age <= 0 || age > 120) { System.out.println("  [!] Age must be between 1 and 120."); return; }

        System.out.print("Enter Gender (M/F/O) : ");
        String gender = sc.nextLine().trim().toUpperCase();
        if (!gender.equals("M") && !gender.equals("F") && !gender.equals("O")) {
            System.out.println("  [!] Invalid gender. Use M, F, or O.");
            return;
        }

        // Try to find an available seat
        int[] available = findFirstAvailableSeat();

        if (available != null) {
            // ── ArrayList operation: add confirmed ticket ──
            int coachIdx = available[0];
            int seatIdx  = available[1];
            seats[coachIdx][seatIdx] = true;

            String coachName  = COACH_NAMES[coachIdx];
            int    seatNumber = seatIdx + 1; // 1-based
            String berth      = getBerthType(seatNumber);

            Ticket ticket = new Ticket(name, age, gender, coachName, seatNumber, berth);
            confirmedTickets.add(ticket); // ArrayList add operation

            System.out.println("\n  ✔ ArrayList operation: confirmed ticket stored in ArrayList");
            System.out.println("  ─────────────────────────────────────────────────");
            System.out.println("  BOOKING CONFIRMED!");
            System.out.printf ("  PNR          : %d%n", ticket.pnr);
            System.out.printf ("  Passenger    : %s%n", ticket.passengerName);
            System.out.printf ("  Coach / Seat : %s / %d%n", ticket.coach, ticket.seatNumber);
            System.out.printf ("  Berth Type   : %s%n", ticket.berthType);
            System.out.println("  ─────────────────────────────────────────────────");
        } else {
            // ── Queue operation: add to waitlist ──
            waitlistCount++;
            Ticket ticket = new Ticket(name, age, gender, waitlistCount);
            waitlistQueue.offer(ticket); // Queue enqueue (offer)

            System.out.println("\n  ✔ Queue operation: passenger added to waitlist (enqueue)");
            System.out.println("  ─────────────────────────────────────────────────");
            System.out.println("  ALL SEATS FULL — Added to Waitlist");
            System.out.printf ("  PNR               : %d%n", ticket.pnr);
            System.out.printf ("  Passenger         : %s%n", ticket.passengerName);
            System.out.printf ("  Waitlist Position : %d%n", ticket.waitlistPosition);
            System.out.println("  ─────────────────────────────────────────────────");
        }
    }

    // ─────────────────────────────────────────────────────────
    // FEATURE 2 — Cancel Ticket
    // ─────────────────────────────────────────────────────────
    static void cancelTicket(Scanner sc) {
        System.out.println("\n╔══════════════════════════════╗");
        System.out.println("║        CANCEL TICKET         ║");
        System.out.println("╚══════════════════════════════╝");

        System.out.print("Enter PNR to cancel: ");
        int pnr;
        try { pnr = Integer.parseInt(sc.nextLine().trim()); }
        catch (NumberFormatException e) { System.out.println("  [!] Invalid PNR."); return; }

        // ── Searching Algorithm: Linear Search for PNR in confirmed list ──
        System.out.println("\n  ✔ Searching algorithm executed: Linear Search on confirmed tickets");
        Ticket found = null;
        int foundIndex = -1;
        for (int i = 0; i < confirmedTickets.size(); i++) {
            if (confirmedTickets.get(i).pnr == pnr) {
                found      = confirmedTickets.get(i);
                foundIndex = i;
                break;
            }
        }

        if (found != null) {
            // Free the seat
            int coachIdx = Arrays.asList(COACH_NAMES).indexOf(found.coach);
            int seatIdx  = found.seatNumber - 1;
            seats[coachIdx][seatIdx] = false;

            // ── Stack operation: push cancelled ticket to history ──
            cancellationHistory.push(found); // Stack push
            System.out.println("  ✔ Stack operation: cancelled ticket stored in history stack (push)");

            confirmedTickets.remove(foundIndex); // ArrayList remove

            System.out.println("  ─────────────────────────────────────────────────");
            System.out.printf ("  Ticket PNR %d cancelled for %s%n", found.pnr, found.passengerName);

            // ── Queue operation: promote first waitlist passenger ──
            if (!waitlistQueue.isEmpty()) {
                Ticket promoted = waitlistQueue.poll(); // Queue dequeue (poll)
                System.out.println("\n  ✔ Queue operation: first waitlist passenger dequeued and promoted");

                // Assign the freed seat to promoted passenger
                promoted.coach         = found.coach;
                promoted.seatNumber    = found.seatNumber;
                promoted.berthType     = found.berthType;
                promoted.status        = "CONFIRMED";
                promoted.waitlistPosition = 0;

                seats[coachIdx][seatIdx] = true; // Re-occupy with promoted passenger
                confirmedTickets.add(promoted);  // ArrayList add

                System.out.println("  ✔ ArrayList operation: promoted ticket added to confirmed list");
                System.out.println("\n  ★ WAITLIST PROMOTION:");
                System.out.printf ("    PNR %d — %s promoted from Waitlist!%n",
                                    promoted.pnr, promoted.passengerName);
                System.out.printf ("    Assigned Coach: %s | Seat: %d | Berth: %s%n",
                                    promoted.coach, promoted.seatNumber, promoted.berthType);

                // Re-number remaining waitlist positions
                int pos = 1;
                for (Ticket t : waitlistQueue) {
                    t.waitlistPosition = pos++;
                }
                waitlistCount = waitlistQueue.size();
            } else {
                System.out.println("  (No passengers on waitlist — seat left vacant)");
            }
            System.out.println("  ─────────────────────────────────────────────────");
        } else {
            // Also check waitlist
            System.out.println("  ✔ Searching algorithm executed: Linear Search on waitlist queue");
            Ticket wlFound = null;
            for (Ticket t : waitlistQueue) {
                if (t.pnr == pnr) { wlFound = t; break; }
            }
            if (wlFound != null) {
                waitlistQueue.remove(wlFound);
                cancellationHistory.push(wlFound);
                System.out.println("  ✔ Stack operation: waitlist ticket stored in history stack (push)");
                // Re-number
                int pos = 1;
                for (Ticket t : waitlistQueue) t.waitlistPosition = pos++;
                waitlistCount = waitlistQueue.size();
                System.out.printf("%n  Waitlist ticket PNR %d cancelled for %s%n",
                                  wlFound.pnr, wlFound.passengerName);
            } else {
                System.out.printf("%n  [!] No ticket found with PNR %d%n", pnr);
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // FEATURE 3 — Show Seats (coach-wise availability)
    // ─────────────────────────────────────────────────────────
    static void showSeats() {
        System.out.println("\n╔══════════════════════════════╗");
        System.out.println("║      SEAT AVAILABILITY       ║");
        System.out.println("╚══════════════════════════════╝");
        System.out.println("  Legend:  [ ] = Available   [X] = Occupied\n");

        for (int c = 0; c < 3; c++) {
            System.out.println("  ══ Coach " + COACH_NAMES[c] + " ══");
            int available = 0;
            for (int s = 0; s < SEATS_PER_COACH; s++) {
                String berth = getBerthType(s + 1);
                String mark  = seats[c][s] ? "[X]" : "[ ]";
                System.out.printf("    Seat %2d %-3s %s", s + 1, berth, mark);
                if ((s + 1) % 4 == 0) System.out.println();
                if (!seats[c][s]) available++;
            }
            System.out.printf("%n  Available: %d / %d%n%n", available, SEATS_PER_COACH);
        }

        int totalAvailable = 0;
        for (int c = 0; c < 3; c++)
            for (int s = 0; s < SEATS_PER_COACH; s++)
                if (!seats[c][s]) totalAvailable++;

        System.out.printf("  TOTAL Available: %d / %d | Waitlist: %d passengers%n",
                          totalAvailable, 3 * SEATS_PER_COACH, waitlistQueue.size());
    }

    // ─────────────────────────────────────────────────────────
    // FEATURE 4 — Show Waitlist (Queue contents)
    // ─────────────────────────────────────────────────────────
    static void showWaitlist() {
        System.out.println("\n╔══════════════════════════════╗");
        System.out.println("║        WAITLIST QUEUE        ║");
        System.out.println("╚══════════════════════════════╝");
        System.out.println("  ✔ Queue operation: displaying FIFO waitlist order\n");

        if (waitlistQueue.isEmpty()) {
            System.out.println("  Waitlist is empty.");
        } else {
            System.out.println("  Position | PNR   | Name                 | Age | Gender");
            System.out.println("  ─────────────────────────────────────────────────────");
            for (Ticket t : waitlistQueue) {
                System.out.printf("  %-9d| %-6d| %-21s| %-4d| %s%n",
                    t.waitlistPosition, t.pnr, t.passengerName, t.age, t.gender);
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // FEATURE 5 — Search PNR (Linear Search)
    // DATA STRUCTURE 4: Searching Algorithm — Linear Search
    // ─────────────────────────────────────────────────────────
    static void searchPNR(Scanner sc) {
        System.out.println("\n╔══════════════════════════════╗");
        System.out.println("║         SEARCH BY PNR        ║");
        System.out.println("╚══════════════════════════════╝");

        System.out.print("Enter PNR number: ");
        int pnr;
        try { pnr = Integer.parseInt(sc.nextLine().trim()); }
        catch (NumberFormatException e) { System.out.println("  [!] Invalid PNR."); return; }

        // ── Linear Search on confirmed tickets ──
        System.out.println("\n  ✔ Searching algorithm executed: Linear Search");
        System.out.printf ("  Scanning %d confirmed ticket(s)...%n", confirmedTickets.size());

        boolean found = false;
        for (int i = 0; i < confirmedTickets.size(); i++) {   // O(n) linear scan
            if (confirmedTickets.get(i).pnr == pnr) {
                System.out.println("\n  TICKET FOUND (confirmed):");
                System.out.println("  " + confirmedTickets.get(i));
                found = true;
                break;
            }
        }

        if (!found) {
            // Linear Search on waitlist queue
            System.out.printf("  Scanning %d waitlist ticket(s)...%n", waitlistQueue.size());
            for (Ticket t : waitlistQueue) {
                if (t.pnr == pnr) {
                    System.out.println("\n  TICKET FOUND (waitlist):");
                    System.out.println("  " + t);
                    found = true;
                    break;
                }
            }
        }

        if (!found) {
            // Check cancellation stack (non-destructive iterate)
            System.out.println("  Scanning cancellation history...");
            for (Ticket t : cancellationHistory) {
                if (t.pnr == pnr) {
                    System.out.println("\n  TICKET FOUND (cancelled / in history stack):");
                    System.out.println("  " + t);
                    found = true;
                    break;
                }
            }
        }

        if (!found) {
            System.out.printf("%n  [!] No ticket found with PNR %d%n", pnr);
        }
    }

    // ─────────────────────────────────────────────────────────
    // FEATURE 6 — Sort Tickets
    // DATA STRUCTURE 5: Sorting Algorithm — Bubble Sort
    // ─────────────────────────────────────────────────────────
    static void sortTickets(Scanner sc) {
        System.out.println("\n╔══════════════════════════════╗");
        System.out.println("║        SORT TICKETS          ║");
        System.out.println("╚══════════════════════════════╝");
        System.out.println("  Sort confirmed tickets by:");
        System.out.println("  1. Passenger Name (A–Z)");
        System.out.println("  2. Seat Number (Ascending)");
        System.out.print("  Choose option: ");

        String choice = sc.nextLine().trim();

        if (confirmedTickets.isEmpty()) {
            System.out.println("  No confirmed tickets to sort.");
            return;
        }

        // ── Bubble Sort on ArrayList ──
        System.out.println("\n  ✔ Sorting algorithm executed: Bubble Sort");
        int n = confirmedTickets.size();
        System.out.printf("  Sorting %d ticket(s)...%n", n);

        if (choice.equals("1")) {
            // Bubble Sort by passenger name (lexicographic)
            for (int i = 0; i < n - 1; i++) {
                for (int j = 0; j < n - i - 1; j++) {
                    // Compare adjacent elements
                    if (confirmedTickets.get(j).passengerName
                            .compareToIgnoreCase(confirmedTickets.get(j + 1).passengerName) > 0) {
                        // Swap
                        Ticket temp = confirmedTickets.get(j);
                        confirmedTickets.set(j, confirmedTickets.get(j + 1));
                        confirmedTickets.set(j + 1, temp);
                    }
                }
            }
            System.out.println("  Sorted by Passenger Name (A–Z)\n");
        } else if (choice.equals("2")) {
            // Bubble Sort by seat number
            for (int i = 0; i < n - 1; i++) {
                for (int j = 0; j < n - i - 1; j++) {
                    // Compare adjacent elements by seat number
                    int seatA = confirmedTickets.get(j).seatNumber;
                    int seatB = confirmedTickets.get(j + 1).seatNumber;
                    if (seatA > seatB) {
                        // Swap
                        Ticket temp = confirmedTickets.get(j);
                        confirmedTickets.set(j, confirmedTickets.get(j + 1));
                        confirmedTickets.set(j + 1, temp);
                    }
                }
            }
            System.out.println("  Sorted by Seat Number (Ascending)\n");
        } else {
            System.out.println("  [!] Invalid option.");
            return;
        }

        // Display sorted result
        System.out.println("  ─────────────────────────────────────────────────────────────────────────────────");
        System.out.printf ("  %-6s %-22s %-5s %-7s %-6s %-5s %-5s %-12s%n",
                           "PNR", "Name", "Age", "Gender", "Coach", "Seat", "Berth", "Status");
        System.out.println("  ─────────────────────────────────────────────────────────────────────────────────");
        for (Ticket t : confirmedTickets) {
            System.out.printf("  %-6d %-22s %-5d %-7s %-6s %-5d %-5s %-12s%n",
                t.pnr, t.passengerName, t.age, t.gender, t.coach, t.seatNumber, t.berthType, t.status);
        }
        System.out.println("  ─────────────────────────────────────────────────────────────────────────────────");
    }

    // ─────────────────────────────────────────────────────────
    // BONUS — Show Cancellation History (Stack peek)
    // ─────────────────────────────────────────────────────────
    static void showCancellationHistory() {
        System.out.println("\n╔══════════════════════════════╗");
        System.out.println("║   CANCELLATION HISTORY       ║");
        System.out.println("╚══════════════════════════════╝");
        System.out.println("  ✔ Stack operation: reading cancellation history (LIFO order)\n");

        if (cancellationHistory.isEmpty()) {
            System.out.println("  No cancellations recorded yet.");
        } else {
            // Iterate stack top-to-bottom (LIFO display)
            int index = cancellationHistory.size();
            ListIterator<Ticket> it = cancellationHistory.listIterator(cancellationHistory.size());
            while (it.hasPrevious()) {
                System.out.printf("  #%d  %s%n", index--, it.previous());
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // MAIN — Menu-driven console interface
    // ─────────────────────────────────────────────────────────
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.println("╔════════════════════════════════════════════════╗");
        System.out.println("║   RAILWAY SEAT ALLOCATION & WAITLIST SYSTEM    ║");
        System.out.println("║   Coaches: S1, S2, S3 | 40 Seats Each         ║");
        System.out.println("║   Berths : LB MB UB LB MB UB SL SU (per 8)    ║");
        System.out.println("╚════════════════════════════════════════════════╝");

        boolean running = true;
        while (running) {
            System.out.println("\n╔══════════════════════════╗");
            System.out.println("║         MAIN MENU        ║");
            System.out.println("╠══════════════════════════╣");
            System.out.println("║  1. Book Ticket          ║");
            System.out.println("║  2. Cancel Ticket        ║");
            System.out.println("║  3. Show Seats           ║");
            System.out.println("║  4. Show Waitlist        ║");
            System.out.println("║  5. Search PNR           ║");
            System.out.println("║  6. Sort Tickets         ║");
            System.out.println("║  7. Cancellation History ║");
            System.out.println("║  8. Exit                 ║");
            System.out.println("╚══════════════════════════╝");
            System.out.print("  Enter choice: ");

            String input = sc.nextLine().trim();
            switch (input) {
                case "1": bookTicket(sc);            break;
                case "2": cancelTicket(sc);          break;
                case "3": showSeats();               break;
                case "4": showWaitlist();            break;
                case "5": searchPNR(sc);             break;
                case "6": sortTickets(sc);           break;
                case "7": showCancellationHistory(); break;
                case "8":
                    System.out.println("\n  Thank you for using the Railway Reservation System. Goodbye!");
                    running = false;
                    break;
                default:
                    System.out.println("  [!] Invalid choice. Please enter 1–8.");
            }
        }
        sc.close();
    }
}