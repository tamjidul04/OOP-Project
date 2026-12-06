/*
 * =====================================================================================
 *        FLIGHT BOARDING & BAGGAGE ALLOWANCE SYSTEM   (Console Based - Single File)
 * =====================================================================================
 *   File   : FlightBoardingSystem.java
 *   Run    : javac FlightBoardingSystem.java
 *            java FlightBoardingSystem
 *   Java   : Works on Java 8 and above
 *
 *   OOP CONCEPT MAP  (search these tags inside the code, e.g. "[ENCAPSULATION]")
 *   ---------------------------------------------------------------------------
 *   [SCANNER]               -> InputHelper class (all keyboard input goes through Scanner)
 *   [CLASS & OBJECT]        -> Flight, Passenger, Seat, Baggage ... objects created everywhere
 *   [CONSTRUCTOR]           -> every class has constructors
 *   [CONSTRUCTOR OVERLOADING] -> Person, Passenger, Staff, Flight, CabinBaggage, CheckedBaggage ...
 *   [METHOD OVERLOADING]    -> ConsoleUI.line(), Flight.findSeat(), Flight.printSeatMap(),
 *                              Passenger.addBaggage(), AirlineSystem.findPassenger() ...
 *   [ENCAPSULATION]         -> private fields + getters/setters WITH validation
 *   [INHERITANCE]           -> Person -> Passenger / Staff
 *                              Baggage -> CabinBaggage / CheckedBaggage -> SpecialBaggage
 *                              AllowancePolicy -> Economy/PremiumEconomy/Business/FirstClass
 *                              Payment -> CashPayment / CardPayment / MobileWalletPayment
 *   [POLYMORPHISM]          -> method overriding: calculateFee(), validate(), getRole(),
 *                              authorize(), getFreePieces() ... + parent references
 *                              (Baggage b = new CheckedBaggage(...))
 *   [ABSTRACTION]           -> abstract classes Person, Baggage, AllowancePolicy, Payment
 *   [INTERFACE]             -> Printable, Trackable, Boardable, PaymentProcessor
 *   [ARRAYLIST]             -> flights, passengers, seats, baggage, payments, staff, history
 *   Extra                   -> [ENUM], [STATIC], [FINAL], [EXCEPTION HANDLING], [CUSTOM EXCEPTION]
 *
 *   FEATURES
 *   ---------------------------------------------------------------------------
 *   Passenger : book ticket, online check-in, seat map & seat selection, security questions,
 *               add cabin / personal / checked / special baggage, dangerous goods declaration,
 *               automatic baggage fee calculation (extra piece, overweight, oversize, handling),
 *               pay fees (cash / card with Luhn check / mobile wallet), boarding pass,
 *               baggage tags, change seat, update contact, cancel booking with refund
 *   Gate      : staff login, start boarding, boarding groups 1-5, scan boarding pass with
 *               ID verification, wrong-gate detection, final call, close gate,
 *               baggage reconciliation (no-show bags are offloaded), departure, manifest
 *   Baggage   : track bag by tag, track by PNR, lost baggage report, arrival belt, claim
 *   Info      : flight information display (FIDS), allowance comparison, fee calculator
 *   Admin     : add / update / cancel flights, passenger report, revenue report,
 *               payment log, staff management, people directory (polymorphism demo)
 * =====================================================================================
 */

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.Scanner;

/* =====================================================================================
 *  SECTION 1 : CONSOLE UI HELPER  (colours, boxes, menus)
 *  [STATIC] all members are static -> no object needed, called as ConsoleUI.header(...)
 * ===================================================================================== */
class ConsoleUI {
    public static final int WIDTH = 74;                      // [FINAL] constant

    // ANSI colour codes (work in VS Code terminal / Windows Terminal)
    public static final String RESET  = "\u001B[0m";
    public static final String BOLD   = "\u001B[1m";
    public static final String RED    = "\u001B[31m";
    public static final String GREEN  = "\u001B[32m";
    public static final String YELLOW = "\u001B[33m";
    public static final String BLUE   = "\u001B[34m";
    public static final String PURPLE = "\u001B[35m";
    public static final String CYAN   = "\u001B[36m";
    public static final String WHITE  = "\u001B[37m";
    public static final String GRAY   = "\u001B[90m";

    private static boolean colorsEnabled = true;             // [ENCAPSULATION] private + getter/setter
    private static boolean animationEnabled = true;

    private ConsoleUI() { }                                  // private constructor: utility class

    public static boolean isColorsEnabled()       { return colorsEnabled; }
    public static void toggleColors()             { colorsEnabled = !colorsEnabled; }
    public static boolean isAnimationEnabled()    { return animationEnabled; }
    public static void toggleAnimation()          { animationEnabled = !animationEnabled; }

    /** Wraps text in a colour code (if colours are on). */
    public static String color(String code, String text) {
        if (!colorsEnabled) return text;
        return code + text + RESET;
    }

    /** Java 8 has no String.repeat(), so we write our own. */
    public static String repeat(char ch, int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) sb.append(ch);
        return sb.toString();
    }

    // ---------- [METHOD OVERLOADING] : same name line(), different parameters ----------
    public static void line()                     { line('=', WIDTH); }
    public static void line(char ch)              { line(ch, WIDTH); }
    public static void line(char ch, int length)  { System.out.println(color(CYAN, repeat(ch, length))); }

    public static String center(String text, int width) {
        if (text.length() >= width) return text;
        int left = (width - text.length()) / 2;
        return repeat(' ', left) + text + repeat(' ', width - text.length() - left);
    }

    /** Pads (or cuts) a string to an exact width - used for tables. */
    public static String pad(String text, int width) {
        if (text == null) text = "";
        if (text.length() >= width) return text.substring(0, width);
        return text + repeat(' ', width - text.length());
    }

    public static String money(double amount) {
        return String.format("$%,.2f", amount);
    }

    public static void header(String title) {
        System.out.println();
        System.out.println(color(CYAN, "+" + repeat('=', WIDTH - 2) + "+"));
        System.out.println(color(CYAN, "|") + color(BOLD + YELLOW, center(title.toUpperCase(), WIDTH - 2)) + color(CYAN, "|"));
        System.out.println(color(CYAN, "+" + repeat('=', WIDTH - 2) + "+"));
    }

    public static void subHeader(String title) {
        System.out.println();
        int rest = Math.max(3, WIDTH - title.length() - 5);
        System.out.println(color(PURPLE + BOLD, "--- " + title + " " + repeat('-', rest)));
    }

    // ---------- Box drawing used by boarding pass, receipts, tags ----------
    public static void boxTop()    { System.out.println(color(CYAN, "+" + repeat('-', WIDTH - 2) + "+")); }
    public static void boxDouble() { System.out.println(color(CYAN, "+" + repeat('=', WIDTH - 2) + "+")); }
    public static void boxRow(String text) {
        System.out.println(color(CYAN, "|") + " " + pad(text, WIDTH - 4) + " " + color(CYAN, "|"));
    }
    public static void boxRow(String text, String colorCode) {            // overloaded with colour
        System.out.println(color(CYAN, "|") + " " + color(colorCode, pad(text, WIDTH - 4)) + " " + color(CYAN, "|"));
    }

    public static void success(String msg) { System.out.println(color(GREEN,  "  [OK] " + msg)); }
    public static void error(String msg)   { System.out.println(color(RED,    "  [X]  " + msg)); }
    public static void warning(String msg) { System.out.println(color(YELLOW, "  [!]  " + msg)); }
    public static void info(String msg)    { System.out.println(color(BLUE,   "  [i]  " + msg)); }

    public static void printMenu(String title, String[] options, String backLabel) {
        header(title);
        for (int i = 0; i < options.length; i++) {
            String num = String.format("[%2d]", i + 1);
            System.out.println("   " + color(YELLOW, num) + "  " + options[i]);
        }
        System.out.println("   " + color(RED, "[ 0]") + "  " + backLabel);
        line('-');
    }

    public static void clearScreen() {
        if (colorsEnabled) {
            System.out.print("\u001B[H\u001B[2J");
            System.out.flush();
        } else {
            for (int i = 0; i < 3; i++) System.out.println();
        }
    }

    /** Small "loading..." animation using Thread.sleep */
    public static void loading(String message) {
        System.out.print(color(GRAY, "  " + message));
        for (int i = 0; i < 3; i++) {
            if (animationEnabled) {
                try {
                    Thread.sleep(170);
                } catch (InterruptedException e) {            // [EXCEPTION HANDLING]
                    Thread.currentThread().interrupt();
                }
            }
            System.out.print(color(GRAY, "."));
        }
        System.out.println();
    }

    /** Progress bar e.g. [##########..........] 50% */
    public static String progressBar(double percent, int width) {
        int filled = (int) Math.round(percent / 100.0 * width);
        filled = Math.max(0, Math.min(width, filled));
        return "[" + repeat('#', filled) + repeat('.', width - filled) + "] " + String.format("%.0f%%", percent);
    }

    public static void announcement(String text) {
        System.out.println();
        System.out.println(color(YELLOW, "  ((( PUBLIC ANNOUNCEMENT )))"));
        System.out.println(color(YELLOW, "  " + repeat('~', WIDTH - 4)));
        // simple word wrap
        String[] words = text.split(" ");
        StringBuilder lineText = new StringBuilder("  ");
        for (String w : words) {
            if (lineText.length() + w.length() > WIDTH - 4) {
                System.out.println(color(BOLD, lineText.toString()));
                lineText = new StringBuilder("  ");
            }
            lineText.append(w).append(' ');
        }
        System.out.println(color(BOLD, lineText.toString()));
        System.out.println(color(YELLOW, "  " + repeat('~', WIDTH - 4)));
    }

    public static void banner() {
        String[] plane = {
            "            ______",
            "            _\\ _~-\\___",
            "    =  = ==(____AA____D",
            "                \\_____\\___________________,-~~~~~~~`-.._",
            "                /     o O o o o o O O o o o o o o O o  |\\_",
            "                `~-.__        ___..----..                  )",
            "                      `---~~\\___________/------------`````",
            "                      =  ===(_________D"
        };
        System.out.println();
        for (String s : plane) System.out.println(color(CYAN, s));
        System.out.println();
        System.out.println(color(CYAN, "+" + repeat('=', WIDTH - 2) + "+"));
        System.out.println(color(CYAN, "|") + color(BOLD + YELLOW, center(AirlineSystem.AIRLINE_NAME.toUpperCase(), WIDTH - 2)) + color(CYAN, "|"));
        System.out.println(color(CYAN, "|") + color(BOLD + WHITE, center("FLIGHT BOARDING & BAGGAGE ALLOWANCE SYSTEM", WIDTH - 2)) + color(CYAN, "|"));
        System.out.println(color(CYAN, "|") + color(GRAY, center("Console Edition v2.0  |  Java OOP Project", WIDTH - 2)) + color(CYAN, "|"));
        System.out.println(color(CYAN, "+" + repeat('=', WIDTH - 2) + "+"));
    }
}

/* =====================================================================================
 *  SECTION 2 : INPUT HELPER   [SCANNER]
 *  One single Scanner object is shared by the whole program.
 * ===================================================================================== */
class InputHelper {
    private static final Scanner scanner = new Scanner(System.in);   // [SCANNER] object

    private InputHelper() { }

    private static String nextLine() {
        if (!scanner.hasNextLine()) {                 // input closed (Ctrl+Z / end of file)
            System.out.println();
            ConsoleUI.warning("Input stream closed. Exiting the system...");
            System.exit(0);
        }
        return scanner.nextLine().trim();
    }

    private static void prompt(String text) {
        System.out.print(ConsoleUI.color(ConsoleUI.WHITE + ConsoleUI.BOLD, "  > " + text + ": "));
    }

    /** Reads a non-empty string. */
    public static String readString(String text) {
        while (true) {
            prompt(text);
            String value = nextLine();
            if (!value.isEmpty()) return value;
            ConsoleUI.error("This field cannot be empty. Please try again.");
        }
    }

    /** Reads a string that can be empty (optional field). */
    public static String readOptional(String text) {
        prompt(text);
        return nextLine();
    }

    /** Reads an integer inside a range. Wrong input is handled with try-catch. */
    public static int readInt(String text, int min, int max) {
        while (true) {
            prompt(text + " [" + min + "-" + max + "]");
            String value = nextLine();
            try {
                int number = Integer.parseInt(value);                         // may throw
                if (number < min || number > max) {
                    ConsoleUI.error("Please enter a number between " + min + " and " + max + ".");
                } else {
                    return number;
                }
            } catch (NumberFormatException e) {                               // [EXCEPTION HANDLING]
                ConsoleUI.error("'" + value + "' is not a valid number.");
            }
        }
    }

    public static int readChoice(int maxOption) {
        return readInt("Enter your choice", 0, maxOption);
    }

    public static double readDouble(String text, double min, double max) {
        while (true) {
            prompt(text + " [" + min + "-" + max + "]");
            String value = nextLine();
            try {
                double number = Double.parseDouble(value);
                if (number < min || number > max) {
                    ConsoleUI.error("Value must be between " + min + " and " + max + ".");
                } else {
                    return number;
                }
            } catch (NumberFormatException e) {
                ConsoleUI.error("'" + value + "' is not a valid decimal number.");
            }
        }
    }

    public static boolean readYesNo(String text) {
        while (true) {
            prompt(text + " (y/n)");
            String value = nextLine().toLowerCase();
            if (value.equals("y") || value.equals("yes")) return true;
            if (value.equals("n") || value.equals("no")) return false;
            ConsoleUI.error("Please type 'y' or 'n'.");
        }
    }

    public static void pause() {
        System.out.print(ConsoleUI.color(ConsoleUI.GRAY, "\n  Press ENTER to continue..."));
        nextLine();
    }
}

/* =====================================================================================
 *  SECTION 3 : ENUMS   [ENUM]  (fixed set of constant values, each with its own fields)
 * ===================================================================================== */
enum TravelClass {
    FIRST("First Class", 'F'),
    BUSINESS("Business", 'J'),
    PREMIUM_ECONOMY("Premium Economy", 'W'),
    ECONOMY("Economy", 'Y');

    private final String displayName;
    private final char fareCode;

    TravelClass(String displayName, char fareCode) {    // enum constructor
        this.displayName = displayName;
        this.fareCode = fareCode;
    }

    public String getDisplayName() { return displayName; }
    public char getFareCode()      { return fareCode; }

    @Override
    public String toString() { return displayName; }
}

enum LoyaltyTier {
    NONE("Standard", 0, false),
    SILVER("Silver", 1, false),
    GOLD("Gold", 1, true),
    PLATINUM("Platinum", 2, true);

    private final String displayName;
    private final int extraPieces;            // extra free checked bags
    private final boolean priorityBoarding;

    LoyaltyTier(String displayName, int extraPieces, boolean priorityBoarding) {
        this.displayName = displayName;
        this.extraPieces = extraPieces;
        this.priorityBoarding = priorityBoarding;
    }

    public String getDisplayName()       { return displayName; }
    public int getExtraPieces()          { return extraPieces; }
    public boolean hasPriorityBoarding() { return priorityBoarding; }
}

enum FlightStatus {
    SCHEDULED("Scheduled", ConsoleUI.WHITE),
    CHECK_IN_OPEN("Check-in Open", ConsoleUI.GREEN),
    DELAYED("Delayed", ConsoleUI.YELLOW),
    BOARDING("Boarding", ConsoleUI.CYAN),
    FINAL_CALL("Final Call", ConsoleUI.PURPLE),
    GATE_CLOSED("Gate Closed", ConsoleUI.RED),
    DEPARTED("Departed", ConsoleUI.GRAY),
    ARRIVED("Arrived", ConsoleUI.BLUE),
    CANCELLED("Cancelled", ConsoleUI.RED);

    private final String displayName;
    private final String colorCode;

    FlightStatus(String displayName, String colorCode) {
        this.displayName = displayName;
        this.colorCode = colorCode;
    }

    public String getDisplayName() { return displayName; }
    public String colored()        { return ConsoleUI.color(colorCode, displayName); }

    public boolean isCheckInAllowed() { return this == SCHEDULED || this == CHECK_IN_OPEN || this == DELAYED; }
    public boolean isBoardingOpen()   { return this == BOARDING || this == FINAL_CALL; }
    public boolean isClosed()         { return this == GATE_CLOSED || this == DEPARTED || this == ARRIVED || this == CANCELLED; }
}

enum BaggageStatus {
    REGISTERED("Registered"),
    CHECKED_IN("Checked In - Bag Drop"),
    CARRIED_ON("Cabin - With Passenger"),
    LOADED("Loaded on Aircraft"),
    OFFLOADED("Offloaded (No-show)"),
    IN_TRANSIT("In Transit"),
    ARRIVED("Arrived - On Belt"),
    CLAIMED("Claimed by Owner"),
    LOST("Reported Missing");

    private final String displayName;

    BaggageStatus(String displayName) { this.displayName = displayName; }

    public String getDisplayName() { return displayName; }
}

enum SpecialItemType {
    SPORTS_EQUIPMENT("Sports Equipment (golf/ski/bicycle)", 30.0, true, false),
    MUSICAL_INSTRUMENT("Musical Instrument", 40.0, true, false),
    FRAGILE_ITEM("Fragile Item (TV/glassware)", 20.0, true, false),
    PET_IN_HOLD("Pet in Hold (with kennel)", 150.0, false, false),
    MOBILITY_AID("Wheelchair / Mobility Aid", 0.0, false, true),
    INFANT_STROLLER("Infant Stroller / Car Seat", 0.0, false, true);

    private final String displayName;
    private final double handlingFee;
    private final boolean countsAsPiece;      // does it use the free-piece allowance?
    private final boolean exemptFromLimits;   // always free & no weight limit

    SpecialItemType(String displayName, double handlingFee, boolean countsAsPiece, boolean exemptFromLimits) {
        this.displayName = displayName;
        this.handlingFee = handlingFee;
        this.countsAsPiece = countsAsPiece;
        this.exemptFromLimits = exemptFromLimits;
    }

    public String getDisplayName()      { return displayName; }
    public double getHandlingFee()      { return handlingFee; }
    public boolean isCountsAsPiece()    { return countsAsPiece; }
    public boolean isExemptFromLimits() { return exemptFromLimits; }
}

enum StaffRole {
    ADMIN("Administrator"),
    GATE_AGENT("Gate Agent"),
    BAGGAGE_HANDLER("Baggage Handler");

    private final String displayName;

    StaffRole(String displayName) { this.displayName = displayName; }

    public String getDisplayName() { return displayName; }
}

/* =====================================================================================
 *  SECTION 4 : INTERFACES   [INTERFACE]
 *  An interface is a 100% contract: "any class that implements me MUST have these methods"
 * ===================================================================================== */
interface Printable {
    void printDetails();
}

interface Trackable {
    String getTrackingId();
    BaggageStatus getStatus();
    void updateStatus(BaggageStatus newStatus, String location);
    void printTrackingHistory();
}

interface Boardable {
    int MAX_GROUPS = 5;                      // interface constant (public static final)

    int getBoardingGroup();
    boolean isEligibleToBoard();
    void markBoarded();

    /** Java 8 static method inside interface */
    static String describeGroup(int group) {
        switch (group) {
            case 1:  return "Group 1 - Pre-boarding / Special Assistance";
            case 2:  return "Group 2 - First & Business Class";
            case 3:  return "Group 3 - Premium Economy & Priority Members";
            case 4:  return "Group 4 - Economy (Rear Rows)";
            case 5:  return "Group 5 - Economy (Front Rows)";
            default: return "Unknown Group";
        }
    }

    /** Java 8 default method inside interface */
    default String getBoardingGroupLabel() {
        return describeGroup(getBoardingGroup());
    }
}

interface PaymentProcessor {
    boolean processPayment(double amount);
    String getMethodName();
}

/* =====================================================================================
 *  SECTION 5 : CUSTOM EXCEPTIONS   [CUSTOM EXCEPTION] + [INHERITANCE] from Exception
 * ===================================================================================== */
class BaggageRejectedException extends Exception {
    public BaggageRejectedException(String message) { super(message); }
}

class BoardingDeniedException extends Exception {
    public BoardingDeniedException(String message) { super(message); }
}

/* =====================================================================================
 *  SECTION 6 : PERSON HIERARCHY   [ABSTRACTION] [INHERITANCE] [ENCAPSULATION]
 * ===================================================================================== */
abstract class Person implements Printable {
    private static int idCounter = 1000;     // [STATIC] shared by all Person objects

    private final String personId;           // [ENCAPSULATION] private fields
    private String fullName;
    private String phone;
    private String email;

    // [CONSTRUCTOR OVERLOADING] + constructor chaining with this(...)
    protected Person(String fullName) {
        this(fullName, "N/A", "N/A");
    }

    protected Person(String fullName, String phone, String email) {
        idCounter++;
        this.personId = "U" + idCounter;
        setFullName(fullName);
        setPhone(phone);
        setEmail(email);
    }

