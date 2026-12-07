import java.sql.Connection;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class SqlDml {
	private static final String TABLE_PREFIX = "rubygilliland.";
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
	
	private static Timestamp promptTimestamp(Scanner scanner, String label) {
        System.out.print(label + " (YYYY-MM-DD HH:MM): ");
        String input = scanner.nextLine().trim();
        try {
            return Timestamp.valueOf(LocalDateTime.parse(input, TIME_FORMAT));
        } catch (DateTimeParseException e) {
            System.out.println("Invalid format. Expected YYYY-MM-DD HH:MM.");
            return null;
        }
    }
	
	public static void createReservation(Connection dbconn, Scanner scanner) {
		System.out.println("\n--- Create a Reservation ---\n");
		
		System.out.print("Driver Email: ");
		String driverEmail = scanner.nextLine().trim();
		
		System.out.print("\nVehicle VIN: ");
		String vinNumber = scanner.nextLine().trim();
		
		System.out.print("\nCharger ID: ");
		
		Integer chargerID = null;
		
		try {
			chargerID = Integer.parseInt(scanner.nextLine().trim());
		} catch (NumberFormatException e) {
			System.out.println("Invalid chargerID input. Please input a number");
			return;
		}
		
		Timestamp startTime = promptTimestamp(scanner, "Start Time");
		Timestamp endTime = promptTimestamp(scanner, "End Time");
		
		if (startTime == null || endTime == null) return;
		
		LocalDateTime start = startTime.toLocalDateTime();
		LocalDateTime end = endTime.toLocalDateTime();
		
		if (!start.isAfter(LocalDateTime.now()) || !end.isAfter(start) 
				|| !start.toLocalDate().equals(end.toLocalDate())) {
			System.out.println("Reservation Error: Must be for future time window and start/end on the same day.");
			return;
		}
		
		double requestedHours = Duration.between(start, end).toMinutes() / 60.0;
		
		String planLimitSQL = "SELECT " + TABLE_PREFIX + "Plan.reservationLimit "
							+ "FROM " + TABLE_PREFIX + "Plan "
							+ "JOIN " + TABLE_PREFIX + "Driver ON " + TABLE_PREFIX + "Driver.planID = " + TABLE_PREFIX + "Plan.planID "
							+ "WHERE email = " + driverEmail;
		
		String currentReservationsSQL = "SELECT reservationCnt "
										+ "FROM " + TABLE_PREFIX + "Driver "
										+ "WHERE email = " + driverEmail;
		
		// check if planLimit allows for more reservations
		
		String ConnectorTypeSQL = "SELECT " + TABLE_PREFIX + "Vehicle.connectorType, " + TABLE_PREFIX + "Charger.connectorType "
										+ "FROM " + TABLE_PREFIX + "Vehicle, " + TABLE_PREFIX + "Charger "
										+ "WHERE " + TABLE_PREFIX + "Vehicle.vinNumber = " + vinNumber 
										+ " AND " + TABLE_PREFIX + "Charger.chargerID = " + chargerID;

		// compare connector Types to ensure they match
		
		String maintenanceStatusSQL = "SELECT COUNT(*) "
									+ "FROM " + TABLE_PREFIX + "MaintenanceTicket "
									+ "WHERE chargerID = " + chargerID + " AND resolutionDate IS NULL";
		
		String overlappingReservationsSQL = "SELECT COUNT(*) "
											+ "FROM " + TABLE_PREFIX + "Reservation "
											+ "WHERE chargerID = " + chargerID + " AND startTime < " + startTime 
											+ " AND endTime > " + endTime;
		
		String insertSQL = "INSERT INTO " + TABLE_PREFIX + " Reservation "
							+ "VALUES (" + driverEmail + ", " + startTime + ", " + endTime + ", " + chargerID + ", " + vinNumber + ") ";
	}

}
