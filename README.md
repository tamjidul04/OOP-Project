# Flight Boarding & Baggage Allowance System

A console-based Java OOP project that simulates an airline's passenger check-in, baggage allowance, boarding gate and baggage tracking workflow. Everything lives in a single file, `FlightBoardingSystem.java`, so it is easy to read and run.

## How to run

You need a JDK (Java 8 or newer).

```bash
javac --release 8 FlightBoardingSystem.java
java FlightBoardingSystem
```

To keep the compiled files in a separate folder:

```bash
javac --release 8 -d out FlightBoardingSystem.java
java -cp out FlightBoardingSystem
```

In an IDE such as Eclipse, IntelliJ or VS Code, create a project, add `FlightBoardingSystem.java` to the `src` folder (default package) and run it. Click inside the console before typing input.

If you see strange symbols such as `[33m` in the menu, turn colours off from Main Menu > Settings > Colours.

## Demo data

Sample data is loaded at start-up so you can test straight away.

| Item | Value |
|---|---|
| Staff logins | `admin / admin123`, `gate / gate123`, `bag / bag123` |
| Checked-in passenger (SL101) | PNR `RHM101`, passport `BD1234567` |
| Not checked-in passenger (SL101) | PNR `TNV101`, passport `BF1122334` |
| Boarding flight with unpaid fee (SL404) | PNR `NSJ404`, passport `BG5566778` |
| Test card | `4111 1111 1111 1111`, expiry `12/30`, CVV `123` |
| Mobile wallet | any number like `01711223344`, PIN `12345` |

## Features

**Passenger services**
- Book a ticket, choose travel class, and get a PNR
- Online check-in with identity checks, security questions and seat selection from a seat map
- Add cabin, personal, checked and special baggage (sports gear, instruments, pets, wheelchairs)
- Dangerous goods declaration
- Automatic baggage fee calculation: extra piece, overweight, oversize, special handling
- Pay fees by cash, card (Luhn check) or mobile wallet (bKash, Nagad, Rocket), with a receipt
- Print a boarding pass and baggage tags
- Change seat, update contact details, cancel a booking with a refund

**Gate and boarding**
- Staff login, start boarding, boarding groups 1 to 5, final call
- Scan boarding passes with ID verification
- Detection of wrong gate, unpaid fees, duplicate scans and groups not yet called
- Close the gate; bags of passengers who did not board are offloaded
- Mark the flight as departed, view the manifest

**Baggage tracking**
- Track a bag by tag number or by PNR, with full status history
- Report missing baggage
- Process flight arrival, send bags to a belt, mark bags as claimed

**Information and admin**
- Flight information display and seat maps
- Allowance comparison for all classes and a fee calculator
- Admin panel: add, update and cancel flights, revenue report, payment log, staff management

## Baggage allowance

| Class | Free checked bags | Weight per bag | Cabin limit |
|---|---|---|---|
| Economy | 1 | 20 kg domestic, 23 kg international | 7 kg |
| Premium Economy | 2 | 23 kg | 10 kg |
| Business | 2 | 32 kg | 14 kg |
| First | 3 | 32 kg | 18 kg |

Frequent flyer tiers add free bags. No single checked bag may exceed 32 kg or 203 cm (length + width + height). Every passenger also gets one free personal item.

## OOP concepts used

Search the source for tags such as `[ENCAPSULATION]` to find each concept.

| Concept | Where |
|---|---|
| Scanner | `InputHelper` reads all keyboard input |
| Class and object | `Flight`, `Passenger`, `Seat`, `Baggage`, `Payment` and more |
| Constructor and overloading | `Passenger`, `Flight`, `CabinBaggage`, `CheckedBaggage`, `Staff` |
| Method overloading | `line()`, `findSeat()`, `printSeatMap()`, `addBaggage()`, `findPassenger()` |
| Encapsulation | private fields with validating setters |
| Inheritance | `Person` > `Passenger` / `Staff`; `Baggage` > `CheckedBaggage` > `SpecialBaggage` |
| Polymorphism | overridden `calculateFee()`, `validate()`, `getRole()`, `authorize()` |
| Abstraction | abstract `Person`, `Baggage`, `AllowancePolicy`, `Payment` |
| Interface | `Printable`, `Trackable`, `Boardable`, `PaymentProcessor` |
| ArrayList | flights, passengers, seats, baggage, payments, staff, tracking history |
| Extras | enums, custom exceptions, static and final members, try-catch |