    // ----------- getters -----------
    public String getPersonId() { return personId; }
    public String getFullName() { return fullName; }
    public String getPhone()    { return phone; }
    public String getEmail()    { return email; }

    // ----------- setters WITH validation (this is the real power of encapsulation) -----------
    public void setFullName(String fullName) {
        if (fullName == null || !fullName.trim().matches("[A-Za-z .'-]{2,40}")) {
            throw new IllegalArgumentException("Name must contain only letters (2-40 characters).");
        }
        this.fullName = toTitleCase(fullName.trim());
    }

    public void setPhone(String phone) {
        if (phone == null || phone.trim().isEmpty() || phone.trim().equalsIgnoreCase("N/A")) {
            this.phone = "N/A";
            return;
        }
        String p = phone.trim();
        if (!p.matches("\\+?[0-9]{10,15}")) {
            throw new IllegalArgumentException("Phone must contain 10-15 digits (e.g. 01711000000).");
        }
        this.phone = p;
    }

    public void setEmail(String email) {
        if (email == null || email.trim().isEmpty() || email.trim().equalsIgnoreCase("N/A")) {
            this.email = "N/A";
            return;
        }
        String e = email.trim();
        if (!e.matches("[\\w.+-]+@[\\w-]+\\.[\\w.]+")) {
            throw new IllegalArgumentException("Invalid email address (e.g. name@mail.com).");
        }
        this.email = e.toLowerCase();
    }

    protected static String toTitleCase(String text) {
        StringBuilder sb = new StringBuilder();
        for (String word : text.toLowerCase().split("\\s+")) {
            if (word.isEmpty()) continue;
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(' ');
        }
        return sb.toString().trim();
    }

    /** [ABSTRACTION] every child MUST say what its role is. */
    public abstract String getRole();

    @Override
    public String toString() {
        return getRole() + ": " + fullName + " (" + personId + ")";
    }
}

/* ------------------------------------------------------------------------------------
 *  Passenger  -> [INHERITANCE] extends Person, [INTERFACE] implements Boardable
 * ------------------------------------------------------------------------------------ */
class Passenger extends Person implements Boardable {
    private String pnr = "------";
    private String passportNumber;
    private String nationality;
    private TravelClass travelClass;
    private LoyaltyTier loyaltyTier;
    private boolean specialAssistance;
    private Flight flight;
    private Seat seat;
    private boolean checkedIn;
    private boolean boarded;
    private int checkInSequence;
    private double totalBaggageFees;
    private double amountPaid;
    private final ArrayList<Baggage> baggageList = new ArrayList<>();   // [ARRAYLIST]

    // [CONSTRUCTOR OVERLOADING] #1 - minimum info, economy class by default
    public Passenger(String fullName, String passportNumber) {
        this(fullName, passportNumber, TravelClass.ECONOMY);
    }

    // [CONSTRUCTOR OVERLOADING] #2 - with travel class
    public Passenger(String fullName, String passportNumber, TravelClass travelClass) {
        super(fullName);                                         // calls Person(String)
        setPassportNumber(passportNumber);
        this.travelClass = travelClass;
        this.loyaltyTier = LoyaltyTier.NONE;
        this.nationality = "Bangladeshi";
    }

    // [CONSTRUCTOR OVERLOADING] #3 - full details
    public Passenger(String fullName, String passportNumber, String phone, String email,
                     String nationality, TravelClass travelClass, LoyaltyTier loyaltyTier) {
        super(fullName, phone, email);                           // calls Person(String,String,String)
        setPassportNumber(passportNumber);
        setNationality(nationality);
        this.travelClass = travelClass;
        this.loyaltyTier = loyaltyTier;
    }

    // ---------------- getters ----------------
    public String getPnr()                  { return pnr; }
    public String getPassportNumber()       { return passportNumber; }
    public String getNationality()          { return nationality; }
    public TravelClass getTravelClass()     { return travelClass; }
    public LoyaltyTier getLoyaltyTier()     { return loyaltyTier; }
    public boolean needsSpecialAssistance() { return specialAssistance; }
    public Flight getFlight()               { return flight; }
    public Seat getSeat()                   { return seat; }
    public boolean isCheckedIn()            { return checkedIn; }
    public boolean isBoarded()              { return boarded; }
    public int getCheckInSequence()         { return checkInSequence; }
    public double getTotalBaggageFees()     { return totalBaggageFees; }
    public double getAmountPaid()           { return amountPaid; }
    public double getBalanceDue()           { return totalBaggageFees - amountPaid; }

    /** Returns a COPY so outside code cannot modify our list directly (encapsulation). */
    public ArrayList<Baggage> getBaggageList() { return new ArrayList<>(baggageList); }

    // ---------------- setters with validation ----------------
    public void setPassportNumber(String passportNumber) {
        if (passportNumber == null || !passportNumber.trim().matches("[A-Za-z0-9]{6,12}")) {
            throw new IllegalArgumentException("Passport/NID must be 6-12 letters or digits.");
        }
        this.passportNumber = passportNumber.trim().toUpperCase();
    }

    public void setNationality(String nationality) {
        if (nationality == null || !nationality.trim().matches("[A-Za-z ]{3,30}")) {
            throw new IllegalArgumentException("Nationality must be 3-30 letters.");
        }
        this.nationality = toTitleCase(nationality.trim());
    }

    public void setSpecialAssistance(boolean specialAssistance) { this.specialAssistance = specialAssistance; }
    public void setLoyaltyTier(LoyaltyTier tier)                 { this.loyaltyTier = tier; recalculateFees(); }

    // package-private: only the system (same file/package) should call these
    void setPnr(String pnr)       { this.pnr = pnr; }
    void setFlight(Flight flight) { this.flight = flight; }
    void setSeat(Seat seat)       { this.seat = seat; }

    void completeCheckIn(int sequence) {
        this.checkedIn = true;
        this.checkInSequence = sequence;
    }

    // ---------------- baggage handling ----------------
    /** [METHOD OVERLOADING] #1 - add any kind of Baggage (polymorphic parameter) */
    public void addBaggage(Baggage bag) {
        bag.setOwnerPnr(pnr);
        baggageList.add(bag);
        recalculateFees();
    }

    /** [METHOD OVERLOADING] #2 - quick add: just a weight -> standard checked suitcase */
    public CheckedBaggage addBaggage(double weightKg) {
        CheckedBaggage bag = new CheckedBaggage(weightKg);
        addBaggage(bag);
        return bag;
    }

    public Baggage removeBaggage(String tagNumber) {
        for (int i = 0; i < baggageList.size(); i++) {
            if (baggageList.get(i).getTrackingId().equalsIgnoreCase(tagNumber)) {
                Baggage removed = baggageList.remove(i);
                recalculateFees();
                return removed;
            }
        }
        return null;
    }

    public void removeAllBaggage() {
        baggageList.clear();
        recalculateFees();
    }

    public AllowancePolicy getAllowancePolicy() {
        boolean international = flight != null && flight.isInternational();
        return AllowancePolicy.forClass(travelClass, international);
    }

    public int getFreePieceAllowance() {
        return getAllowancePolicy().getFreePieces() + loyaltyTier.getExtraPieces();
    }

    /** Recalculates all fees using the class policy -> internally uses polymorphism. */
    public double recalculateFees() {
        totalBaggageFees = getAllowancePolicy().calculateTotalFees(baggageList, loyaltyTier.getExtraPieces());
        return totalBaggageFees;
    }

    public void makePayment(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Payment amount must be positive.");
        amountPaid += amount;
    }

    /** If the passenger paid more than they now owe (bag removed) -> refund the difference. */
    public double settleRefund() {
        double balance = getBalanceDue();
        if (balance < -0.009) {
            amountPaid = totalBaggageFees;
            return -balance;
        }
        return 0;
    }

    public double refundEverything() {
        double refund = amountPaid;
        amountPaid = 0;
        return refund;
    }

    public int getCheckedBagCount() {
        int count = 0;
        for (Baggage b : baggageList) if (b instanceof CheckedBaggage) count++;   // instanceof
        return count;
    }

    public int getCabinBagCount() {
        int count = 0;
        for (Baggage b : baggageList) {
            if (b instanceof CabinBaggage && !((CabinBaggage) b).isPersonalItem()) count++;   // casting
        }
        return count;
    }

    public boolean hasPersonalItem() {
        for (Baggage b : baggageList) {
            if (b instanceof CabinBaggage && ((CabinBaggage) b).isPersonalItem()) return true;
        }
        return false;
    }

    public double getTotalCheckedWeight() {
        double total = 0;
        for (Baggage b : baggageList) if (b instanceof CheckedBaggage) total += b.getWeightKg();
        return total;
    }

    public int getPiecesUsed() {
        int used = 0;
        for (Baggage b : baggageList) if (b.countsTowardPieceAllowance()) used++;
        return used;
    }

    // ---------------- Boardable interface implementation ----------------
    @Override
    public int getBoardingGroup() {
        if (specialAssistance) return 1;
        if (travelClass == TravelClass.FIRST || travelClass == TravelClass.BUSINESS) return 2;
        if (travelClass == TravelClass.PREMIUM_ECONOMY || loyaltyTier.hasPriorityBoarding()) return 3;
        if (seat != null && flight != null && flight.isRearEconomyRow(seat.getRow())) return 4;
        return 5;
    }

    @Override
    public boolean isEligibleToBoard() {
        return checkedIn && !boarded && getBalanceDue() <= 0.009;
    }

    @Override
    public void markBoarded() {
        boarded = true;
        for (Baggage b : baggageList) {
            if (b instanceof CabinBaggage) b.updateStatus(BaggageStatus.CARRIED_ON, "Boarded via Gate " + flight.getGate());
        }
    }

    // ---------------- Person abstract method implementation ----------------
    @Override
    public String getRole() { return "Passenger"; }                 // [POLYMORPHISM] overriding

    @Override
    public void printDetails() {                                     // [POLYMORPHISM] overriding
        ConsoleUI.subHeader("Passenger Details");
        System.out.println("   Name            : " + getFullName() + "  (" + getPersonId() + ")");
        System.out.println("   PNR             : " + ConsoleUI.color(ConsoleUI.YELLOW, pnr));
        System.out.println("   Passport / NID  : " + passportNumber + "   Nationality: " + nationality);
        System.out.println("   Phone / Email   : " + getPhone() + "  /  " + getEmail());
        System.out.println("   Flight          : " + (flight == null ? "-" : flight.getFlightNumber() + "  " + flight.getRoute()));
        System.out.println("   Class           : " + travelClass + "  (" + travelClass.getFareCode() + ")");
        System.out.println("   Loyalty Tier    : " + loyaltyTier.getDisplayName()
                + (loyaltyTier.getExtraPieces() > 0 ? "  (+" + loyaltyTier.getExtraPieces() + " free bag)" : ""));
        System.out.println("   Seat            : " + (seat == null ? "Not assigned" : seat.getSeatNumber() + " (" + seat.getPosition() + ")"));
        System.out.println("   Special Assist. : " + (specialAssistance ? "Yes" : "No"));
        System.out.println("   Check-in        : " + (checkedIn ? ConsoleUI.color(ConsoleUI.GREEN, "Checked in (Seq " + checkInSequence + ")") : ConsoleUI.color(ConsoleUI.YELLOW, "Not checked in")));
        System.out.println("   Boarding        : " + (boarded ? ConsoleUI.color(ConsoleUI.GREEN, "ON BOARD") : getBoardingGroupLabel()));
        System.out.println("   Baggage         : " + getCheckedBagCount() + " checked, " + getCabinBagCount() + " cabin"
                + (hasPersonalItem() ? ", 1 personal item" : ""));
        System.out.println("   Fees / Paid     : " + ConsoleUI.money(totalBaggageFees) + " / " + ConsoleUI.money(amountPaid)
                + "   Balance: " + (getBalanceDue() > 0.009 ? ConsoleUI.color(ConsoleUI.RED, ConsoleUI.money(getBalanceDue())) : ConsoleUI.color(ConsoleUI.GREEN, "PAID")));
    }
}

/* ------------------------------------------------------------------------------------
 *  Staff -> [INHERITANCE] extends Person
 * ------------------------------------------------------------------------------------ */
class Staff extends Person {
    private final String username;
    private String password;                  // no getter -> password can never be read from outside
    private final StaffRole role;

    // [CONSTRUCTOR OVERLOADING]
    public Staff(String fullName, String username, String password, StaffRole role) {
        super(fullName);
        this.username = username.toLowerCase();
        setPassword(password);
        this.role = role;
    }

    public Staff(String fullName, String phone, String email, String username, String password, StaffRole role) {
        super(fullName, phone, email);
        this.username = username.toLowerCase();
        setPassword(password);
        this.role = role;
    }

    public String getUsername()  { return username; }
    public StaffRole getStaffRole() { return role; }

    private void setPassword(String password) {
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        this.password = password;
    }

    public boolean authenticate(String username, String password) {
        return this.username.equalsIgnoreCase(username) && this.password.equals(password);
    }

    public boolean changePassword(String oldPassword, String newPassword) {
        if (!this.password.equals(oldPassword)) return false;
        setPassword(newPassword);
        return true;
    }

    /** Admin can access everything, others only their own module. */
    public boolean hasAccess(StaffRole required) {
        return role == StaffRole.ADMIN || role == required;
    }

    @Override
    public String getRole() { return role.getDisplayName(); }        // [POLYMORPHISM]

    @Override
    public void printDetails() {                                    // [POLYMORPHISM]
        ConsoleUI.subHeader("Staff Details");
        System.out.println("   Name     : " + getFullName() + "  (" + getPersonId() + ")");
        System.out.println("   Role     : " + role.getDisplayName());
        System.out.println("   Username : " + username);
        System.out.println("   Phone    : " + getPhone() + "   Email: " + getEmail());
        System.out.println("   Password : " + ConsoleUI.repeat('*', password.length()) + "  (hidden - encapsulated)");
    }
}

/* =====================================================================================
 *  SECTION 7 : BAGGAGE ALLOWANCE POLICIES   [ABSTRACTION] [INHERITANCE] [POLYMORPHISM]
 *  Each travel class has different rules. The abstract class defines WHAT a policy
 *  must provide, each child decides HOW (its own numbers).
 * ===================================================================================== */
abstract class AllowancePolicy {
    public static final double MAX_PIECE_WEIGHT   = 32.0;  // safety limit for handlers (kg)
    public static final int    STANDARD_LINEAR_CM = 158;   // L + W + H
    public static final int    MAX_LINEAR_CM      = 203;   // above this -> cargo only
    public static final int    CABIN_L = 55, CABIN_W = 40, CABIN_H = 23;

    protected final boolean international;

    protected AllowancePolicy(boolean international) {
        this.international = international;
    }

    // ------------- abstract methods: every class MUST implement -------------
    public abstract String getClassName();
    public abstract int getFreePieces();
    public abstract double getWeightPerPiece();
    public abstract double getCabinWeightLimit();
    public abstract int getCabinPieces();

    // ------------- concrete methods: children may override -------------
    public double getExcessPieceFee()     { return international ? 100.0 : 50.0; }
    public double getOverweightFeePerKg() { return international ? 12.0 : 8.0; }
    public double getOversizeFee()        { return international ? 75.0 : 50.0; }
    public double getCabinOverweightFee() { return 40.0; }
    public boolean isInternational()      { return international; }

    /**
     * Calculates total fees for a list of bags.
     * Inside the loop "bag.calculateFee(...)" is [POLYMORPHISM]: Java decides at runtime
     * whether to call CabinBaggage, CheckedBaggage or SpecialBaggage version.
     */
    public double calculateTotalFees(ArrayList<Baggage> bags, int bonusPieces) {
        int freePieces = getFreePieces() + bonusPieces;
        int piecesUsed = 0;
        double total = 0;
        for (Baggage bag : bags) {
            boolean withinAllowance = true;
            if (bag.countsTowardPieceAllowance()) {
                piecesUsed++;
                withinAllowance = piecesUsed <= freePieces;
            }
            total += bag.calculateFee(this, withinAllowance);       // dynamic dispatch
        }
        return total;
    }

    /** Factory method: returns the right CHILD object, stored in a PARENT reference. */
    public static AllowancePolicy forClass(TravelClass travelClass, boolean international) {
        switch (travelClass) {
            case FIRST:           return new FirstClassPolicy(international);
            case BUSINESS:        return new BusinessPolicy(international);
            case PREMIUM_ECONOMY: return new PremiumEconomyPolicy(international);
            default:              return new EconomyPolicy(international);
        }
    }

    // [METHOD OVERLOADING]
    public void printPolicy() {
        printPolicy(LoyaltyTier.NONE);
    }

    public void printPolicy(LoyaltyTier tier) {
        ConsoleUI.subHeader(getClassName() + " Allowance (" + (international ? "International" : "Domestic") + ")");
        int pieces = getFreePieces() + tier.getExtraPieces();
        System.out.println("   Free checked bags   : " + pieces + " piece(s)"
                + (tier.getExtraPieces() > 0 ? "  (incl. +" + tier.getExtraPieces() + " " + tier.getDisplayName() + " bonus)" : ""));
        System.out.println("   Max weight per bag  : " + getWeightPerPiece() + " kg   (absolute max " + MAX_PIECE_WEIGHT + " kg)");
        System.out.println("   Max size per bag    : " + STANDARD_LINEAR_CM + " cm (L+W+H)   (absolute max " + MAX_LINEAR_CM + " cm)");
        System.out.println("   Cabin bags          : " + getCabinPieces() + " x " + getCabinWeightLimit() + " kg total limit, "
                + CABIN_L + "x" + CABIN_W + "x" + CABIN_H + " cm  + 1 personal item");
        System.out.println("   Extra piece fee     : " + ConsoleUI.money(getExcessPieceFee()) + " per bag");
        System.out.println("   Overweight fee      : " + ConsoleUI.money(getOverweightFeePerKg()) + " per kg");
        System.out.println("   Oversize fee        : " + ConsoleUI.money(getOversizeFee()) + " per bag");
        System.out.println("   Cabin overweight    : " + ConsoleUI.money(getCabinOverweightFee()) + " gate-check fee");
    }
}

class EconomyPolicy extends AllowancePolicy {
    public EconomyPolicy(boolean international) { super(international); }

    @Override public String getClassName()         { return "Economy"; }
    @Override public int getFreePieces()           { return 1; }
    @Override public double getWeightPerPiece()    { return international ? 23.0 : 20.0; }
    @Override public double getCabinWeightLimit()  { return 7.0; }
    @Override public int getCabinPieces()          { return 1; }
}

class PremiumEconomyPolicy extends AllowancePolicy {
    public PremiumEconomyPolicy(boolean international) { super(international); }

    @Override public String getClassName()         { return "Premium Economy"; }
    @Override public int getFreePieces()           { return 2; }
    @Override public double getWeightPerPiece()    { return 23.0; }
    @Override public double getCabinWeightLimit()  { return 10.0; }
    @Override public int getCabinPieces()          { return 1; }
}

class BusinessPolicy extends AllowancePolicy {
    public BusinessPolicy(boolean international) { super(international); }

    @Override public String getClassName()         { return "Business"; }
    @Override public int getFreePieces()           { return 2; }
    @Override public double getWeightPerPiece()    { return 32.0; }
    @Override public double getCabinWeightLimit()  { return 14.0; }
    @Override public int getCabinPieces()          { return 2; }

    /** Business class gets 25% discount on extra bags -> overriding a concrete method. */
    @Override
    public double getExcessPieceFee() { return super.getExcessPieceFee() * 0.75; }
}

class FirstClassPolicy extends AllowancePolicy {
    public FirstClassPolicy(boolean international) { super(international); }

    @Override public String getClassName()         { return "First Class"; }
    @Override public int getFreePieces()           { return 3; }
    @Override public double getWeightPerPiece()    { return 32.0; }
    @Override public double getCabinWeightLimit()  { return 18.0; }
    @Override public int getCabinPieces()          { return 2; }

    @Override public double getExcessPieceFee()     { return super.getExcessPieceFee() * 0.5; }
    @Override public double getOverweightFeePerKg() { return super.getOverweightFeePerKg() * 0.5; }
    @Override public double getCabinOverweightFee() { return 0.0; }   // no cabin fee for First
}

/* =====================================================================================
 *  SECTION 8 : BAGGAGE HIERARCHY   [ABSTRACTION] [INHERITANCE] [POLYMORPHISM] [INTERFACE]
 *
 *          Baggage (abstract, implements Trackable, Printable)
 *            |-- CabinBaggage
 *            |-- CheckedBaggage
 *                   |-- SpecialBaggage     (multilevel inheritance)
 * ===================================================================================== */
abstract class Baggage implements Trackable, Printable {
    private static int tagSequence = 470000;                  // [STATIC] auto tag numbers
    protected static final String TAG_PREFIX = "SL";
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("dd-MMM HH:mm:ss", Locale.ENGLISH);

    private final String tagNumber;
    private double weightKg;
    private int lengthCm, widthCm, heightCm;
    private BaggageStatus status;
    private String ownerPnr = "-";
    private double feeCharged;
    private String feeBreakdown = "Not calculated";
    private final ArrayList<String> trackingHistory = new ArrayList<>();   // [ARRAYLIST]

    protected Baggage(double weightKg, int lengthCm, int widthCm, int heightCm) {
        tagSequence++;
        this.tagNumber = TAG_PREFIX + tagSequence;
        setWeightKg(weightKg);
        setDimensions(lengthCm, widthCm, heightCm);
        this.status = BaggageStatus.REGISTERED;
        trackingHistory.add(LocalDateTime.now().format(TIME_FMT) + "  |  Registered  |  System");
    }

    // ------------- getters / setters -------------
    public double getWeightKg()       { return weightKg; }
    public int getLengthCm()          { return lengthCm; }
    public int getWidthCm()           { return widthCm; }
    public int getHeightCm()          { return heightCm; }
    public String getOwnerPnr()       { return ownerPnr; }
    public double getFeeCharged()     { return feeCharged; }
    public String getFeeBreakdown()   { return feeBreakdown; }
    public int getLinearSize()        { return lengthCm + widthCm + heightCm; }
    public String getDimensionsText() { return lengthCm + "x" + widthCm + "x" + heightCm; }
    public boolean isHeavy()          { return weightKg > 23.0; }

    void setOwnerPnr(String pnr) { this.ownerPnr = pnr; }

    public final void setWeightKg(double weightKg) {
        if (weightKg <= 0 || weightKg > 100) throw new IllegalArgumentException("Weight must be between 0 and 100 kg.");
        this.weightKg = Math.round(weightKg * 10) / 10.0;
    }

    public final void setDimensions(int l, int w, int h) {
        if (l <= 0 || w <= 0 || h <= 0 || l > 300 || w > 300 || h > 300) {
            throw new IllegalArgumentException("Each dimension must be between 1 and 300 cm.");
        }
        this.lengthCm = l;
        this.widthCm = w;
        this.heightCm = h;
    }

    /** Sorted dims (smallest first) so a bag can be checked in any orientation. */
    protected int[] getSortedDimensions() {
        int[] d = {lengthCm, widthCm, heightCm};
        Arrays.sort(d);
        return d;
    }

    /** Children store the result of their own fee calculation here. */
    protected void setFeeDetails(double fee, String breakdown) {
        this.feeCharged = fee;
        this.feeBreakdown = breakdown;
    }

    // ------------- [ABSTRACTION] abstract methods -------------
    public abstract String getBaggageType();
    public abstract boolean countsTowardPieceAllowance();
    public abstract double calculateFee(AllowancePolicy policy, boolean withinFreeAllowance);
    public abstract void validate(AllowancePolicy policy) throws BaggageRejectedException;

    // ------------- Trackable implementation -------------
    @Override
    public String getTrackingId() { return tagNumber; }

    @Override
    public BaggageStatus getStatus() { return status; }

    @Override
    public void updateStatus(BaggageStatus newStatus, String location) {
        this.status = newStatus;
        trackingHistory.add(LocalDateTime.now().format(TIME_FMT) + "  |  " + newStatus.getDisplayName() + "  |  " + location);
    }

    @Override
    public void printTrackingHistory() {
        ConsoleUI.subHeader("Tracking History - " + tagNumber);
        for (int i = 0; i < trackingHistory.size(); i++) {
            String marker = (i == trackingHistory.size() - 1) ? ConsoleUI.color(ConsoleUI.GREEN, " >> ") : "    ";
            System.out.println(marker + trackingHistory.get(i));
        }
    }

    // ------------- Printable implementation -------------
    @Override
    public void printDetails() {
        System.out.println("   Tag       : " + ConsoleUI.color(ConsoleUI.YELLOW, tagNumber) + "   Type: " + getBaggageType());
        System.out.println("   Weight    : " + weightKg + " kg" + (isHeavy() ? ConsoleUI.color(ConsoleUI.RED, "  [HEAVY]") : "")
                + "    Size: " + getDimensionsText() + " cm (" + getLinearSize() + " cm)");
        System.out.println("   Status    : " + status.getDisplayName() + "    Owner PNR: " + ownerPnr);
        System.out.println("   Fee       : " + ConsoleUI.money(feeCharged) + "  -> " + feeBreakdown);
    }

    /** One row for tables. */
    public String toTableRow(int index) {
        return String.format("  %-3d %-10s %-22s %6.1f %-11s %-22s %9s",
                index, tagNumber, ConsoleUI.pad(getBaggageType(), 22), weightKg, getDimensionsText(),
                ConsoleUI.pad(status.getDisplayName(), 22), ConsoleUI.money(feeCharged));
    }
}

/* ------------------------------------------------------------------------------------ */
class CabinBaggage extends Baggage {
    public static final double ABSOLUTE_CABIN_MAX_KG = 23.0;
    public static final double PERSONAL_ITEM_MAX_KG  = 5.0;

    private final boolean personalItem;

    // [CONSTRUCTOR OVERLOADING] x3
    public CabinBaggage(double weightKg) {
        this(weightKg, 55, 40, 23, false);
    }

    public CabinBaggage(double weightKg, int l, int w, int h) {
        this(weightKg, l, w, h, false);
    }

    public CabinBaggage(double weightKg, int l, int w, int h, boolean personalItem) {
        super(weightKg, l, w, h);                       // calls the abstract parent's constructor
        this.personalItem = personalItem;
    }

    public boolean isPersonalItem() { return personalItem; }

    @Override
    public String getBaggageType() { return personalItem ? "Personal Item" : "Cabin Bag"; }

    @Override
    public boolean countsTowardPieceAllowance() { return false; }   // cabin bags never use checked pieces

    @Override
    public void validate(AllowancePolicy policy) throws BaggageRejectedException {
        int[] d = getSortedDimensions();               // d[0] smallest ... d[2] largest
        if (personalItem) {
            if (d[2] > 40 || d[1] > 30 || d[0] > 15) {
                throw new BaggageRejectedException("Personal item must fit under the seat (40x30x15 cm).");
            }
            if (getWeightKg() > PERSONAL_ITEM_MAX_KG) {
                throw new BaggageRejectedException("Personal item cannot be heavier than " + PERSONAL_ITEM_MAX_KG + " kg.");
            }
        } else {
            if (d[2] > AllowancePolicy.CABIN_L || d[1] > AllowancePolicy.CABIN_W || d[0] > AllowancePolicy.CABIN_H) {
                throw new BaggageRejectedException("Bag is larger than cabin size 55x40x23 cm. Please add it as a CHECKED bag.");
            }
            if (getWeightKg() > ABSOLUTE_CABIN_MAX_KG) {
                throw new BaggageRejectedException("Cabin bag is too heavy for the overhead bin (max " + ABSOLUTE_CABIN_MAX_KG + " kg).");
            }
        }
    }

    @Override
    public double calculateFee(AllowancePolicy policy, boolean withinFreeAllowance) {   // [POLYMORPHISM]
        if (personalItem) {
            setFeeDetails(0, "Free personal item");
            return 0;
        }
        if (getWeightKg() > policy.getCabinWeightLimit()) {
            double fee = policy.getCabinOverweightFee();
            setFeeDetails(fee, String.format("Cabin overweight (%.1f > %.1f kg) gate-check fee %s",
                    getWeightKg(), policy.getCabinWeightLimit(), ConsoleUI.money(fee)));
            return fee;
        }
        setFeeDetails(0, "Within cabin allowance");
        return 0;
    }
}

/* ------------------------------------------------------------------------------------ */
class CheckedBaggage extends Baggage {
    private String description;

    // [CONSTRUCTOR OVERLOADING] x3
    public CheckedBaggage(double weightKg) {
        this(weightKg, 75, 50, 30);                         // standard suitcase = 155 cm
    }

    public CheckedBaggage(double weightKg, int l, int w, int h) {
        this(weightKg, l, w, h, "Suitcase");
    }

    public CheckedBaggage(double weightKg, int l, int w, int h, String description) {
        super(weightKg, l, w, h);
        this.description = (description == null || description.trim().isEmpty()) ? "Suitcase" : description.trim();
    }

    public String getDescription() { return description; }

    @Override
    public String getBaggageType() { return "Checked Bag"; }

    @Override
    public boolean countsTowardPieceAllowance() { return true; }

    @Override
    public void validate(AllowancePolicy policy) throws BaggageRejectedException {
        if (getWeightKg() > AllowancePolicy.MAX_PIECE_WEIGHT) {
            throw new BaggageRejectedException("A single bag cannot exceed " + AllowancePolicy.MAX_PIECE_WEIGHT
                    + " kg (handler safety rule). Please repack into two bags or send as cargo.");
        }
        if (getLinearSize() > AllowancePolicy.MAX_LINEAR_CM) {
            throw new BaggageRejectedException("Bag size " + getLinearSize() + " cm exceeds the absolute limit of "
                    + AllowancePolicy.MAX_LINEAR_CM + " cm. It must be shipped as cargo.");
        }
    }

    @Override
    public double calculateFee(AllowancePolicy policy, boolean withinFreeAllowance) {   // [POLYMORPHISM]
        double fee = 0;
        StringBuilder sb = new StringBuilder();

        if (!withinFreeAllowance) {
            fee += policy.getExcessPieceFee();
            sb.append("Extra piece ").append(ConsoleUI.money(policy.getExcessPieceFee()));
        }
        double overKg = getWeightKg() - policy.getWeightPerPiece();
        if (overKg > 0) {
            int chargeableKg = (int) Math.ceil(overKg);
            double cost = chargeableKg * policy.getOverweightFeePerKg();
            fee += cost;
            if (sb.length() > 0) sb.append(" + ");
            sb.append("Overweight ").append(chargeableKg).append("kg x ")
              .append(ConsoleUI.money(policy.getOverweightFeePerKg())).append(" = ").append(ConsoleUI.money(cost));
        }
        if (getLinearSize() > AllowancePolicy.STANDARD_LINEAR_CM) {
            fee += policy.getOversizeFee();
            if (sb.length() > 0) sb.append(" + ");
            sb.append("Oversize ").append(ConsoleUI.money(policy.getOversizeFee()));
        }
        if (sb.length() == 0) sb.append("Included in free allowance");
        setFeeDetails(fee, sb.toString());
        return fee;
    }
}

/* ------------------------------------------------------------------------------------
 *  SpecialBaggage -> MULTILEVEL INHERITANCE  (Baggage -> CheckedBaggage -> SpecialBaggage)
 * ------------------------------------------------------------------------------------ */
class SpecialBaggage extends CheckedBaggage {
    private final SpecialItemType itemType;

    public SpecialBaggage(SpecialItemType itemType, double weightKg) {
        this(itemType, weightKg, 100, 40, 30);
    }

    public SpecialBaggage(SpecialItemType itemType, double weightKg, int l, int w, int h) {
        super(weightKg, l, w, h, itemType.getDisplayName());
        this.itemType = itemType;
    }

    public SpecialItemType getItemType() { return itemType; }

    @Override
    public String getBaggageType() { return "Special: " + itemType.name().replace('_', ' '); }

    @Override
    public boolean countsTowardPieceAllowance() { return itemType.isCountsAsPiece(); }

    @Override
    public void validate(AllowancePolicy policy) throws BaggageRejectedException {
        if (itemType.isExemptFromLimits()) return;           // wheelchairs & strollers are always accepted
        if (itemType == SpecialItemType.PET_IN_HOLD && getWeightKg() > 45) {
            throw new BaggageRejectedException("Pet + kennel over 45 kg must travel as cargo.");
        }
        if (itemType == SpecialItemType.PET_IN_HOLD) return; // pets have their own limit
        super.validate(policy);                              // reuse parent rules
    }

    @Override
    public double calculateFee(AllowancePolicy policy, boolean withinFreeAllowance) {   // [POLYMORPHISM]
        if (itemType.isExemptFromLimits()) {
            setFeeDetails(0, "Free of charge (exempt item)");
            return 0;
        }
        double base = 0;
        String breakdown = "";
        if (itemType != SpecialItemType.PET_IN_HOLD) {
            base = super.calculateFee(policy, withinFreeAllowance);    // parent's logic first
            breakdown = getFeeBreakdown() + " + ";
        }
        double total = base + itemType.getHandlingFee();
        setFeeDetails(total, breakdown + "Special handling " + ConsoleUI.money(itemType.getHandlingFee()));
        return total;
    }
}

/* =====================================================================================
 *  SECTION 9 : SEAT  and  FLIGHT
 * ===================================================================================== */
class Seat {
    private final int row;
    private final char letter;
    private final TravelClass seatClass;
    private Passenger occupant;

    public Seat(int row, char letter, TravelClass seatClass) {
        this.row = row;
        this.letter = letter;
        this.seatClass = seatClass;
    }

    public int getRow()                { return row; }
    public char getLetter()            { return letter; }
    public TravelClass getSeatClass()  { return seatClass; }
    public Passenger getOccupant()     { return occupant; }
    public boolean isAvailable()       { return occupant == null; }
    public String getSeatNumber()      { return row + "" + letter; }

    public boolean isWindow() { return letter == 'A' || letter == 'F'; }

    public String getPosition() {
        if (isWindow()) return "Window";
        if (letter == 'C' || letter == 'D') return "Aisle";
        return "Middle";
    }

    public void assign(Passenger passenger) {
        if (!isAvailable()) throw new IllegalStateException("Seat " + getSeatNumber() + " is already taken.");
        this.occupant = passenger;
    }

    public void release() { this.occupant = null; }
}

class Flight implements Printable {
    private static final char[] ALL_LETTERS  = {'A', 'B', 'C', 'D', 'E', 'F'};
    private static final char[] WIDE_LETTERS = {'A', 'C', 'D', 'F'};       // wider premium seats
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);
    public static final DateTimeFormatter TIME_ONLY = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
    public static final DateTimeFormatter DATE_ONLY = DateTimeFormatter.ofPattern("ddMMMyy", Locale.ENGLISH);
    private static final int FIRST_ECONOMY_ROW = 9;

    private final String flightNumber;
    private final String originCode, originCity;
    private final String destinationCode, destinationCity;
    private LocalDateTime departureTime;
    private String gate;
    private final String aircraftType;
    private final boolean international;
    private final int totalRows;
    private FlightStatus status;
    private int currentBoardingGroup;
    private int checkInCounter;
    private final ArrayList<Seat> seats = new ArrayList<>();             // [ARRAYLIST]
    private final ArrayList<Passenger> passengers = new ArrayList<>();   // [ARRAYLIST]

    // [CONSTRUCTOR OVERLOADING] #1 - minimal (domestic, 4h from now, gate TBA)
    public Flight(String flightNumber, String originCode, String originCity, String destinationCode, String destinationCity) {
        this(flightNumber, originCode, originCity, destinationCode, destinationCity,
             LocalDateTime.now().plusHours(4).withSecond(0).withNano(0), "TBA", false);
    }

    // [CONSTRUCTOR OVERLOADING] #2 - default aircraft
    public Flight(String flightNumber, String originCode, String originCity, String destinationCode, String destinationCity,
                  LocalDateTime departureTime, String gate, boolean international) {
        this(flightNumber, originCode, originCity, destinationCode, destinationCity,
             departureTime, gate, international, "Airbus A320neo", 20);
    }

    // [CONSTRUCTOR OVERLOADING] #3 - full
    public Flight(String flightNumber, String originCode, String originCity, String destinationCode, String destinationCity,
                  LocalDateTime departureTime, String gate, boolean international, String aircraftType, int totalRows) {
        if (totalRows < 12 || totalRows > 40) throw new IllegalArgumentException("Rows must be between 12 and 40.");
        this.flightNumber = flightNumber.toUpperCase();
        this.originCode = originCode.toUpperCase();
        this.originCity = originCity;
        this.destinationCode = destinationCode.toUpperCase();
        this.destinationCity = destinationCity;
        this.departureTime = departureTime;
        this.gate = gate;
        this.international = international;
        this.aircraftType = aircraftType;
        this.totalRows = totalRows;
        this.status = FlightStatus.SCHEDULED;
        buildSeatMap();
    }

    private void buildSeatMap() {
        for (int r = 1; r <= totalRows; r++) {
            TravelClass c = getClassForRow(r);
            char[] letters = (c == TravelClass.FIRST || c == TravelClass.BUSINESS) ? WIDE_LETTERS : ALL_LETTERS;
            for (char l : letters) seats.add(new Seat(r, l, c));
        }
    }

    public static TravelClass getClassForRow(int row) {
        if (row <= 2) return TravelClass.FIRST;
        if (row <= 5) return TravelClass.BUSINESS;
        if (row <= 8) return TravelClass.PREMIUM_ECONOMY;
        return TravelClass.ECONOMY;
    }

    public boolean isRearEconomyRow(int row) {
        return row >= FIRST_ECONOMY_ROW && row > (FIRST_ECONOMY_ROW + totalRows) / 2;
    }

    // ---------------- getters / setters ----------------
    public String getFlightNumber()        { return flightNumber; }
    public String getOriginCode()          { return originCode; }
    public String getOriginCity()          { return originCity; }
    public String getDestinationCode()     { return destinationCode; }
    public String getDestinationCity()     { return destinationCity; }
    public LocalDateTime getDepartureTime(){ return departureTime; }
    public String getGate()                { return gate; }
    public String getAircraftType()        { return aircraftType; }
    public boolean isInternational()       { return international; }
    public int getTotalRows()              { return totalRows; }
    public FlightStatus getStatus()        { return status; }
    public int getCurrentBoardingGroup()   { return currentBoardingGroup; }
    public ArrayList<Passenger> getPassengers() { return new ArrayList<>(passengers); }
    public String getRoute()               { return originCode + " -> " + destinationCode; }

    public void setGate(String gate) {
        if (gate == null || !gate.trim().matches("[A-Za-z0-9]{1,4}")) throw new IllegalArgumentException("Gate must be 1-4 letters/digits.");
        this.gate = gate.trim().toUpperCase();
    }

    public void setStatus(FlightStatus status) {
        this.status = status;
        if (status == FlightStatus.BOARDING && currentBoardingGroup == 0) currentBoardingGroup = 1;
    }

    public void delay(int minutes) {
        departureTime = departureTime.plusMinutes(minutes);
        status = FlightStatus.DELAYED;
    }

    public boolean callNextGroup() {
        if (currentBoardingGroup >= Boardable.MAX_GROUPS) return false;
        currentBoardingGroup++;
        return true;
    }

    public LocalDateTime getBoardingTime()  { return departureTime.minusMinutes(international ? 50 : 35); }
    public LocalDateTime getGateCloseTime() { return departureTime.minusMinutes(15); }

    public int nextCheckInSequence() { return ++checkInCounter; }

    // ---------------- seats  ([METHOD OVERLOADING] findSeat) ----------------
    public Seat findSeat(String seatNumber) {
        for (Seat s : seats) if (s.getSeatNumber().equalsIgnoreCase(seatNumber.trim())) return s;
        return null;
    }

    public Seat findSeat(int row, char letter) {
        for (Seat s : seats) if (s.getRow() == row && s.getLetter() == letter) return s;
        return null;
    }

    public int countAvailableSeats(TravelClass travelClass) {
        int count = 0;
        for (Seat s : seats) if (s.getSeatClass() == travelClass && s.isAvailable()) count++;
        return count;
    }

    public int countSeats(TravelClass travelClass) {
        int count = 0;
        for (Seat s : seats) if (s.getSeatClass() == travelClass) count++;
        return count;
    }

    public Seat autoAssignSeat(TravelClass travelClass, boolean preferWindow) {
        if (preferWindow) {
            for (Seat s : seats) if (s.getSeatClass() == travelClass && s.isAvailable() && s.isWindow()) return s;
        }
        for (Seat s : seats) if (s.getSeatClass() == travelClass && s.isAvailable()) return s;
        return null;
    }

    // [METHOD OVERLOADING] printSeatMap() / printSeatMap(Passenger)
    public void printSeatMap() {
        printSeatMap(null);
    }

    public void printSeatMap(Passenger highlight) {
        ConsoleUI.subHeader("Seat Map - " + flightNumber + " (" + aircraftType + ")");
        System.out.println(ConsoleUI.repeat(' ', 12) + " A   B   C     D   E   F");
        TravelClass lastClass = null;
        for (int r = 1; r <= totalRows; r++) {
            TravelClass c = getClassForRow(r);
            if (c != lastClass) {
                System.out.println(ConsoleUI.color(ConsoleUI.PURPLE, "   ---- " + c.getDisplayName().toUpperCase() + " ----"));
                lastClass = c;
            }
            StringBuilder sb = new StringBuilder(String.format("   Row %2d   ", r));
            for (char l : ALL_LETTERS) {
                Seat s = findSeat(r, l);
                if (s == null) {
                    sb.append("    ");
                } else if (highlight != null && s.getOccupant() == highlight) {
                    sb.append(ConsoleUI.color(ConsoleUI.YELLOW + ConsoleUI.BOLD, "[*]")).append(' ');
                } else if (s.isAvailable()) {
                    sb.append(ConsoleUI.color(classColor(c), "[ ]")).append(' ');
                } else {
                    sb.append(ConsoleUI.color(ConsoleUI.RED, "[X]")).append(' ');
                }
                if (l == 'C') sb.append("  ");
            }
            if (r == 1 || r == totalRows) sb.append(ConsoleUI.color(ConsoleUI.GRAY, r == 1 ? "  <- FRONT" : "  <- REAR"));
            System.out.println(sb);
        }
        System.out.println();
        System.out.println("   Legend: [ ] available   " + ConsoleUI.color(ConsoleUI.RED, "[X]") + " occupied   "
                + ConsoleUI.color(ConsoleUI.YELLOW, "[*]") + " your seat   A/F = window, C/D = aisle");
    }

    private String classColor(TravelClass c) {
        switch (c) {
            case FIRST:           return ConsoleUI.YELLOW;
            case BUSINESS:        return ConsoleUI.PURPLE;
            case PREMIUM_ECONOMY: return ConsoleUI.BLUE;
            default:              return ConsoleUI.GREEN;
        }
    }

    // ---------------- passengers ----------------
    public void addPassenger(Passenger p) {
        passengers.add(p);
        p.setFlight(this);
    }

    public void removePassenger(Passenger p) {
        if (p.getSeat() != null) p.getSeat().release();
        p.setSeat(null);
        passengers.remove(p);
    }

    public Passenger findPassengerByPnr(String pnr) {
        for (Passenger p : passengers) if (p.getPnr().equalsIgnoreCase(pnr.trim())) return p;
        return null;
    }

    public Passenger findPassengerByPassport(String passport) {
        for (Passenger p : passengers) if (p.getPassportNumber().equalsIgnoreCase(passport.trim())) return p;
        return null;
    }

    // ---------------- statistics ----------------
    public int getBookedCount() { return passengers.size(); }

    public int getCheckedInCount() {
        int count = 0;
        for (Passenger p : passengers) if (p.isCheckedIn()) count++;
        return count;
    }

    public int getBoardedCount() {
        int count = 0;
        for (Passenger p : passengers) if (p.isBoarded()) count++;
        return count;
    }

    public int getTotalCheckedBags() {
        int count = 0;
        for (Passenger p : passengers) count += p.getCheckedBagCount();
        return count;
    }

    public double getTotalCheckedWeight() {
        double total = 0;
        for (Passenger p : passengers) total += p.getTotalCheckedWeight();
        return total;
    }

    public double getTotalFees() {
        double total = 0;
        for (Passenger p : passengers) total += p.getTotalBaggageFees();
        return total;
    }

    public double getTotalCollected() {
        double total = 0;
        for (Passenger p : passengers) total += p.getAmountPaid();
        return total;
    }

    public double getLoadFactor() {
        int occupied = 0;
        for (Seat s : seats) if (!s.isAvailable()) occupied++;
        return seats.isEmpty() ? 0 : occupied * 100.0 / seats.size();
    }

    @Override
    public void printDetails() {
        ConsoleUI.subHeader("Flight " + flightNumber);
        System.out.println("   Route        : " + originCity + " (" + originCode + ")  ->  " + destinationCity + " (" + destinationCode + ")");
        System.out.println("   Type         : " + (international ? "International" : "Domestic") + "     Aircraft: " + aircraftType + " (" + seats.size() + " seats)");
        System.out.println("   Departure    : " + departureTime.format(DATE_TIME) + "     Gate: " + gate);
        System.out.println("   Boarding     : " + getBoardingTime().format(TIME_ONLY) + "     Gate closes: " + getGateCloseTime().format(TIME_ONLY));
        System.out.println("   Status       : " + status.colored()
                + (status.isBoardingOpen() ? "   (now boarding up to Group " + currentBoardingGroup + ")" : ""));
        System.out.println("   Passengers   : " + getBookedCount() + " booked, " + getCheckedInCount() + " checked-in, " + getBoardedCount() + " on board");
        System.out.println("   Load factor  : " + ConsoleUI.progressBar(getLoadFactor(), 30));
        System.out.println("   Checked bags : " + getTotalCheckedBags() + " bags, " + String.format("%.1f", getTotalCheckedWeight()) + " kg in hold");
        System.out.println("   Seats free   : F " + countAvailableSeats(TravelClass.FIRST) + " | J " + countAvailableSeats(TravelClass.BUSINESS)
                + " | W " + countAvailableSeats(TravelClass.PREMIUM_ECONOMY) + " | Y " + countAvailableSeats(TravelClass.ECONOMY));
    }

    public void printManifest() {
        ConsoleUI.subHeader("Passenger Manifest - " + flightNumber + " " + getRoute());
        if (passengers.isEmpty()) {
            ConsoleUI.info("No passengers booked on this flight.");
            return;
        }
        System.out.println(ConsoleUI.color(ConsoleUI.BOLD, String.format("  %-7s %-20s %-5s %-5s %-3s %-12s %-5s %9s",
                "PNR", "NAME", "CLASS", "SEAT", "GRP", "STATUS", "BAGS", "DUE")));
        ConsoleUI.line('-');
        for (Passenger p : passengers) {
            String st = p.isBoarded() ? "ON BOARD" : (p.isCheckedIn() ? "CHECKED-IN" : "BOOKED");
            String row = String.format("  %-7s %-20s %-5s %-5s %-3d %-12s %-5d %9s",
                    p.getPnr(), ConsoleUI.pad(p.getFullName(), 20), p.getTravelClass().getFareCode(),
                    p.getSeat() == null ? "--" : p.getSeat().getSeatNumber(), p.getBoardingGroup(), st,
                    p.getCheckedBagCount(), ConsoleUI.money(Math.max(0, p.getBalanceDue())));
            String colour = p.isBoarded() ? ConsoleUI.GREEN : (p.isCheckedIn() ? ConsoleUI.WHITE : ConsoleUI.GRAY);
            System.out.println(ConsoleUI.color(colour, row));
        }
        ConsoleUI.line('-');
        System.out.println("  Total: " + getBookedCount() + " booked | " + getCheckedInCount() + " checked-in | " + getBoardedCount() + " on board");
    }
}

/* =====================================================================================
 *  SECTION 10 : PAYMENTS   [ABSTRACTION] [INHERITANCE] [POLYMORPHISM] [INTERFACE]
 *  Template Method pattern: processPayment() is final and calls abstract authorize()
 * ===================================================================================== */
abstract class Payment implements PaymentProcessor, Printable {
    private static int transactionCounter = 7000;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm:ss", Locale.ENGLISH);

    private final String transactionId;
    private final String pnr;
    private final String passengerName;
    private double amount;
    private boolean successful;
    private LocalDateTime timestamp = LocalDateTime.now();
    private String failureReason = "";

    protected Payment(String pnr, String passengerName) {
        transactionCounter++;
        this.transactionId = "TXN" + transactionCounter;
        this.pnr = pnr;
        this.passengerName = passengerName;
    }

    public String getTransactionId()  { return transactionId; }
    public String getPnr()            { return pnr; }
    public double getAmount()         { return amount; }
    public boolean isSuccessful()     { return successful; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getFailureReason()  { return failureReason; }

    protected void setFailureReason(String reason) { this.failureReason = reason; }

    @Override
    public final boolean processPayment(double amount) {        // final -> children cannot change the flow
        if (amount <= 0) {
            failureReason = "Amount must be positive.";
            return false;
        }
        this.amount = amount;
        this.timestamp = LocalDateTime.now();
        ConsoleUI.loading("Contacting " + getMethodName() + " gateway");
        successful = authorize();                                // each child decides how
        return successful;
    }

    /** [ABSTRACTION] each payment type authorizes differently */
    protected abstract boolean authorize();

    /** Extra line shown on the receipt (masked card number, change etc.) */
    protected abstract String getPaymentReference();

    @Override
    public abstract String getMethodName();

    @Override
    public void printDetails() { printReceipt(); }

    // [METHOD OVERLOADING]
    public void printReceipt() { printReceipt(true); }

    public void printReceipt(boolean detailed) {
        System.out.println();
        ConsoleUI.boxDouble();
        ConsoleUI.boxRow(ConsoleUI.center(AirlineSystem.AIRLINE_NAME.toUpperCase() + " - PAYMENT RECEIPT", ConsoleUI.WIDTH - 4), ConsoleUI.YELLOW);
        ConsoleUI.boxTop();
        ConsoleUI.boxRow("Transaction : " + transactionId + "        Date: " + timestamp.format(FMT));
        ConsoleUI.boxRow("Passenger   : " + passengerName + "  (PNR " + pnr + ")");
        ConsoleUI.boxRow("Description : Excess / special baggage fees");
        ConsoleUI.boxRow("Method      : " + getMethodName());
        if (detailed) ConsoleUI.boxRow("Reference   : " + getPaymentReference());
        ConsoleUI.boxRow("Amount      : " + ConsoleUI.money(amount));
        ConsoleUI.boxRow("Status      : " + (successful ? "APPROVED" : "DECLINED - " + failureReason), successful ? ConsoleUI.GREEN : ConsoleUI.RED);
        ConsoleUI.boxDouble();
    }
}

class CashPayment extends Payment {
    private final double cashTendered;
    private double change;

    public CashPayment(String pnr, String name, double cashTendered) {
        super(pnr, name);
        this.cashTendered = cashTendered;
    }

    @Override
    protected boolean authorize() {
        if (cashTendered < getAmount()) {
            setFailureReason("Insufficient cash. Short by " + ConsoleUI.money(getAmount() - cashTendered));
            return false;
        }
        change = cashTendered - getAmount();
        return true;
    }

    @Override public String getMethodName() { return "Cash"; }

    @Override
    protected String getPaymentReference() {
        return "Tendered " + ConsoleUI.money(cashTendered) + ", change returned " + ConsoleUI.money(change);
    }
}

class CardPayment extends Payment {
    private final String cardNumber;
    private final String cardHolder;
    private final String expiry;
    private final String cvv;

    public CardPayment(String pnr, String name, String cardNumber, String cardHolder, String expiry, String cvv) {
        super(pnr, name);
        this.cardNumber = cardNumber.replaceAll("[\\s-]", "");
        this.cardHolder = cardHolder;
        this.expiry = expiry;
        this.cvv = cvv;
    }

    /** Luhn algorithm - the real check digit algorithm used by all bank cards. */
    public static boolean passesLuhn(String number) {
        int sum = 0;
        boolean doubleIt = false;
        for (int i = number.length() - 1; i >= 0; i--) {
            int digit = number.charAt(i) - '0';
            if (doubleIt) {
                digit *= 2;
                if (digit > 9) digit -= 9;
            }
            sum += digit;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }

    @Override
    protected boolean authorize() {
        if (!cardNumber.matches("[0-9]{16}")) {
            setFailureReason("Card number must have 16 digits.");
            return false;
        }
        if (!passesLuhn(cardNumber)) {
            setFailureReason("Invalid card number (failed Luhn check).");
            return false;
        }
        try {
            YearMonth exp = YearMonth.parse(expiry, DateTimeFormatter.ofPattern("MM/yy"));
            if (exp.isBefore(YearMonth.now())) {
                setFailureReason("Card expired.");
                return false;
            }
        } catch (DateTimeParseException e) {                      // [EXCEPTION HANDLING]
            setFailureReason("Expiry must be in MM/YY format.");
            return false;
        }
        if (!cvv.matches("[0-9]{3}")) {
            setFailureReason("CVV must be 3 digits.");
            return false;
        }
        return true;
    }

    private String getBrand() {
        if (cardNumber.startsWith("4")) return "VISA";
        if (cardNumber.startsWith("5")) return "MasterCard";
        if (cardNumber.startsWith("3")) return "AMEX";
        return "Card";
    }

    @Override public String getMethodName() { return "Card (" + getBrand() + ")"; }

    @Override
    protected String getPaymentReference() {
        String last4 = cardNumber.length() >= 4 ? cardNumber.substring(cardNumber.length() - 4) : cardNumber;
        return "**** **** **** " + last4 + "  (" + cardHolder.toUpperCase() + ")";
    }
}

class MobileWalletPayment extends Payment {
    private final String provider;
    private final String walletNumber;
    private final String pin;

    public MobileWalletPayment(String pnr, String name, String provider, String walletNumber, String pin) {
        super(pnr, name);
        this.provider = provider;
        this.walletNumber = walletNumber;
        this.pin = pin;
    }

    @Override
    protected boolean authorize() {
        if (!walletNumber.matches("01[3-9][0-9]{8}")) {
            setFailureReason("Wallet number must be a valid 11-digit mobile number (01XXXXXXXXX).");
            return false;
        }
        if (!pin.matches("[0-9]{4,5}")) {
            setFailureReason("PIN must be 4-5 digits.");
            return false;
        }
        return true;
    }

    @Override public String getMethodName() { return provider + " Wallet"; }

    @Override
    protected String getPaymentReference() {
        if (walletNumber.length() < 11) return "Wallet " + walletNumber;
        return "Wallet " + walletNumber.substring(0, 3) + "*****" + walletNumber.substring(8);
    }
}

/* =====================================================================================
 *  SECTION 11 : AIRLINE SYSTEM  (the controller - holds all data & menus)
 * ===================================================================================== */
class AirlineSystem {
    public static final String AIRLINE_NAME = "SkyLink Airways";
    private static final String PNR_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final ArrayList<Flight> flights = new ArrayList<>();          // [ARRAYLIST]
    private final ArrayList<Staff> staffMembers = new ArrayList<>();
    private final ArrayList<Payment> payments = new ArrayList<>();
    private final Random random = new Random();
    private Staff currentStaff;
    private int rejectedBagCount;

    public AirlineSystem() {                                               // [CONSTRUCTOR]
        loadSampleData();
    }

    /* ---------------------------------------------------------------
     *  MAIN LOOP
     * --------------------------------------------------------------- */
    public void start() {
        ConsoleUI.clearScreen();
        ConsoleUI.banner();
        ConsoleUI.loading("Loading flight schedule");
        ConsoleUI.loading("Initializing baggage reconciliation system");
        ConsoleUI.loading("Connecting payment gateways");
        showDemoHints();
        InputHelper.pause();

        boolean running = true;
        while (running) {
            ConsoleUI.clearScreen();
            ConsoleUI.banner();
            System.out.println("  " + ConsoleUI.color(ConsoleUI.GRAY, "Now: " + LocalDateTime.now().format(Flight.DATE_TIME)
                    + "   |   Flights: " + flights.size()
                    + "   |   Staff: " + (currentStaff == null ? "not logged in" : currentStaff.getFullName() + " (" + currentStaff.getRole() + ")")));
            String[] options = {
                "Passenger Services     (Book / Check-in / Baggage / Boarding pass)",
                "Gate & Boarding Control  " + ConsoleUI.color(ConsoleUI.GRAY, "(staff login)"),
                "Baggage Services & Tracking",
                "Flight Information Display (FIDS)",
                "Baggage Allowance Rules & Fee Calculator",
                "Admin Panel  " + ConsoleUI.color(ConsoleUI.GRAY, "(admin login)"),
                "Settings / About / Logout"
            };
            ConsoleUI.printMenu("Main Menu", options, "Exit");
            int choice = InputHelper.readChoice(options.length);
            switch (choice) {
                case 1: passengerMenu(); break;
                case 2: gateMenu(); break;
                case 3: baggageServicesMenu(); break;
                case 4: flightInformationDisplay(); break;
                case 5: allowanceCenter(); break;
                case 6: adminMenu(); break;
                case 7: settingsMenu(); break;
                case 0: running = !InputHelper.readYesNo("Are you sure you want to exit"); break;
                default: ConsoleUI.error("Invalid choice.");
            }
        }
        ConsoleUI.header("Thank you for flying " + AIRLINE_NAME);
        System.out.println(ConsoleUI.center("Have a safe journey!", ConsoleUI.WIDTH));
        System.out.println();
    }

    private void showDemoHints() {
        ConsoleUI.subHeader("Demo data loaded - use these to test");
        System.out.println("   Staff logins : " + ConsoleUI.color(ConsoleUI.YELLOW, "admin / admin123") + "  |  "
                + ConsoleUI.color(ConsoleUI.YELLOW, "gate / gate123") + "  |  " + ConsoleUI.color(ConsoleUI.YELLOW, "bag / bag123"));
        System.out.println("   Sample PNRs  : " + ConsoleUI.color(ConsoleUI.YELLOW, "RHM101") + " (SL101 checked-in)     "
                + ConsoleUI.color(ConsoleUI.YELLOW, "TNV101") + " (SL101 not checked-in)");
        System.out.println("                  " + ConsoleUI.color(ConsoleUI.YELLOW, "NSJ404") + " (SL404 boarding, unpaid fee) "
                + ConsoleUI.color(ConsoleUI.YELLOW, "KRM404") + " (SL404 group 3)");
        System.out.println("   Passports    : RHM101=BD1234567  TNV101=BF1122334  NSJ404=BG5566778  KRM404=BH9988776");
        System.out.println("   Test card    : " + ConsoleUI.color(ConsoleUI.YELLOW, "4111 1111 1111 1111") + "  exp 12/30  cvv 123");
        System.out.println("   Wallet       : any number like 01711223344, PIN 12345");
    }

    /* ===============================================================
     *  1. PASSENGER SERVICES
     * =============================================================== */
    private void passengerMenu() {
        String[] options = {
            "Book a new ticket",
            "Online check-in & seat selection",
            "Add baggage (cabin / checked / special)",
            "Remove a bag",
            "View baggage & fee summary",
            "Pay outstanding baggage fees",
            "Print boarding pass",
            "Print baggage tags",
            "View / manage my booking",
            "Cancel booking"
        };
        while (true) {
            ConsoleUI.printMenu("Passenger Services", options, "Back to main menu");
            int choice = InputHelper.readChoice(options.length);
            if (choice == 0) return;
            switch (choice) {
                case 1: bookTicket(); break;
                case 2: onlineCheckIn(); break;
                case 3: {
                    ConsoleUI.header("Add Baggage");
                    Passenger p = askForBooking();
                    if (p != null) addBaggageFlow(p);
                    break;
                }
                case 4: removeBaggage(); break;
                case 5: {
                    ConsoleUI.header("Baggage & Fee Summary");
                    Passenger p = askForBooking();
                    if (p != null) printBaggageSummary(p);
                    break;
                }
                case 6: {
                    ConsoleUI.header("Pay Baggage Fees");
                    Passenger p = askForBooking();
                    if (p != null) payFees(p);
                    break;
                }
                case 7: {
                    ConsoleUI.header("Boarding Pass");
                    Passenger p = askForBooking();
                    if (p != null) printBoardingPass(p);
                    break;
                }
                case 8: {
                    ConsoleUI.header("Baggage Tags");
                    Passenger p = askForBooking();
                    if (p != null) printBaggageTags(p);
                    break;
                }
                case 9: manageBooking(); break;
                case 10: cancelBooking(); break;
                default: ConsoleUI.error("Invalid choice.");
            }
            InputHelper.pause();
        }
    }

    // ---------- [METHOD OVERLOADING] findPassenger by PNR or by flight + passport ----------
    public Passenger findPassenger(String pnr) {
        for (Flight f : flights) {
            Passenger p = f.findPassengerByPnr(pnr);
            if (p != null) return p;
        }
        return null;
    }

    public Passenger findPassenger(String flightNumber, String passportNumber) {
        Flight f = findFlight(flightNumber);
        return f == null ? null : f.findPassengerByPassport(passportNumber);
    }

    public Flight findFlight(String flightNumber) {
        for (Flight f : flights) if (f.getFlightNumber().equalsIgnoreCase(flightNumber.trim())) return f;
        return null;
    }

    private Passenger askForBooking() {
        String pnr = InputHelper.readString("Enter your PNR / booking reference (0 = cancel)").toUpperCase();
        if (pnr.equals("0")) return null;
        Passenger p = findPassenger(pnr);
        if (p != null) {
            ConsoleUI.success("Booking found: " + p.getFullName() + " | " + p.getFlight().getFlightNumber() + " " + p.getFlight().getRoute());
            return p;
        }
        ConsoleUI.error("No booking found with PNR '" + pnr + "'.");
        if (InputHelper.readYesNo("Search by flight number + passport instead")) {
            String flightNo = InputHelper.readString("Flight number (e.g. SL101)");
            String passport = InputHelper.readString("Passport / NID number");
            p = findPassenger(flightNo, passport);                     // overloaded version
            if (p != null) {
                ConsoleUI.success("Booking found! Your PNR is " + ConsoleUI.color(ConsoleUI.YELLOW, p.getPnr()));
                return p;
            }
            ConsoleUI.error("No booking found for that flight and passport.");
        }
        return null;
    }

    private String generatePnr() {
        while (true) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6; i++) sb.append(PNR_CHARS.charAt(random.nextInt(PNR_CHARS.length())));
            if (findPassenger(sb.toString()) == null) return sb.toString();
        }
    }

    /** Lists flights and lets the user pick one. Returns null if cancelled. */
    private Flight selectFlight(String title, boolean onlyBookable) {
        ArrayList<Flight> list = new ArrayList<>();
        for (Flight f : flights) {
            if (!onlyBookable || f.getStatus().isCheckInAllowed()) list.add(f);
        }
        if (list.isEmpty()) {
            ConsoleUI.warning("No flights available.");
            return null;
        }
        ConsoleUI.subHeader(title);
        System.out.println(ConsoleUI.color(ConsoleUI.BOLD, String.format("   %-4s %-7s %-26s %-18s %-6s %-14s", "NO", "FLIGHT", "ROUTE", "DEPARTURE", "GATE", "STATUS")));
        for (int i = 0; i < list.size(); i++) {
            Flight f = list.get(i);
            String route = f.getOriginCode() + " " + f.getOriginCity() + " -> " + f.getDestinationCode();
            System.out.println(String.format("   [%d]  %-7s %-26s %-18s %-6s ", i + 1, f.getFlightNumber(), ConsoleUI.pad(route, 26),
                    f.getDepartureTime().format(Flight.DATE_TIME), f.getGate()) + f.getStatus().colored());
        }
        int choice = InputHelper.readInt("Select flight (0 = cancel)", 0, list.size());
        return choice == 0 ? null : list.get(choice - 1);
    }

    // ---------------- 1.1 Book ticket ----------------
    private void bookTicket() {
        ConsoleUI.header("Book a New Ticket");
        Flight flight = selectFlight("Flights open for booking", true);
        if (flight == null) return;

        ConsoleUI.subHeader("Choose travel class");
        TravelClass[] classes = TravelClass.values();
        for (int i = 0; i < classes.length; i++) {
            int free = flight.countAvailableSeats(classes[i]);
            AllowancePolicy policy = AllowancePolicy.forClass(classes[i], flight.isInternational());
            System.out.println(String.format("   [%d] %-16s %2d seats free   | %d bag(s) x %.0f kg free, cabin %.0f kg",
                    i + 1, classes[i].getDisplayName(), free, policy.getFreePieces(), policy.getWeightPerPiece(), policy.getCabinWeightLimit()));
        }
        TravelClass travelClass = classes[InputHelper.readInt("Travel class", 1, classes.length) - 1];
        if (flight.countAvailableSeats(travelClass) == 0) {
            ConsoleUI.error("Sorry, " + travelClass + " is fully booked on " + flight.getFlightNumber() + ".");
            return;
        }

        Passenger passenger = createPassengerFromInput(travelClass);
        if (flight.findPassengerByPassport(passenger.getPassportNumber()) != null) {
            ConsoleUI.error("A passenger with this passport is already booked on this flight.");
            return;
        }

        passenger.setPnr(generatePnr());
        flight.addPassenger(passenger);
        ConsoleUI.loading("Issuing e-ticket");
        ConsoleUI.success("Ticket confirmed! Your PNR is " + ConsoleUI.color(ConsoleUI.YELLOW + ConsoleUI.BOLD, passenger.getPnr())
                + "  (please write it down)");
        passenger.printDetails();
        passenger.getAllowancePolicy().printPolicy(passenger.getLoyaltyTier());
        ConsoleUI.info("Next step: Online check-in (Passenger Services -> 2).");
    }

    /** Keeps asking until valid data is entered. Shows constructor overloading in action. */
    private Passenger createPassengerFromInput(TravelClass travelClass) {
        ConsoleUI.subHeader("Passenger information");
        while (true) {
            try {
                String name = InputHelper.readString("Full name (as on passport)");
                String passport = InputHelper.readString("Passport / NID number");
                String nationality = InputHelper.readOptional("Nationality (ENTER = Bangladeshi)");
                String phone = InputHelper.readOptional("Phone (optional, ENTER to skip)");
                String email = InputHelper.readOptional("Email (optional, ENTER to skip)");

                LoyaltyTier tier = LoyaltyTier.NONE;
                if (InputHelper.readYesNo("Are you a SkyLink frequent flyer member")) {
                    System.out.println("   [1] Silver (+1 bag)   [2] Gold (+1 bag, priority)   [3] Platinum (+2 bags, priority)");
                    tier = LoyaltyTier.values()[InputHelper.readInt("Tier", 1, 3)];
                }

                Passenger p;
                if (phone.isEmpty() && email.isEmpty() && tier == LoyaltyTier.NONE) {
                    p = new Passenger(name, passport, travelClass);             // short constructor
                    if (!nationality.isEmpty()) p.setNationality(nationality);
                } else {
                    p = new Passenger(name, passport, phone, email,              // full constructor
                            nationality.isEmpty() ? "Bangladeshi" : nationality, travelClass, tier);
                }
                p.setSpecialAssistance(InputHelper.readYesNo("Do you need special assistance (wheelchair etc.)"));
                return p;
            } catch (IllegalArgumentException e) {                              // validation from setters
                ConsoleUI.error(e.getMessage() + " Please enter the details again.");
            }
        }
    }

    // ---------------- 1.2 Online check-in ----------------
    private void onlineCheckIn() {
        ConsoleUI.header("Online Check-in");
        Passenger p = askForBooking();
        if (p == null) return;
        Flight f = p.getFlight();

        if (p.isCheckedIn()) {
            ConsoleUI.warning("You are already checked in (seat " + (p.getSeat() == null ? "-" : p.getSeat().getSeatNumber()) + ").");
            return;
        }
        if (!f.getStatus().isCheckInAllowed()) {
            ConsoleUI.error("Check-in is closed for " + f.getFlightNumber() + " (status: " + f.getStatus().getDisplayName() + ").");
            return;
        }

        // Step 1: identity verification
        ConsoleUI.subHeader("Step 1/4 - Identity verification");
        String passport = InputHelper.readString("Re-enter your passport / NID number");
        if (!passport.equalsIgnoreCase(p.getPassportNumber())) {
            ConsoleUI.error("Passport number does not match the booking. Please visit the airport counter.");
            return;
        }
        if (f.isInternational()) {
            if (!InputHelper.readYesNo("Do you hold a valid visa / entry permit for " + f.getDestinationCity())) {
                ConsoleUI.error("You cannot check in for an international flight without valid travel documents.");
                return;
            }
            if (!InputHelper.readYesNo("Is your passport valid for at least 6 more months")) {
                ConsoleUI.error("Passport must be valid for 6 months beyond travel. Check-in denied.");
                return;
            }
        }
        ConsoleUI.success("Identity verified.");

        // Step 2: seat
        ConsoleUI.subHeader("Step 2/4 - Seat selection");
        if (p.getSeat() != null) {
            ConsoleUI.info("You already have seat " + p.getSeat().getSeatNumber() + ".");
            if (InputHelper.readYesNo("Do you want to change it")) chooseSeat(p);
        } else if (!chooseSeat(p)) {
            ConsoleUI.error("Check-in cannot be completed without a seat.");
            return;
        }

        // Step 3: security questions (asked by every real airline)
        ConsoleUI.subHeader("Step 3/4 - Security questions");
        boolean packedSelf = InputHelper.readYesNo("Did you pack your bags yourself");
        boolean itemsForOthers = InputHelper.readYesNo("Are you carrying any item for someone else");
        if (!packedSelf || itemsForOthers) {
            ConsoleUI.warning("For security reasons online check-in cannot be completed.");
            ConsoleUI.warning("Please proceed to the airport counter for manual screening.");
            return;
        }

        // Step 4: finish
        ConsoleUI.subHeader("Step 4/4 - Confirmation");
        p.completeCheckIn(f.nextCheckInSequence());
        ConsoleUI.loading("Completing check-in");
        ConsoleUI.success("Check-in complete! Seat " + p.getSeat().getSeatNumber() + " | " + p.getBoardingGroupLabel());
        ConsoleUI.info("Boarding starts at " + f.getBoardingTime().format(Flight.TIME_ONLY) + " from Gate " + f.getGate() + ".");

        if (InputHelper.readYesNo("Would you like to add baggage now")) addBaggageFlow(p);
        if (p.getBalanceDue() <= 0.009 && InputHelper.readYesNo("Print boarding pass now")) printBoardingPass(p);
    }

    /** Seat selection - auto or manual. Returns true if a seat was assigned. */
    private boolean chooseSeat(Passenger p) {
        Flight f = p.getFlight();
        TravelClass tc = p.getTravelClass();
        f.printSeatMap(p);
        System.out.println("   Your ticket class: " + ConsoleUI.color(ConsoleUI.YELLOW, tc.getDisplayName())
                + "  (" + f.countAvailableSeats(tc) + " seats free in this class)");
        System.out.println("   [1] Auto-assign (window preferred)   [2] Choose my own seat   [0] Cancel");
        int option = InputHelper.readInt("Option", 0, 2);
        if (option == 0) return false;

        Seat seat = null;
        if (option == 1) {
            seat = f.autoAssignSeat(tc, true);
            if (seat == null) {
                ConsoleUI.error("No free seats left in " + tc + ".");
                return false;
            }
        } else {
            while (seat == null) {
                String no = InputHelper.readString("Enter seat number (e.g. 12A, 0 = cancel)").toUpperCase();
                if (no.equals("0")) return false;
                Seat s = f.findSeat(no);
                if (s == null) {
                    ConsoleUI.error("Seat " + no + " does not exist on this aircraft.");
                } else if (s.getSeatClass() != tc) {
                    ConsoleUI.error("Seat " + no + " is " + s.getSeatClass() + " but your ticket is " + tc + ".");
                } else if (!s.isAvailable() && s.getOccupant() != p) {
                    ConsoleUI.error("Seat " + no + " is already taken.");
                } else {
                    seat = s;
                }
            }
        }
        if (p.getSeat() != null) p.getSeat().release();
        if (seat.getOccupant() != p) seat.assign(p);
        p.setSeat(seat);
        ConsoleUI.success("Seat " + seat.getSeatNumber() + " (" + seat.getPosition() + ") assigned.");
        return true;
    }

    // ---------------- 1.3 Add baggage ----------------
    private void addBaggageFlow(Passenger p) {
        Flight f = p.getFlight();
        if (!p.isCheckedIn()) {
            ConsoleUI.error("Please complete check-in first (Passenger Services -> 2).");
            return;
        }
        if (p.isBoarded() || f.getStatus().isClosed()) {
            ConsoleUI.error("Baggage can no longer be added (passenger boarded / flight closed).");
            return;
        }
        AllowancePolicy policy = p.getAllowancePolicy();          // parent reference -> child object

        boolean more = true;
        while (more) {
            printAllowanceUsage(p);
            System.out.println("   [1] Cabin bag (trolley)          [2] Personal item (handbag / laptop bag)");
            System.out.println("   [3] Checked bag (suitcase)       [4] Special item (sports, instrument, pet, wheelchair)");
            System.out.println("   [0] Done");
            int type = InputHelper.readInt("Baggage type", 0, 4);
            if (type == 0) break;
            if ((type == 3 || type == 4) && f.getStatus().isBoardingOpen()) {
                ConsoleUI.error("Bag drop is closed - boarding has started. Only cabin items are allowed now.");
                continue;
            }
            try {
                Baggage bag = buildBaggage(type, p, policy);       // [POLYMORPHISM] returns any child type
                bag.validate(policy);                              // may throw BaggageRejectedException
                dangerousGoodsCheck(bag);                          // may throw BaggageRejectedException
                double before = p.getTotalBaggageFees();
                p.addBaggage(bag);
                if (bag instanceof CheckedBaggage) {
                    bag.updateStatus(BaggageStatus.CHECKED_IN, f.getOriginCode() + " Bag Drop - Counter " + (1 + random.nextInt(20)));
                } else {
                    bag.updateStatus(BaggageStatus.CARRIED_ON, "Security screening passed - " + f.getOriginCode());
                }
                double fee = p.getTotalBaggageFees() - before;
                ConsoleUI.success(bag.getBaggageType() + " accepted. Tag: " + ConsoleUI.color(ConsoleUI.YELLOW, bag.getTrackingId())
                        + "  Fee: " + ConsoleUI.money(fee));
                ConsoleUI.info(bag.getFeeBreakdown());
                if (bag.isHeavy()) ConsoleUI.warning("HEAVY tag attached (over 23 kg) - handlers will lift with care.");
            } catch (BaggageRejectedException e) {                  // [CUSTOM EXCEPTION]
                rejectedBagCount++;
                ConsoleUI.error("BAGGAGE REJECTED: " + e.getMessage());
            } catch (IllegalArgumentException e) {
                ConsoleUI.error(e.getMessage());
            }
            more = InputHelper.readYesNo("Add another item");
        }
        printBaggageSummary(p);
        if (p.getBalanceDue() > 0.009 && InputHelper.readYesNo("You owe " + ConsoleUI.money(p.getBalanceDue()) + ". Pay now")) {
            payFees(p);
        }
    }

    private void printAllowanceUsage(Passenger p) {
        AllowancePolicy policy = p.getAllowancePolicy();
        ConsoleUI.subHeader("Your allowance (" + policy.getClassName() + ", " + (policy.isInternational() ? "International" : "Domestic") + ")");
        System.out.println("   Checked pieces : " + p.getPiecesUsed() + " used of " + p.getFreePieceAllowance() + " free  ("
                + policy.getWeightPerPiece() + " kg each)");
        System.out.println("   Cabin bags     : " + p.getCabinBagCount() + " of " + policy.getCabinPieces()
                + " (limit " + policy.getCabinWeightLimit() + " kg)   Personal item: " + (p.hasPersonalItem() ? "1 of 1" : "0 of 1"));
    }

    /** Creates the correct Baggage child from user input. */
    private Baggage buildBaggage(int type, Passenger p, AllowancePolicy policy) throws BaggageRejectedException {
        switch (type) {
            case 1: {
                if (p.getCabinBagCount() >= policy.getCabinPieces()) {
                    throw new BaggageRejectedException("Cabin bag limit reached (" + policy.getCabinPieces()
                            + "). Please add it as a checked bag.");
                }
                double w = InputHelper.readDouble("Weight (kg)", 0.1, 40);
                if (InputHelper.readYesNo("Is it a standard cabin trolley (55x40x23 cm)")) {
                    return new CabinBaggage(w);                                    // constructor #1
                }
                int[] d = readDimensions();
                return new CabinBaggage(w, d[0], d[1], d[2]);                      // constructor #2
            }
            case 2: {
                if (p.hasPersonalItem()) throw new BaggageRejectedException("Only one personal item is allowed.");
                double w = InputHelper.readDouble("Weight (kg)", 0.1, 15);
                int[] d = readDimensions();
                return new CabinBaggage(w, d[0], d[1], d[2], true);                // constructor #3
            }
            case 3: {
                double w = InputHelper.readDouble("Weight (kg)", 0.1, 60);
                if (InputHelper.readYesNo("Standard size suitcase (75x50x30 cm)")) {
                    return new CheckedBaggage(w);
                }
                int[] d = readDimensions();
                String desc = InputHelper.readOptional("Short description, e.g. 'Black suitcase' (optional)");
                return desc.isEmpty() ? new CheckedBaggage(w, d[0], d[1], d[2]) : new CheckedBaggage(w, d[0], d[1], d[2], desc);
            }
            default: {
                SpecialItemType[] items = SpecialItemType.values();
                ConsoleUI.subHeader("Special items");
                for (int i = 0; i < items.length; i++) {
                    System.out.println(String.format("   [%d] %-38s handling %-8s %s", i + 1, items[i].getDisplayName(),
                            ConsoleUI.money(items[i].getHandlingFee()),
                            items[i].isExemptFromLimits() ? "(free, no limits)" : items[i].isCountsAsPiece() ? "(uses 1 piece)" : "(extra)"));
                }
                SpecialItemType t = items[InputHelper.readInt("Item type", 1, items.length) - 1];
                double w = InputHelper.readDouble("Weight (kg)", 0.1, 80);
                int[] d = readDimensions();
                return new SpecialBaggage(t, w, d[0], d[1], d[2]);
            }
        }
    }

    private int[] readDimensions() {
        int l = InputHelper.readInt("Length (cm)", 1, 300);
        int w = InputHelper.readInt("Width  (cm)", 1, 300);
        int h = InputHelper.readInt("Height (cm)", 1, 300);
        return new int[]{l, w, h};
    }

    private void dangerousGoodsCheck(Baggage bag) throws BaggageRejectedException {
        ConsoleUI.subHeader("Dangerous goods declaration");
        System.out.println("   [1] Explosives, fireworks, flammable liquids / gas, toxic chemicals");
        System.out.println("   [2] Weapons, firearms, ammunition, sharp objects (knives, scissors > 6 cm)");
        System.out.println("   [3] Spare lithium batteries, power banks, e-cigarettes");
        System.out.println("   [4] Liquids / gels over 100 ml per container");
        if (!InputHelper.readYesNo("Does this bag contain any item from the list above")) return;

        int item = InputHelper.readInt("Which category", 1, 4);
        boolean cabin = bag instanceof CabinBaggage;
        switch (item) {
            case 1:
                throw new BaggageRejectedException("Dangerous goods are forbidden in ALL baggage. Please dispose of them.");
            case 2:
                if (cabin) throw new BaggageRejectedException("Weapons/sharp objects are not allowed in the cabin. Pack them in a checked bag.");
                throw new BaggageRejectedException("Firearms must be declared at the airport counter with a licence (not via self-service).");
            case 3:
                if (!cabin) throw new BaggageRejectedException("Power banks & spare lithium batteries are NOT allowed in checked bags. Move them to your cabin bag.");
                ConsoleUI.info("Lithium batteries in the cabin are OK (max 100 Wh each, keep them protected).");
                return;
            default:
                if (cabin) throw new BaggageRejectedException("Liquids over 100 ml are not allowed in the cabin. Put them in a checked bag.");
                ConsoleUI.info("Liquids in checked baggage are allowed. Seal them in a plastic bag.");
        }
    }

    // ---------------- 1.4 Remove bag ----------------
    private void removeBaggage() {
        ConsoleUI.header("Remove a Bag");
        Passenger p = askForBooking();
        if (p == null) return;
        ArrayList<Baggage> bags = p.getBaggageList();
        if (bags.isEmpty()) {
            ConsoleUI.info("You have no bags registered.");
            return;
        }
        printBaggageTable(bags);
        int index = InputHelper.readInt("Which bag to remove (0 = cancel)", 0, bags.size());
        if (index == 0) return;
        Baggage bag = bags.get(index - 1);
        BaggageStatus s = bag.getStatus();
        if (s != BaggageStatus.REGISTERED && s != BaggageStatus.CHECKED_IN && s != BaggageStatus.CARRIED_ON) {
            ConsoleUI.error("This bag is already '" + s.getDisplayName() + "' and cannot be removed.");
            return;
        }
        if (p.isBoarded()) {
            ConsoleUI.error("Passenger is on board - bags cannot be removed now.");
            return;
        }
        if (!InputHelper.readYesNo("Remove " + bag.getTrackingId() + " (" + bag.getBaggageType() + ")")) return;
        p.removeBaggage(bag.getTrackingId());
        ConsoleUI.success("Bag " + bag.getTrackingId() + " removed.");
        double refund = p.settleRefund();
        if (refund > 0) ConsoleUI.success("Refund of " + ConsoleUI.money(refund) + " will be returned to your original payment method.");
        printBaggageSummary(p);
    }

    // ---------------- 1.5 Summary ----------------
    private void printBaggageTable(ArrayList<Baggage> bags) {
        System.out.println(ConsoleUI.color(ConsoleUI.BOLD, String.format("  %-3s %-10s %-22s %6s %-11s %-22s %9s",
                "#", "TAG", "TYPE", "KG", "SIZE(cm)", "STATUS", "FEE")));
        ConsoleUI.line('-', 92);
        for (int i = 0; i < bags.size(); i++) System.out.println(bags.get(i).toTableRow(i + 1));
        ConsoleUI.line('-', 92);
    }

    private void printBaggageSummary(Passenger p) {
        ConsoleUI.subHeader("Baggage summary - " + p.getFullName() + " (" + p.getPnr() + ")");
        ArrayList<Baggage> bags = p.getBaggageList();
        if (bags.isEmpty()) {
            ConsoleUI.info("No baggage registered yet.");
        } else {
            printBaggageTable(bags);
            System.out.println("  Fee breakdown:");
            for (Baggage b : bags) {
                System.out.println("   - " + b.getTrackingId() + ": " + b.getFeeBreakdown());
            }
        }
        printAllowanceUsage(p);
        System.out.println();
        System.out.println("   Total checked weight : " + String.format("%.1f kg", p.getTotalCheckedWeight()));
        System.out.println("   Total baggage fees   : " + ConsoleUI.money(p.getTotalBaggageFees()));
        System.out.println("   Amount paid          : " + ConsoleUI.money(p.getAmountPaid()));
        double due = p.getBalanceDue();
        System.out.println("   Balance due          : " + (due > 0.009 ? ConsoleUI.color(ConsoleUI.RED + ConsoleUI.BOLD, ConsoleUI.money(due))
                : ConsoleUI.color(ConsoleUI.GREEN, "NOTHING DUE")));
    }

    // ---------------- 1.6 Payment ----------------
    private void payFees(Passenger p) {
        double due = p.getBalanceDue();
        if (due <= 0.009) {
            ConsoleUI.success("No outstanding fees. You are all set!");
            return;
        }
        ConsoleUI.subHeader("Payment");
        System.out.println("   Amount due: " + ConsoleUI.color(ConsoleUI.YELLOW + ConsoleUI.BOLD, ConsoleUI.money(due)));
        System.out.println("   [1] Cash   [2] Credit / Debit card   [3] Mobile wallet (bKash / Nagad / Rocket)   [0] Cancel");
        int method = InputHelper.readInt("Payment method", 0, 3);
        if (method == 0) return;

        Payment payment;                                           // [POLYMORPHISM] parent reference
        switch (method) {
            case 1: {
                double cash = InputHelper.readDouble("Cash received ($)", 0, 100000);
                payment = new CashPayment(p.getPnr(), p.getFullName(), cash);
                break;
            }
            case 2: {
                String number = InputHelper.readString("Card number (16 digits)");
                String holder = InputHelper.readString("Card holder name");
                String expiry = InputHelper.readString("Expiry (MM/YY)");
                String cvv = InputHelper.readString("CVV");
                payment = new CardPayment(p.getPnr(), p.getFullName(), number, holder, expiry, cvv);
                break;
            }
            default: {
                String[] providers = {"bKash", "Nagad", "Rocket"};
                System.out.println("   [1] bKash   [2] Nagad   [3] Rocket");
                String provider = providers[InputHelper.readInt("Provider", 1, 3) - 1];
                String number = InputHelper.readString("Wallet number (01XXXXXXXXX)");
                String pin = InputHelper.readString("PIN");
                payment = new MobileWalletPayment(p.getPnr(), p.getFullName(), provider, number, pin);
            }
        }

        boolean ok = payment.processPayment(due);                  // runtime decides which authorize() runs
        payments.add(payment);
        if (ok) {
            p.makePayment(due);
            ConsoleUI.success("Payment approved! Transaction " + payment.getTransactionId());
        } else {
            ConsoleUI.error("Payment failed: " + payment.getFailureReason());
        }
        payment.printReceipt();
    }

    // ---------------- 1.7 Boarding pass ----------------
    private void printBoardingPass(Passenger p) {
        Flight f = p.getFlight();
        if (!p.isCheckedIn()) {
            ConsoleUI.error("Boarding pass is available only after check-in.");
            return;
        }
        if (p.getBalanceDue() > 0.009) {
            ConsoleUI.error("Please pay outstanding baggage fees of " + ConsoleUI.money(p.getBalanceDue()) + " first.");
            return;
        }
        if (f.getStatus() == FlightStatus.CANCELLED) {
            ConsoleUI.error("This flight has been cancelled.");
            return;
        }
        ConsoleUI.loading("Generating boarding pass");
        String[] nameParts = p.getFullName().toUpperCase().split(" ");
        String paxName = nameParts[nameParts.length - 1] + "/" + String.join(" ", Arrays.copyOf(nameParts, Math.max(1, nameParts.length - 1)));
        if (nameParts.length == 1) paxName = nameParts[0];
        boolean priority = p.getBoardingGroup() <= 3;

        System.out.println();
        ConsoleUI.boxDouble();
        ConsoleUI.boxRow(String.format("%-28s %-22s %18s", AIRLINE_NAME.toUpperCase(), "BOARDING PASS", p.getTravelClass().getDisplayName().toUpperCase()),
                ConsoleUI.YELLOW + ConsoleUI.BOLD);
        ConsoleUI.boxTop();
        ConsoleUI.boxRow(String.format("PASSENGER : %-30s PNR       : %s", paxName, p.getPnr()));
        ConsoleUI.boxRow(String.format("FROM      : %-30s TO        : %s", f.getOriginCode() + "  " + f.getOriginCity(), f.getDestinationCode() + "  " + f.getDestinationCity()));
        ConsoleUI.boxRow(String.format("FLIGHT    : %-12s DATE : %-12s  SEQ       : %03d", f.getFlightNumber(),
                f.getDepartureTime().format(Flight.DATE_ONLY).toUpperCase(), p.getCheckInSequence()));
        ConsoleUI.boxRow(String.format("GATE      : %-12s BOARDING : %-8s  SEAT      : %s", f.getGate(),
                f.getBoardingTime().format(Flight.TIME_ONLY), p.getSeat() == null ? "--" : p.getSeat().getSeatNumber()), ConsoleUI.BOLD);
        ConsoleUI.boxRow(String.format("GROUP     : %-30s GATE CLOSES: %s", String.valueOf(p.getBoardingGroup()),
                f.getGateCloseTime().format(Flight.TIME_ONLY)));
        ConsoleUI.boxRow("            " + Boardable.describeGroup(p.getBoardingGroup()), ConsoleUI.GRAY);
        ConsoleUI.boxRow(String.format("BAGGAGE   : %-30s %s", p.getCheckedBagCount() + " checked / " + p.getCabinBagCount() + " cabin",
                priority ? "*** PRIORITY ***" : ""), priority ? ConsoleUI.GREEN : ConsoleUI.WHITE);
        ConsoleUI.boxTop();
        ConsoleUI.boxRow(makeBarcode(p.getPnr() + f.getFlightNumber() + (p.getSeat() == null ? "" : p.getSeat().getSeatNumber())), ConsoleUI.WHITE);
        ConsoleUI.boxRow(makeBarcode(f.getFlightNumber() + p.getPassportNumber()), ConsoleUI.WHITE);
        ConsoleUI.boxRow(ConsoleUI.center("Gate closes 15 minutes before departure. Have your ID ready.", ConsoleUI.WIDTH - 4), ConsoleUI.GRAY);
        ConsoleUI.boxDouble();
    }

    /** Fake barcode made from the hash of the text (each passenger gets a unique pattern). */
    private String makeBarcode(String seed) {
        Random r = new Random(seed.hashCode());
        StringBuilder sb = new StringBuilder("  ");
        while (sb.length() < ConsoleUI.WIDTH - 8) {
            sb.append(r.nextBoolean() ? "|" : (r.nextBoolean() ? "||" : " "));
        }
        return sb.toString();
    }

    // ---------------- 1.8 Baggage tags ----------------
    private void printBaggageTags(Passenger p) {
        Flight f = p.getFlight();
        int count = 0;
        for (Baggage b : p.getBaggageList()) {
            if (!(b instanceof CheckedBaggage)) continue;
            count++;
            String extra = "";
            if (b.isHeavy()) extra += "HEAVY  ";
            if (p.getBoardingGroup() <= 3) extra += "PRIORITY  ";
            if (b instanceof SpecialBaggage) extra += "SPECIAL HANDLING  ";
            if (b instanceof SpecialBaggage && ((SpecialBaggage) b).getItemType() == SpecialItemType.FRAGILE_ITEM) extra += "FRAGILE";
            System.out.println();
            String border = "  +" + ConsoleUI.repeat('-', 44) + "+";
            System.out.println(ConsoleUI.color(ConsoleUI.YELLOW, border));
            tagRow(String.format("%s  %-8s  %s  %s", "SL", f.getFlightNumber(), f.getDepartureTime().format(Flight.DATE_ONLY).toUpperCase(), "BAG " + count));
            tagRow("");
            tagRow("        >>>   " + f.getDestinationCode() + "   <<<        " + f.getDestinationCity().toUpperCase());
            tagRow("");
            tagRow("TAG  : " + b.getTrackingId());
            tagRow("NAME : " + p.getFullName().toUpperCase());
            tagRow(String.format("WT   : %.1f kg   SIZE: %s", b.getWeightKg(), b.getDimensionsText()));
            tagRow(extra.isEmpty() ? " " : extra);
            tagRow(makeBarcode(b.getTrackingId()).substring(0, 40));
            System.out.println(ConsoleUI.color(ConsoleUI.YELLOW, border));
        }
        if (count == 0) ConsoleUI.info("No checked bags - nothing to tag. (Cabin bags do not need tags.)");
        else ConsoleUI.success(count + " baggage tag(s) printed. Keep the receipt part for tracking.");
    }

    private void tagRow(String text) {
        System.out.println(ConsoleUI.color(ConsoleUI.YELLOW, "  |") + " " + ConsoleUI.pad(text, 42) + " " + ConsoleUI.color(ConsoleUI.YELLOW, "|"));
    }

    // ---------------- 1.9 Manage booking ----------------
    private void manageBooking() {
        ConsoleUI.header("Manage My Booking");
        Passenger p = askForBooking();
        if (p == null) return;
        while (true) {
            p.printDetails();
            System.out.println();
            System.out.println("   [1] Change seat   [2] Update phone   [3] Update email   [4] Toggle special assistance");
            System.out.println("   [5] View my seat on map   [6] View my allowance   [0] Back");
            int c = InputHelper.readInt("Option", 0, 6);
            if (c == 0) return;
            try {
                switch (c) {
                    case 1:
                        if (p.isBoarded() || p.getFlight().getStatus().isClosed()) ConsoleUI.error("Seat change no longer possible.");
                        else chooseSeat(p);
                        break;
                    case 2:
                        p.setPhone(InputHelper.readString("New phone number"));       // setter validation
                        ConsoleUI.success("Phone updated.");
                        break;
                    case 3:
                        p.setEmail(InputHelper.readString("New email"));
                        ConsoleUI.success("Email updated.");
                        break;
                    case 4:
                        p.setSpecialAssistance(!p.needsSpecialAssistance());
                        ConsoleUI.success("Special assistance is now " + (p.needsSpecialAssistance() ? "ON (Group 1 pre-boarding)" : "OFF"));
                        break;
                    case 5:
                        p.getFlight().printSeatMap(p);
                        break;
                    default:
                        p.getAllowancePolicy().printPolicy(p.getLoyaltyTier());
                }
            } catch (IllegalArgumentException e) {
                ConsoleUI.error(e.getMessage());
            }
        }
    }

    // ---------------- 1.10 Cancel booking ----------------
    private void cancelBooking() {
        ConsoleUI.header("Cancel Booking");
        Passenger p = askForBooking();
        if (p == null) return;
        Flight f = p.getFlight();
        if (p.isBoarded() || f.getStatus().isClosed()) {
            ConsoleUI.error("Booking cannot be cancelled (passenger boarded or flight closed).");
            return;
        }
        p.printDetails();
        if (!InputHelper.readYesNo(ConsoleUI.color(ConsoleUI.RED, "Are you SURE you want to cancel this booking"))) return;
        double refund = p.refundEverything();
        p.removeAllBaggage();
        f.removePassenger(p);
        ConsoleUI.success("Booking " + p.getPnr() + " cancelled. Seat released.");
        if (refund > 0) ConsoleUI.success("Baggage fees of " + ConsoleUI.money(refund) + " will be refunded.");
    }

    /* ===============================================================
     *  2. GATE & BOARDING CONTROL
     * =============================================================== */
    private boolean staffLogin(StaffRole required) {
        if (currentStaff != null) {
            if (currentStaff.hasAccess(required)) return true;
            ConsoleUI.warning("Logged in as " + currentStaff.getRole() + " - this module needs " + required.getDisplayName() + ".");
            if (!InputHelper.readYesNo("Log out and log in as another user")) return false;
            currentStaff = null;
        }
        ConsoleUI.header("Staff Login - " + required.getDisplayName());
        ConsoleUI.info("Demo: admin/admin123  gate/gate123  bag/bag123");
        for (int attempt = 1; attempt <= 3; attempt++) {
            String user = InputHelper.readString("Username");
            String pass = InputHelper.readString("Password");
            for (Staff s : staffMembers) {
                if (s.authenticate(user, pass)) {
                    if (!s.hasAccess(required)) {
                        ConsoleUI.error("Access denied: a " + s.getRole() + " cannot open this module.");
                        return false;
                    }
                    currentStaff = s;
                    ConsoleUI.success("Welcome, " + s.getFullName() + " (" + s.getRole() + ")");
                    return true;
                }
            }
            ConsoleUI.error("Invalid username or password. Attempts left: " + (3 - attempt));
        }
        ConsoleUI.error("Too many failed attempts. Access locked for this session.");
        return false;
    }

    private void gateMenu() {
        if (!staffLogin(StaffRole.GATE_AGENT)) {
            InputHelper.pause();
            return;
        }
        Flight f = selectFlight("Select flight to manage at the gate", false);
        if (f == null) return;

        String[] options = {
            "Start boarding (open gate)",
            "Call next boarding group",
            "Scan boarding passes / board passengers",
            "Final call announcement",
            "Close gate & reconcile baggage",
            "Mark flight as departed",
            "View passenger manifest",
            "View seat map",
            "Change gate / delay flight",
            "Flight details"
        };
        while (true) {
            ConsoleUI.printMenu("Gate Control - " + f.getFlightNumber() + " " + f.getRoute() + " | Gate " + f.getGate(), options, "Back to main menu");
            System.out.println("   Status: " + f.getStatus().colored()
                    + (f.getStatus().isBoardingOpen() ? "  | Calling up to Group " + f.getCurrentBoardingGroup() : "")
                    + "  | On board " + f.getBoardedCount() + "/" + f.getCheckedInCount() + " checked-in (" + f.getBookedCount() + " booked)");
            int choice = InputHelper.readChoice(options.length);
            if (choice == 0) return;
            switch (choice) {
                case 1: startBoarding(f); break;
                case 2: callNextGroup(f); break;
                case 3: boardPassengers(f); break;
                case 4: finalCall(f); break;
                case 5: closeGate(f); break;
                case 6: markDeparted(f); break;
                case 7: f.printManifest(); break;
                case 8: f.printSeatMap(); break;
                case 9: changeGateOrDelay(f); break;
                default: f.printDetails();
            }
            InputHelper.pause();
        }
    }

    private void startBoarding(Flight f) {
        if (f.getStatus().isBoardingOpen()) {
            ConsoleUI.warning("Boarding is already in progress.");
            return;
        }
        if (!f.getStatus().isCheckInAllowed()) {
            ConsoleUI.error("Cannot start boarding - flight status is " + f.getStatus().getDisplayName() + ".");
            return;
        }
        int unpaid = 0;
        for (Passenger p : f.getPassengers()) if (p.isCheckedIn() && p.getBalanceDue() > 0.009) unpaid++;
        if (unpaid > 0) ConsoleUI.warning(unpaid + " checked-in passenger(s) still have unpaid baggage fees.");
        f.setStatus(FlightStatus.BOARDING);
        ConsoleUI.success("Gate " + f.getGate() + " is open. Boarding started.");
        ConsoleUI.announcement("Ladies and gentlemen, " + AIRLINE_NAME + " flight " + f.getFlightNumber() + " to "
                + f.getDestinationCity() + " is now boarding at gate " + f.getGate() + ". We invite passengers needing "
                + "special assistance and families with small children (Group 1) to board first.");
    }

    private void callNextGroup(Flight f) {
        if (f.getStatus() != FlightStatus.BOARDING) {
            ConsoleUI.error("Groups can be called only while status is BOARDING.");
            return;
        }
        if (!f.callNextGroup()) {
            ConsoleUI.info("All " + Boardable.MAX_GROUPS + " groups have already been called. Use FINAL CALL next.");
            return;
        }
        int g = f.getCurrentBoardingGroup();
        int waiting = 0;
        for (Passenger p : f.getPassengers()) if (p.isCheckedIn() && !p.isBoarded() && p.getBoardingGroup() == g) waiting++;
        ConsoleUI.announcement("We now invite " + Boardable.describeGroup(g) + " to board flight " + f.getFlightNumber()
                + ". Please have your boarding pass and passport ready.");
        ConsoleUI.info(waiting + " passenger(s) in group " + g + " waiting to board.");
    }

    private void boardPassengers(Flight f) {
        ConsoleUI.subHeader("Boarding pass scanner - " + f.getFlightNumber());
        while (true) {
            String pnr = InputHelper.readString("Scan boarding pass - enter PNR (0 = stop scanning)").toUpperCase();
            if (pnr.equals("0")) break;
            try {
                Passenger p = validateBoarding(f, pnr);            // throws BoardingDeniedException
                String id = InputHelper.readString("ID check - passport / NID of " + p.getFullName());
                if (!id.equalsIgnoreCase(p.getPassportNumber())) {
                    throw new BoardingDeniedException("ID MISMATCH! Document does not match the booking. Call a supervisor.");
                }
                p.markBoarded();
                ConsoleUI.success("BOARDED  " + p.getFullName() + "  | Seat " + p.getSeat().getSeatNumber() + " | Group " + p.getBoardingGroup()
                        + "   [" + f.getBoardedCount() + "/" + f.getCheckedInCount() + "]");
                if (f.getBoardedCount() == f.getCheckedInCount()) ConsoleUI.success("All checked-in passengers are on board!");
            } catch (BoardingDeniedException e) {                  // [CUSTOM EXCEPTION]
                System.out.print("\u0007");                        // beep
                ConsoleUI.error("BOARDING DENIED: " + e.getMessage());
            }
        }
    }

    private Passenger validateBoarding(Flight f, String pnr) throws BoardingDeniedException {
        if (!f.getStatus().isBoardingOpen()) {
            throw new BoardingDeniedException("Boarding is not open (status: " + f.getStatus().getDisplayName() + ").");
        }
        Passenger p = f.findPassengerByPnr(pnr);
        if (p == null) {
            Passenger other = findPassenger(pnr);
            if (other != null) {
                throw new BoardingDeniedException("WRONG GATE! Passenger is booked on " + other.getFlight().getFlightNumber()
                        + " to " + other.getFlight().getDestinationCity() + " at gate " + other.getFlight().getGate() + ".");
            }
            throw new BoardingDeniedException("No booking with PNR " + pnr + " on this flight.");
        }
        if (!p.isCheckedIn()) throw new BoardingDeniedException(p.getFullName() + " has not checked in.");
        if (p.isBoarded()) throw new BoardingDeniedException("Boarding pass already scanned - possible duplicate!");
        if (p.getBalanceDue() > 0.009) {
            throw new BoardingDeniedException("Unpaid baggage fees " + ConsoleUI.money(p.getBalanceDue()) + ". Send passenger to the service desk.");
        }
        if (f.getStatus() == FlightStatus.BOARDING && p.getBoardingGroup() > f.getCurrentBoardingGroup()) {
            throw new BoardingDeniedException("Group " + p.getBoardingGroup() + " has not been called yet (now boarding up to group "
                    + f.getCurrentBoardingGroup() + "). Please wait.");
        }
        return p;
    }

    private void finalCall(Flight f) {
        if (f.getStatus() != FlightStatus.BOARDING) {
            ConsoleUI.error("Final call is possible only during BOARDING.");
            return;
        }
        f.setStatus(FlightStatus.FINAL_CALL);
        ArrayList<String> missing = new ArrayList<>();
        for (Passenger p : f.getPassengers()) {
            if (p.isCheckedIn() && !p.isBoarded()) missing.add(p.getFullName() + " (" + p.getPnr() + ", seat " + p.getSeat().getSeatNumber() + ")");
        }
        ConsoleUI.announcement("This is the FINAL CALL for " + AIRLINE_NAME + " flight " + f.getFlightNumber() + " to "
                + f.getDestinationCity() + ". All remaining passengers please proceed immediately to gate " + f.getGate() + ".");
        if (missing.isEmpty()) {
            ConsoleUI.success("All checked-in passengers are already on board.");
        } else {
            ConsoleUI.warning("Passengers not yet boarded (" + missing.size() + "):");
            for (String m : missing) System.out.println("     - " + m);
        }
    }

    private void closeGate(Flight f) {
        if (!f.getStatus().isBoardingOpen()) {
            ConsoleUI.error("Gate can be closed only during boarding / final call.");
            return;
        }
        if (!InputHelper.readYesNo("Close the gate now? Passengers not on board will be offloaded")) return;
        f.setStatus(FlightStatus.GATE_CLOSED);
        ConsoleUI.loading("Running baggage reconciliation");

        int loaded = 0, offloaded = 0;
        ArrayList<Passenger> noShows = new ArrayList<>();
        for (Passenger p : f.getPassengers()) {
            if (p.isCheckedIn() && !p.isBoarded()) noShows.add(p);
            for (Baggage b : p.getBaggageList()) {
                if (!(b instanceof CheckedBaggage)) continue;
                if (p.isBoarded()) {
                    b.updateStatus(BaggageStatus.LOADED, "Aircraft hold - " + f.getFlightNumber());
                    loaded++;
                } else {
                    // Security rule: a bag must never fly without its owner
                    b.updateStatus(BaggageStatus.OFFLOADED, f.getOriginCode() + " - owner did not board");
                    offloaded++;
                }
            }
        }
        ConsoleUI.success("Gate closed for " + f.getFlightNumber() + ".");
        ConsoleUI.subHeader("Baggage reconciliation report");
        System.out.println("   Bags loaded      : " + loaded);
        System.out.println("   Bags offloaded   : " + offloaded + (offloaded > 0 ? ConsoleUI.color(ConsoleUI.RED, "  (no-show passengers)") : ""));
        System.out.println("   Passengers       : " + f.getBoardedCount() + " on board, " + noShows.size() + " no-show(s)");
        for (Passenger p : noShows) System.out.println(ConsoleUI.color(ConsoleUI.RED, "     NO-SHOW: " + p.getFullName() + " (" + p.getPnr() + ")"));
        System.out.println("   Hold weight      : " + String.format("%.1f kg", loadedWeight(f)));
    }

    private double loadedWeight(Flight f) {
        double total = 0;
        for (Passenger p : f.getPassengers()) {
            for (Baggage b : p.getBaggageList()) if (b.getStatus() == BaggageStatus.LOADED) total += b.getWeightKg();
        }
        return total;
    }

    private void markDeparted(Flight f) {
        if (f.getStatus() != FlightStatus.GATE_CLOSED) {
            ConsoleUI.error("The gate must be closed before departure.");
            return;
        }
        f.setStatus(FlightStatus.DEPARTED);
        for (Passenger p : f.getPassengers()) {
            for (Baggage b : p.getBaggageList()) {
                if (b.getStatus() == BaggageStatus.LOADED) b.updateStatus(BaggageStatus.IN_TRANSIT, "In flight " + f.getRoute());
            }
        }
        ConsoleUI.success(f.getFlightNumber() + " has departed for " + f.getDestinationCity() + ". Have a safe flight!");
    }

    private void changeGateOrDelay(Flight f) {
        System.out.println("   [1] Change gate   [2] Delay flight   [0] Cancel");
        int c = InputHelper.readInt("Option", 0, 2);
        try {
            if (c == 1) {
                f.setGate(InputHelper.readString("New gate"));
                ConsoleUI.announcement("Attention please: flight " + f.getFlightNumber() + " to " + f.getDestinationCity()
                        + " will now depart from gate " + f.getGate() + ".");
            } else if (c == 2) {
                if (f.getStatus().isClosed() || f.getStatus().isBoardingOpen()) {
                    ConsoleUI.error("Cannot delay a flight that is boarding or closed.");
                    return;
                }
                int minutes = InputHelper.readInt("Delay in minutes", 5, 600);
                f.delay(minutes);
                ConsoleUI.announcement("We regret to inform you that flight " + f.getFlightNumber() + " is delayed by " + minutes
                        + " minutes. New departure time is " + f.getDepartureTime().format(Flight.TIME_ONLY) + ".");
            }
        } catch (IllegalArgumentException e) {
            ConsoleUI.error(e.getMessage());
        }
    }

    /* ===============================================================
     *  3. BAGGAGE SERVICES
     * =============================================================== */
    private Baggage findBaggage(String tag) {
        for (Flight f : flights) {
            for (Passenger p : f.getPassengers()) {
                for (Baggage b : p.getBaggageList()) if (b.getTrackingId().equalsIgnoreCase(tag.trim())) return b;
            }
        }
        return null;
    }

    private void baggageServicesMenu() {
        String[] options = {
            "Track a bag by tag number",
            "Track all my bags (by PNR)",
            "Report missing / delayed baggage",
            "Flight baggage list  " + ConsoleUI.color(ConsoleUI.GRAY, "(staff)"),
            "Update baggage status manually  " + ConsoleUI.color(ConsoleUI.GRAY, "(staff)"),
            "Process flight arrival - send bags to belt  " + ConsoleUI.color(ConsoleUI.GRAY, "(staff)"),
            "Mark bag as claimed  " + ConsoleUI.color(ConsoleUI.GRAY, "(staff)")
        };
        while (true) {
            ConsoleUI.printMenu("Baggage Services & Tracking", options, "Back to main menu");
            int choice = InputHelper.readChoice(options.length);
            if (choice == 0) return;
            if (choice >= 4 && !staffLogin(StaffRole.BAGGAGE_HANDLER)) {
                InputHelper.pause();
                continue;
            }
            switch (choice) {
                case 1: trackBag(); break;
                case 2: trackByPnr(); break;
                case 3: reportMissing(); break;
                case 4: flightBaggageList(); break;
                case 5: updateBagStatus(); break;
                case 6: processArrival(); break;
                default: markClaimed();
            }
            InputHelper.pause();
        }
    }

    private void trackBag() {
        String tag = InputHelper.readString("Bag tag number (e.g. SL470001)");
        Baggage b = findBaggage(tag);
        if (b == null) {
            ConsoleUI.error("No bag found with tag " + tag.toUpperCase() + ".");
            return;
        }
        Trackable t = b;                       // [INTERFACE] reference - we only need tracking behaviour
        ConsoleUI.subHeader("Bag " + t.getTrackingId());
        b.printDetails();
        t.printTrackingHistory();
    }

    private void trackByPnr() {
        Passenger p = askForBooking();
        if (p == null) return;
        ArrayList<Baggage> bags = p.getBaggageList();
        if (bags.isEmpty()) {
            ConsoleUI.info("No bags registered for this booking.");
            return;
        }
        printBaggageTable(bags);
        for (Baggage b : bags) b.printTrackingHistory();
    }

    private void reportMissing() {
        String tag = InputHelper.readString("Bag tag number");
        Baggage b = findBaggage(tag);
        if (b == null) {
            ConsoleUI.error("Unknown tag number.");
            return;
        }
        String pnr = InputHelper.readString("Your PNR (for verification)").toUpperCase();
        if (!pnr.equals(b.getOwnerPnr())) {
            ConsoleUI.error("PNR does not match the bag owner.");
            return;
        }
        if (b.getStatus() == BaggageStatus.CLAIMED) {
            ConsoleUI.info("This bag was already claimed.");
            return;
        }
        String description = InputHelper.readString("Describe the bag (colour, brand)");
        String address = InputHelper.readString("Delivery address when found");
        b.updateStatus(BaggageStatus.LOST, "Report filed: " + description + " -> deliver to " + address);
        String reportNo = "DAC" + AIRLINE_NAME.substring(0, 2).toUpperCase() + (10000 + random.nextInt(89999));
        ConsoleUI.success("Property Irregularity Report filed. Reference: " + ConsoleUI.color(ConsoleUI.YELLOW, reportNo));
        ConsoleUI.info("We will trace the bag worldwide and contact you within 24 hours.");
    }

    private void flightBaggageList() {
        Flight f = selectFlight("Select flight", false);
        if (f == null) return;
        ArrayList<Baggage> all = new ArrayList<>();
        for (Passenger p : f.getPassengers()) all.addAll(p.getBaggageList());
        if (all.isEmpty()) {
            ConsoleUI.info("No bags on this flight.");
            return;
        }
        printBaggageTable(all);
        int heavy = 0, special = 0;
        for (Baggage b : all) {
            if (b.isHeavy()) heavy++;
            if (b instanceof SpecialBaggage) special++;
        }
        System.out.println("   Total: " + all.size() + " items | Checked " + f.getTotalCheckedBags() + " | Heavy " + heavy
                + " | Special " + special + " | Hold weight " + String.format("%.1f kg", f.getTotalCheckedWeight()));
    }

    private void updateBagStatus() {
        String tag = InputHelper.readString("Bag tag number");
        Baggage b = findBaggage(tag);
        if (b == null) {
            ConsoleUI.error("Unknown tag number.");
            return;
        }
        BaggageStatus[] statuses = BaggageStatus.values();
        for (int i = 0; i < statuses.length; i++) System.out.println("   [" + (i + 1) + "] " + statuses[i].getDisplayName());
        BaggageStatus s = statuses[InputHelper.readInt("New status", 1, statuses.length) - 1];
        String location = InputHelper.readString("Location / remark");
        b.updateStatus(s, location + " (by " + currentStaff.getFullName() + ")");
        ConsoleUI.success("Status of " + b.getTrackingId() + " changed to " + s.getDisplayName() + ".");
    }

    private void processArrival() {
        ArrayList<Flight> departed = new ArrayList<>();
        for (Flight f : flights) if (f.getStatus() == FlightStatus.DEPARTED) departed.add(f);
        if (departed.isEmpty()) {
            ConsoleUI.info("No flights in the air right now. (Close a gate and mark a flight departed first.)");
            return;
        }
        for (int i = 0; i < departed.size(); i++) {
            System.out.println("   [" + (i + 1) + "] " + departed.get(i).getFlightNumber() + " " + departed.get(i).getRoute());
        }
        Flight f = departed.get(InputHelper.readInt("Flight", 1, departed.size()) - 1);
        int belt = InputHelper.readInt("Arrival baggage belt number", 1, 12);
        f.setStatus(FlightStatus.ARRIVED);
        int count = 0;
        for (Passenger p : f.getPassengers()) {
            for (Baggage b : p.getBaggageList()) {
                if (b.getStatus() == BaggageStatus.IN_TRANSIT) {
                    b.updateStatus(BaggageStatus.ARRIVED, f.getDestinationCode() + " Belt " + belt);
                    count++;
                }
            }
        }
        ConsoleUI.success(f.getFlightNumber() + " arrived at " + f.getDestinationCity() + ". " + count + " bag(s) sent to belt " + belt + ".");
    }

    private void markClaimed() {
        String tag = InputHelper.readString("Bag tag number");
        Baggage b = findBaggage(tag);
        if (b == null) {
            ConsoleUI.error("Unknown tag number.");
            return;
        }
        if (b.getStatus() != BaggageStatus.ARRIVED) {
            ConsoleUI.error("Bag status is '" + b.getStatus().getDisplayName() + "' - only arrived bags can be claimed.");
            return;
        }
        String pnr = InputHelper.readString("Passenger PNR on the claim stub").toUpperCase();
        if (!pnr.equals(b.getOwnerPnr())) {
            ConsoleUI.error("PNR does not match! Possible wrong bag - do NOT release.");
            return;
        }
        b.updateStatus(BaggageStatus.CLAIMED, "Collected by owner");
        ConsoleUI.success("Bag " + b.getTrackingId() + " released to its owner.");
    }

    /* ===============================================================
     *  4. FLIGHT INFORMATION DISPLAY
     * =============================================================== */
    private void flightInformationDisplay() {
        while (true) {
            ConsoleUI.header("Departures - Flight Information Display");
            System.out.println(ConsoleUI.color(ConsoleUI.BOLD + ConsoleUI.YELLOW, String.format("  %-7s %-20s %-20s %-6s %-5s %-9s %s",
                    "FLIGHT", "FROM", "TO", "TIME", "GATE", "PAX", "STATUS")));
            ConsoleUI.line('-');
            for (Flight f : flights) {
                System.out.println(String.format("  %-7s %-20s %-20s %-6s %-5s %-9s ", f.getFlightNumber(),
                        ConsoleUI.pad(f.getOriginCode() + " " + f.getOriginCity(), 20),
                        ConsoleUI.pad(f.getDestinationCode() + " " + f.getDestinationCity(), 20),
                        f.getDepartureTime().format(Flight.TIME_ONLY), f.getGate(),
                        f.getCheckedInCount() + "/" + f.getBookedCount()) + f.getStatus().colored());
            }
            ConsoleUI.line('-');
            System.out.println("   [1] View flight details   [2] View seat map   [0] Back");
            int c = InputHelper.readInt("Option", 0, 2);
            if (c == 0) return;
            String no = InputHelper.readString("Flight number");
            Flight f = findFlight(no);
            if (f == null) ConsoleUI.error("Flight not found.");
            else if (c == 1) f.printDetails();                   // [POLYMORPHISM] via Printable
            else f.printSeatMap();
            InputHelper.pause();
        }
    }

    /* ===============================================================
     *  5. ALLOWANCE RULES & CALCULATOR
     * =============================================================== */
    private void allowanceCenter() {
        String[] options = {
            "Compare allowance of all classes",
            "Baggage fee calculator (estimate before you fly)",
            "Cabin baggage & dangerous goods rules",
            "Special items fee list",
            "Frequent flyer benefits"
        };
        while (true) {
            ConsoleUI.printMenu("Baggage Allowance Rules & Fee Calculator", options, "Back to main menu");
            int choice = InputHelper.readChoice(options.length);
            if (choice == 0) return;
            switch (choice) {
                case 1: compareAllowances(); break;
                case 2: feeCalculator(); break;
                case 3: printCabinRules(); break;
                case 4: printSpecialItems(); break;
                default: printLoyaltyBenefits();
            }
            InputHelper.pause();
        }
    }

    private void compareAllowances() {
        boolean[] routeTypes = {false, true};
        for (boolean intl : routeTypes) {
            ConsoleUI.subHeader(intl ? "INTERNATIONAL flights" : "DOMESTIC flights");
            System.out.println(ConsoleUI.color(ConsoleUI.BOLD, String.format("   %-16s %-6s %-8s %-7s %-9s %-10s %-9s %-9s",
                    "CLASS", "PCS", "KG/PC", "CABIN", "CABIN KG", "EXTRA PC", "PER KG", "OVERSIZE")));
            // [POLYMORPHISM] one ArrayList of parent type holding 4 different child objects
            ArrayList<AllowancePolicy> policies = new ArrayList<>();
            for (TravelClass tc : TravelClass.values()) policies.add(AllowancePolicy.forClass(tc, intl));
            for (AllowancePolicy p : policies) {
                System.out.println(String.format("   %-16s %-6d %-8.0f %-7d %-9.0f %-10s %-9s %-9s",
                        p.getClassName(), p.getFreePieces(), p.getWeightPerPiece(), p.getCabinPieces(), p.getCabinWeightLimit(),
                        ConsoleUI.money(p.getExcessPieceFee()), ConsoleUI.money(p.getOverweightFeePerKg()), ConsoleUI.money(p.getOversizeFee())));
            }
        }
        System.out.println();
        ConsoleUI.info("Every passenger may also carry 1 free personal item (40x30x15 cm, max 5 kg).");
        ConsoleUI.info("No single checked bag may exceed " + AllowancePolicy.MAX_PIECE_WEIGHT + " kg or " + AllowancePolicy.MAX_LINEAR_CM + " cm.");
    }

    private void feeCalculator() {
        ConsoleUI.subHeader("Baggage fee calculator");
        TravelClass[] classes = TravelClass.values();
        for (int i = 0; i < classes.length; i++) System.out.print("   [" + (i + 1) + "] " + classes[i].getDisplayName());
        System.out.println();
        TravelClass tc = classes[InputHelper.readInt("Travel class", 1, classes.length) - 1];
        boolean intl = InputHelper.readYesNo("International flight");
        LoyaltyTier[] tiers = LoyaltyTier.values();
        System.out.println("   [1] None   [2] Silver   [3] Gold   [4] Platinum");
        LoyaltyTier tier = tiers[InputHelper.readInt("Frequent flyer tier", 1, 4) - 1];

        AllowancePolicy policy = AllowancePolicy.forClass(tc, intl);
        policy.printPolicy(tier);

        ArrayList<Baggage> bags = new ArrayList<>();
        int checked = InputHelper.readInt("How many checked bags", 0, 8);
        for (int i = 1; i <= checked; i++) {
            double w = InputHelper.readDouble("Bag " + i + " weight (kg)", 0.1, 60);
            Baggage b = InputHelper.readYesNo("Bag " + i + " standard size") ? new CheckedBaggage(w) : null;
            if (b == null) {
                int[] d = readDimensions();
                b = new CheckedBaggage(w, d[0], d[1], d[2]);
            }
            addIfValid(bags, b, policy);
        }
        if (InputHelper.readYesNo("Do you have a cabin bag")) {
            addIfValid(bags, new CabinBaggage(InputHelper.readDouble("Cabin bag weight (kg)", 0.1, 30)), policy);
        }

        double total = policy.calculateTotalFees(bags, tier.getExtraPieces());
        ConsoleUI.subHeader("Estimate");
        for (Baggage b : bags) {
            System.out.println(String.format("   %-12s %5.1f kg  %9s  %s", b.getBaggageType(), b.getWeightKg(),
                    ConsoleUI.money(b.getFeeCharged()), b.getFeeBreakdown()));
        }
        System.out.println("   " + ConsoleUI.repeat('-', 40));
        System.out.println("   ESTIMATED TOTAL : " + ConsoleUI.color(ConsoleUI.YELLOW + ConsoleUI.BOLD, ConsoleUI.money(total)));
        if (total > 0) ConsoleUI.info("Tip: upgrading class or joining the frequent flyer programme can reduce these fees.");
    }

    private void addIfValid(ArrayList<Baggage> bags, Baggage b, AllowancePolicy policy) {
        try {
            b.validate(policy);
            bags.add(b);
        } catch (BaggageRejectedException e) {
            ConsoleUI.error(b.getBaggageType() + " of " + b.getWeightKg() + " kg would be REJECTED: " + e.getMessage());
        }
    }

    private void printCabinRules() {
        ConsoleUI.subHeader("Cabin baggage rules");
        System.out.println("   * Cabin bag max size  : 55 x 40 x 23 cm (incl. wheels & handles)");
        System.out.println("   * Personal item       : 40 x 30 x 15 cm, max 5 kg (handbag, laptop bag)");
        System.out.println("   * Liquids             : max 100 ml per container, all in one 1-litre clear bag");
        System.out.println("   * Power banks         : CABIN ONLY, max 100 Wh, never in checked baggage");
        System.out.println("   * Overweight cabin bag: will be gate-checked with a fee");
        ConsoleUI.subHeader("Prohibited in ALL baggage");
        System.out.println("   x Explosives, fireworks, flares          x Flammable liquids / gas (lighter fluid)");
        System.out.println("   x Toxic / corrosive chemicals            x Radioactive material");
        ConsoleUI.subHeader("Not allowed in cabin (check them in)");
        System.out.println("   - Knives / scissors over 6 cm, tools, sports bats, firearms (declared only)");
    }

    private void printSpecialItems() {
        ConsoleUI.subHeader("Special items");
        System.out.println(ConsoleUI.color(ConsoleUI.BOLD, String.format("   %-38s %-10s %-14s", "ITEM", "HANDLING", "USES A PIECE?")));
        for (SpecialItemType t : SpecialItemType.values()) {
            System.out.println(String.format("   %-38s %-10s %-14s", t.getDisplayName(), ConsoleUI.money(t.getHandlingFee()),
                    t.isExemptFromLimits() ? "No (free)" : (t.isCountsAsPiece() ? "Yes" : "No")));
        }
        ConsoleUI.info("Normal overweight / oversize / extra piece fees apply on top of handling fees (except pets & exempt items).");
    }

    private void printLoyaltyBenefits() {
        ConsoleUI.subHeader("SkyLink Miles - frequent flyer benefits");
        for (LoyaltyTier t : LoyaltyTier.values()) {
            System.out.println(String.format("   %-10s : +%d free checked bag(s)   priority boarding: %s",
                    t.getDisplayName(), t.getExtraPieces(), t.hasPriorityBoarding() ? "YES (Group 3)" : "no"));
        }
    }

    /* ===============================================================
     *  6. ADMIN PANEL
     * =============================================================== */
    private void adminMenu() {
        if (!staffLogin(StaffRole.ADMIN)) {
            InputHelper.pause();
            return;
        }
        String[] options = {
            "Add new flight",
            "Update flight status",
            "Cancel a flight",
            "All passengers report",
            "Revenue & baggage report",
            "Payment transaction log",
            "Staff management",
            "People directory (polymorphism demo)"
        };
        while (true) {
            ConsoleUI.printMenu("Admin Panel - " + currentStaff.getFullName(), options, "Back to main menu");
            int choice = InputHelper.readChoice(options.length);
            if (choice == 0) return;
            switch (choice) {
                case 1: addFlight(); break;
                case 2: updateFlightStatus(); break;
                case 3: cancelFlight(); break;
                case 4: allPassengersReport(); break;
                case 5: revenueReport(); break;
                case 6: paymentLog(); break;
                case 7: staffManagement(); break;
                default: peopleDirectory();
            }
            InputHelper.pause();
        }
    }

    private void addFlight() {
        ConsoleUI.header("Add New Flight");
        try {
            String no = InputHelper.readString("Flight number (e.g. SL606)").toUpperCase();
            if (!no.matches("[A-Z]{2}[0-9]{2,4}")) throw new IllegalArgumentException("Flight number must be 2 letters + 2-4 digits.");
            if (findFlight(no) != null) throw new IllegalArgumentException("Flight " + no + " already exists.");
            String oc = InputHelper.readString("Origin airport code (3 letters)").toUpperCase();
            String ocity = InputHelper.readString("Origin city");
            String dc = InputHelper.readString("Destination airport code (3 letters)").toUpperCase();
            String dcity = InputHelper.readString("Destination city");
            if (!oc.matches("[A-Z]{3}") || !dc.matches("[A-Z]{3}")) throw new IllegalArgumentException("Airport codes must be 3 letters.");
            if (oc.equals(dc)) throw new IllegalArgumentException("Origin and destination cannot be the same.");

            LocalDateTime departure;
            String dt = InputHelper.readOptional("Departure 'yyyy-MM-dd HH:mm' (ENTER = in N hours)");
            if (dt.isEmpty()) {
                departure = LocalDateTime.now().plusHours(InputHelper.readInt("Departs in how many hours", 1, 720)).withSecond(0).withNano(0);
            } else {
                departure = LocalDateTime.parse(dt, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));   // may throw
            }
            String gate = InputHelper.readString("Gate");
            boolean intl = InputHelper.readYesNo("International flight");
            String[] aircraft = {"Airbus A320neo", "Boeing 737-800", "Airbus A321neo", "Boeing 787-9"};
            int[] rows = {20, 22, 26, 30};
            for (int i = 0; i < aircraft.length; i++) System.out.println("   [" + (i + 1) + "] " + aircraft[i] + " (" + rows[i] + " rows)");
            int a = InputHelper.readInt("Aircraft", 1, aircraft.length) - 1;

            Flight f = new Flight(no, oc, ocity, dc, dcity, departure, gate, intl, aircraft[a], rows[a]);   // full constructor
            f.setGate(gate);
            f.setStatus(InputHelper.readYesNo("Open check-in now") ? FlightStatus.CHECK_IN_OPEN : FlightStatus.SCHEDULED);
            flights.add(f);
            ConsoleUI.success("Flight " + no + " created.");
            f.printDetails();
        } catch (DateTimeParseException e) {
            ConsoleUI.error("Invalid date/time format. Use yyyy-MM-dd HH:mm, e.g. 2026-12-25 14:30.");
        } catch (IllegalArgumentException e) {
            ConsoleUI.error(e.getMessage());
        }
    }

    private void updateFlightStatus() {
        Flight f = selectFlight("Select flight", false);
        if (f == null) return;
        FlightStatus[] statuses = FlightStatus.values();
        for (int i = 0; i < statuses.length; i++) System.out.println("   [" + (i + 1) + "] " + statuses[i].colored());
        FlightStatus s = statuses[InputHelper.readInt("New status", 1, statuses.length) - 1];
        f.setStatus(s);
        ConsoleUI.success(f.getFlightNumber() + " is now " + s.getDisplayName() + ".");
        ConsoleUI.warning("Tip: use the Gate menu for boarding / gate close so baggage is reconciled properly.");
    }

    private void cancelFlight() {
        Flight f = selectFlight("Select flight to cancel", false);
        if (f == null) return;
        if (f.getStatus() == FlightStatus.DEPARTED || f.getStatus() == FlightStatus.ARRIVED) {
            ConsoleUI.error("A departed flight cannot be cancelled.");
            return;
        }
        if (!InputHelper.readYesNo(ConsoleUI.color(ConsoleUI.RED, "Cancel " + f.getFlightNumber() + " and notify " + f.getBookedCount() + " passenger(s)"))) return;
        f.setStatus(FlightStatus.CANCELLED);
        double refunds = 0;
        for (Passenger p : f.getPassengers()) {
            refunds += p.refundEverything();
            for (Baggage b : p.getBaggageList()) {
                if (b instanceof CheckedBaggage) b.updateStatus(BaggageStatus.OFFLOADED, "Flight cancelled - return to owner");
            }
            System.out.println("   SMS sent to " + p.getFullName() + " (" + p.getPhone() + "): Flight " + f.getFlightNumber() + " cancelled.");
        }
        ConsoleUI.success("Flight cancelled. Total baggage fee refunds: " + ConsoleUI.money(refunds));
    }

    private void allPassengersReport() {
        ConsoleUI.header("All Passengers");
        int total = 0;
        for (Flight f : flights) {
            if (f.getBookedCount() == 0) continue;
            f.printManifest();
            total += f.getBookedCount();
        }
        ConsoleUI.info("Total passengers in system: " + total);
    }

    private void revenueReport() {
        ConsoleUI.header("Revenue & Baggage Report");
        System.out.println(ConsoleUI.color(ConsoleUI.BOLD, String.format("  %-7s %-11s %-4s %-4s %-4s %-5s %-9s %-11s %-11s",
                "FLIGHT", "ROUTE", "PAX", "CHK", "BRD", "BAGS", "WEIGHT", "CHARGED", "COLLECTED")));
        ConsoleUI.line('-');
        double charged = 0, collected = 0, weight = 0;
        int bags = 0;
        Baggage heaviest = null;
        for (Flight f : flights) {
            System.out.println(String.format("  %-7s %-11s %-4d %-4d %-4d %-5d %-9s %-11s %-11s", f.getFlightNumber(), f.getRoute(),
                    f.getBookedCount(), f.getCheckedInCount(), f.getBoardedCount(), f.getTotalCheckedBags(),
                    String.format("%.1fkg", f.getTotalCheckedWeight()), ConsoleUI.money(f.getTotalFees()), ConsoleUI.money(f.getTotalCollected())));
            charged += f.getTotalFees();
            collected += f.getTotalCollected();
            weight += f.getTotalCheckedWeight();
            bags += f.getTotalCheckedBags();
            for (Passenger p : f.getPassengers()) {
                for (Baggage b : p.getBaggageList()) {
                    if (b instanceof CheckedBaggage && (heaviest == null || b.getWeightKg() > heaviest.getWeightKg())) heaviest = b;
                }
            }
        }
        ConsoleUI.line('-');
        System.out.println("   Total fees charged    : " + ConsoleUI.money(charged));
        System.out.println("   Total collected       : " + ConsoleUI.color(ConsoleUI.GREEN, ConsoleUI.money(collected)));
        System.out.println("   Outstanding           : " + ConsoleUI.color(ConsoleUI.RED, ConsoleUI.money(Math.max(0, charged - collected))));
        System.out.println("   Checked bags / weight : " + bags + " bags / " + String.format("%.1f kg", weight)
                + (bags > 0 ? String.format("  (avg %.1f kg)", weight / bags) : ""));
        if (heaviest != null) System.out.println("   Heaviest bag          : " + heaviest.getTrackingId() + " - " + heaviest.getWeightKg() + " kg");
        System.out.println("   Bags rejected today   : " + rejectedBagCount);

        // payment method breakdown using instanceof
        double cash = 0, card = 0, wallet = 0;
        int failed = 0;
        for (Payment p : payments) {
            if (!p.isSuccessful()) { failed++; continue; }
            if (p instanceof CashPayment) cash += p.getAmount();
            else if (p instanceof CardPayment) card += p.getAmount();
            else wallet += p.getAmount();
        }
        ConsoleUI.subHeader("Payments by method");
        double sum = cash + card + wallet;
        System.out.println("   Cash   : " + ConsoleUI.pad(ConsoleUI.money(cash), 12) + ConsoleUI.progressBar(sum == 0 ? 0 : cash * 100 / sum, 25));
        System.out.println("   Card   : " + ConsoleUI.pad(ConsoleUI.money(card), 12) + ConsoleUI.progressBar(sum == 0 ? 0 : card * 100 / sum, 25));
        System.out.println("   Wallet : " + ConsoleUI.pad(ConsoleUI.money(wallet), 12) + ConsoleUI.progressBar(sum == 0 ? 0 : wallet * 100 / sum, 25));
        System.out.println("   Failed transactions: " + failed);
    }

    private void paymentLog() {
        ConsoleUI.header("Payment Transaction Log");
        if (payments.isEmpty()) {
            ConsoleUI.info("No payments yet.");
            return;
        }
        System.out.println(ConsoleUI.color(ConsoleUI.BOLD, String.format("  %-9s %-7s %-18s %10s  %-9s %s", "TXN", "PNR", "METHOD", "AMOUNT", "STATUS", "TIME")));
        ConsoleUI.line('-');
        for (Payment p : payments) {
            String row = String.format("  %-9s %-7s %-18s %10s  %-9s %s", p.getTransactionId(), p.getPnr(), p.getMethodName(),
                    ConsoleUI.money(p.getAmount()), p.isSuccessful() ? "APPROVED" : "DECLINED", p.getTimestamp().format(Flight.TIME_ONLY));
            System.out.println(ConsoleUI.color(p.isSuccessful() ? ConsoleUI.GREEN : ConsoleUI.RED, row));
        }
        if (InputHelper.readYesNo("View a receipt")) {
            String id = InputHelper.readString("Transaction id").toUpperCase();
            for (Payment p : payments) {
                if (p.getTransactionId().equals(id)) {
                    p.printReceipt();
                    return;
                }
            }
            ConsoleUI.error("Transaction not found.");
        }
    }

    private void staffManagement() {
        ConsoleUI.subHeader("Staff members");
        for (Staff s : staffMembers) {
            System.out.println(String.format("   %-6s %-20s %-16s %s", s.getPersonId(), s.getFullName(), s.getRole(), s.getUsername()));
        }
        System.out.println("   [1] Add staff   [2] Change my password   [0] Back");
        int c = InputHelper.readInt("Option", 0, 2);
        try {
            if (c == 1) {
                String name = InputHelper.readString("Full name");
                String user = InputHelper.readString("Username");
                for (Staff s : staffMembers) {
                    if (s.getUsername().equalsIgnoreCase(user)) throw new IllegalArgumentException("Username already taken.");
                }
                String pass = InputHelper.readString("Password (min 6 chars)");
                StaffRole[] roles = StaffRole.values();
                for (int i = 0; i < roles.length; i++) System.out.println("   [" + (i + 1) + "] " + roles[i].getDisplayName());
                StaffRole role = roles[InputHelper.readInt("Role", 1, roles.length) - 1];
                Staff s = new Staff(name, user, pass, role);
                staffMembers.add(s);
                ConsoleUI.success("Staff " + s.getFullName() + " added with id " + s.getPersonId() + ".");
            } else if (c == 2) {
                String oldP = InputHelper.readString("Current password");
                String newP = InputHelper.readString("New password (min 6 chars)");
                if (currentStaff.changePassword(oldP, newP)) ConsoleUI.success("Password changed.");
                else ConsoleUI.error("Current password is wrong.");
            }
        } catch (IllegalArgumentException e) {
            ConsoleUI.error(e.getMessage());
        }
    }

    /** Shows [POLYMORPHISM] clearly: one ArrayList<Person> holds Passengers AND Staff. */
    private void peopleDirectory() {
        ConsoleUI.header("People Directory");
        ArrayList<Person> people = new ArrayList<>();
        people.addAll(staffMembers);
        for (Flight f : flights) people.addAll(f.getPassengers());

        System.out.println(ConsoleUI.color(ConsoleUI.BOLD, String.format("   %-7s %-22s %-18s", "ID", "NAME", "ROLE  (getRole())")));
        for (Person p : people) {
            // getRole() is the SAME call, but the output depends on the real object type
            System.out.println(String.format("   %-7s %-22s %-18s", p.getPersonId(), p.getFullName(), p.getRole()));
        }
        ConsoleUI.info("Same method call p.getRole() -> different result for Passenger and Staff = runtime polymorphism.");
        String id = InputHelper.readOptional("Enter an ID to view full details (ENTER = skip)").toUpperCase();
        if (id.isEmpty()) return;
        for (Person p : people) {
            if (p.getPersonId().equals(id)) {
                p.printDetails();                      // Passenger.printDetails() or Staff.printDetails()
                return;
            }
        }
        ConsoleUI.error("No person with id " + id + ".");
    }

    /* ===============================================================
     *  7. SETTINGS
     * =============================================================== */
    private void settingsMenu() {
        while (true) {
            ConsoleUI.header("Settings / About");
            System.out.println("   [1] Colours    : " + (ConsoleUI.isColorsEnabled() ? "ON" : "OFF") + "  (turn OFF if you see strange symbols)");
            System.out.println("   [2] Animation  : " + (ConsoleUI.isAnimationEnabled() ? "ON" : "OFF"));
            System.out.println("   [3] Logout staff " + (currentStaff == null ? "(nobody logged in)" : "(" + currentStaff.getFullName() + ")"));
            System.out.println("   [4] About / OOP concepts used");
            System.out.println("   [5] Show demo data hints");
            System.out.println("   [0] Back");
            int c = InputHelper.readInt("Option", 0, 5);
            switch (c) {
                case 0: return;
                case 1: ConsoleUI.toggleColors(); ConsoleUI.success("Colours toggled."); break;
                case 2: ConsoleUI.toggleAnimation(); ConsoleUI.success("Animation toggled."); break;
                case 3:
                    if (currentStaff != null) ConsoleUI.success(currentStaff.getFullName() + " logged out.");
                    currentStaff = null;
                    break;
                case 4: printAbout(); InputHelper.pause(); break;
                default: showDemoHints(); InputHelper.pause();
            }
        }
    }

    private void printAbout() {
        ConsoleUI.subHeader("OOP concepts used in this project");
        String[][] concepts = {
            {"Scanner", "InputHelper - every input is read with one Scanner object"},
            {"Class & Object", "Flight, Passenger, Seat, Baggage, Payment ... objects"},
            {"Constructor", "Every class; Person(...) chained with this(...) and super(...)"},
            {"Constructor Overload", "Passenger(3), Flight(3), CabinBaggage(3), CheckedBaggage(3)"},
            {"Method Overloading", "line(), findSeat(), printSeatMap(), addBaggage(), findPassenger()"},
            {"Encapsulation", "private fields + validated setters (name, phone, passport...)"},
            {"Inheritance", "Person->Passenger/Staff, Baggage->Checked->Special (multilevel)"},
            {"Polymorphism", "calculateFee(), validate(), getRole(), authorize() overriding"},
            {"Abstraction", "abstract Person, Baggage, AllowancePolicy, Payment"},
            {"Interface", "Printable, Trackable, Boardable (default+static), PaymentProcessor"},
            {"ArrayList", "flights, passengers, seats, baggage, payments, staff, history"},
            {"Exception", "BaggageRejectedException, BoardingDeniedException, try-catch"},
            {"Enum", "TravelClass, LoyaltyTier, FlightStatus, BaggageStatus ..."}
        };
        for (String[] c : concepts) {
            System.out.println("   " + ConsoleUI.color(ConsoleUI.YELLOW, ConsoleUI.pad(c[0], 22)) + c[1]);
        }
    }

    /* ===============================================================
     *  SAMPLE DATA
     * =============================================================== */
    private void loadSampleData() {
        staffMembers.add(new Staff("System Admin", "01700000000", "admin@skylink.com", "admin", "admin123", StaffRole.ADMIN));
        staffMembers.add(new Staff("Gate Officer Rafiq", "gate", "gate123", StaffRole.GATE_AGENT));
        staffMembers.add(new Staff("Handler Jamal", "bag", "bag123", StaffRole.BAGGAGE_HANDLER));

        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);

        Flight f1 = new Flight("SL101", "DAC", "Dhaka", "DXB", "Dubai", now.plusHours(3), "5", true, "Boeing 737-800", 22);
        Flight f2 = new Flight("SL202", "DAC", "Dhaka", "CXB", "Cox's Bazar", now.plusHours(2), "2", false);   // constructor #2
        Flight f3 = new Flight("SL303", "DAC", "Dhaka", "LHR", "London", now.plusHours(8), "8", true, "Boeing 787-9", 30);
        Flight f4 = new Flight("SL404", "CGP", "Chattogram", "DAC", "Dhaka", now.plusMinutes(45), "1", false, "Airbus A320neo", 18);
        Flight f5 = new Flight("SL505", "DAC", "Dhaka", "ZYL", "Sylhet");                                     // constructor #1
        f1.setStatus(FlightStatus.CHECK_IN_OPEN);
        f2.setStatus(FlightStatus.CHECK_IN_OPEN);
        f3.setStatus(FlightStatus.CHECK_IN_OPEN);
        f4.setStatus(FlightStatus.CHECK_IN_OPEN);
        flights.add(f1);
        flights.add(f2);
        flights.add(f3);
        flights.add(f4);
        flights.add(f5);

        // ---- SL101 Dhaka -> Dubai ----
        Passenger p1 = new Passenger("Rahim Uddin", "BD1234567", "01711000001", "rahim@mail.com", "Bangladeshi", TravelClass.ECONOMY, LoyaltyTier.SILVER);
        seedBooking(f1, p1, "RHM101", "12A", true);
        p1.addBaggage(22.5);                                   // overloaded addBaggage(double)
        p1.addBaggage(new CabinBaggage(6.5));                  // overloaded addBaggage(Baggage)

        Passenger p2 = new Passenger("Sarah Khan", "BE7654321", "01811000002", "sarah@mail.com", "Bangladeshi", TravelClass.BUSINESS, LoyaltyTier.GOLD);
        seedBooking(f1, p2, "SRK101", "3A", true);
        p2.addBaggage(new CheckedBaggage(30.0, 78, 52, 31, "Grey hard case"));
        p2.addBaggage(new SpecialBaggage(SpecialItemType.SPORTS_EQUIPMENT, 14.0, 120, 35, 25));
        p2.addBaggage(new CabinBaggage(9.0));
        p2.makePayment(p2.getTotalBaggageFees());

        Passenger p3 = new Passenger("Tanvir Ahmed", "BF1122334");     // constructor #1 (economy)
        seedBooking(f1, p3, "TNV101", null, false);

        Passenger p4 = new Passenger("John Smith", "UK9988776", "", "john@mail.com", "British", TravelClass.FIRST, LoyaltyTier.PLATINUM);
        seedBooking(f1, p4, "JHS101", "1A", true);
        p4.addBaggage(28.0);
        p4.addBaggage(25.0);

        // ---- SL202 Dhaka -> Cox's Bazar ----
        Passenger p5 = new Passenger("Imran Hossain", "BJ4455667", TravelClass.ECONOMY);   // constructor #2
        seedBooking(f2, p5, "IMR202", null, false);
        Passenger p6 = new Passenger("Farzana Akter", "BK2233445", "01911000006", "", "Bangladeshi", TravelClass.PREMIUM_ECONOMY, LoyaltyTier.NONE);
        seedBooking(f2, p6, "FRZ202", "7A", true);
        p6.addBaggage(18.0);

        // ---- SL303 Dhaka -> London ----
        Passenger p7 = new Passenger("Mahbub Alam", "BL6677889", TravelClass.ECONOMY);
        seedBooking(f3, p7, "MHB303", null, false);
        Passenger p8 = new Passenger("David Lee", "US1239876", "", "david@mail.com", "American", TravelClass.BUSINESS, LoyaltyTier.NONE);
        seedBooking(f3, p8, "DVL303", null, false);

        // ---- SL404 Chattogram -> Dhaka (already boarding) ----
        Passenger p9 = new Passenger("Nusrat Jahan", "BG5566778", TravelClass.ECONOMY);
        seedBooking(f4, p9, "NSJ404", "15F", true);
        p9.addBaggage(25.0);                                   // 20 kg domestic limit -> 5 kg x $8 = $40 unpaid

        Passenger p10 = new Passenger("Karim Hasan", "BH9988776", TravelClass.PREMIUM_ECONOMY);
        seedBooking(f4, p10, "KRM404", "7C", true);
        p10.addBaggage(19.0);

        Passenger p11 = new Passenger("Fahim Chowdhury", "BM3344556", TravelClass.BUSINESS);
        p11.setSpecialAssistance(true);
        seedBooking(f4, p11, "FHM404", "4D", true);
        p11.addBaggage(new SpecialBaggage(SpecialItemType.MOBILITY_AID, 18.0, 90, 60, 40));

        Passenger p12 = new Passenger("Ayesha Siddiqua", "BN7788990", TravelClass.ECONOMY);
        seedBooking(f4, p12, "AYS404", "10B", true);
        p12.addBaggage(new CabinBaggage(5.0));

        Passenger p13 = new Passenger("Mehedi Hasan", "BP1212121", TravelClass.ECONOMY);
        seedBooking(f4, p13, "MHD404", null, false);

        // mark seeded bags as checked in / carried on
        for (Flight f : flights) {
            for (Passenger p : f.getPassengers()) {
                for (Baggage b : p.getBaggageList()) {
                    if (b instanceof CheckedBaggage) b.updateStatus(BaggageStatus.CHECKED_IN, f.getOriginCode() + " Bag Drop - Counter 4");
                    else b.updateStatus(BaggageStatus.CARRIED_ON, "Security screening passed - " + f.getOriginCode());
                }
            }
        }
        f4.setStatus(FlightStatus.BOARDING);                    // group 1 called
    }

    private void seedBooking(Flight f, Passenger p, String pnr, String seatNo, boolean checkIn) {
        p.setPnr(pnr);
        f.addPassenger(p);
        if (seatNo != null) {
            Seat s = f.findSeat(seatNo);
            s.assign(p);
            p.setSeat(s);
        }
        if (checkIn) p.completeCheckIn(f.nextCheckInSequence());
    }
}

/* =====================================================================================
 *  SECTION 12 : MAIN CLASS   (program starts here)
 * ===================================================================================== */
public class FlightBoardingSystem {
    public static void main(String[] args) {
        AirlineSystem system = new AirlineSystem();      // [CLASS & OBJECT] creating the main object
        system.start();
    }
}
