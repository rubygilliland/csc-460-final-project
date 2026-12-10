/*
 * Class: ReservationSessionDml
 * Author: Ruby Gilliland
 * Depends on: java.sql.*, java.time.*, java.util.Scanner, SqlDmlHelper, QueryResult
 * Inheritance: does not extend or implement anything
 *
 * Purpose: Provides static DML utility methods for managing charger reservations
 * 			and charging sessions in the Utkarsh's Favorite Company Charging
 * 			Network DBMS. Handles creating future charger reservations with plan-limit,
 * 			connector-compatibility, maintenance, and overlap validation. Deleting unused
 * 			future reservations with weekly hour refunds. Initiating active charging
 * 			sessions with reservation linking and plan-rate lookup, and completing active
 * 			sessions with energy/cost calculation and unpaid bill generation.
 *
 * Public constants/variables: none - all constants are private static final
 * 								and all functionality is exposed through public static methods.
 *
 * Constructors: None (default no-argument constructor. Utility class with
 *               static methods only).
 *
 * Methods:
 *   createReservation(Connection, Scanner) -- Validates eligibility and inserts
 *                                             a new charger reservation.
 *   deleteReservation(Connection, Scanner) -- Deletes an unused future
 *                                             reservation and refunds weekly
 *                                             hours when applicable.
 *   StartAChargingSession(Connection, Scanner) -- Validates availability and
 *                                                starts a new charging session.
 *   EndAChargingSession(Connection, Scanner) -- Completes an active session,
 *                                              records energy used, and issues
 *                                              an unpaid bill.
 */
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

public class ReservationSessionDml {
	private static final String TABLE_PREFIX = "rubygilliland.";
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
	
	
	/*
	 * createReservation(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Prompts the user for a driver email, registered vehicle, charger ID,
	 * 			and future reservation window to book a charger. Validates that the
	 * 			requested duration fits within the driver's weekly plan reservation limit,
	 * 			the vehicle and charger share the same connector type, the charger has no
	 * 			unresolved maintenance tickets, and no overlapping reservations exist before
	 * 			inserting the reservation and updating weekly reservation hours if scheduled
	 * 			for the current calendar week.
	 * 
	 * Pre-conditions: dbconn is an open, valid JDBC connection to the Oracle
	 * 				database with access to the rubygilliland schema tables, and scanner is
	 * 				initialized to read user input from standard input.
	 * 
	 * Post-conditions: If all validation checks pass, a new record is inserted into
	 * 					Reservation, weeklyReservationHours in Driver is incremented when applicable,
	 * 					and confirmation is printed to standard output; otherwise, an error message is
	 * 					displayed and no database modifications occur.
	 * 
	 * Parameters: dbconn - active JDBC Connection to the Oracle database.
	 *             scanner - Scanner instance used to read interactive user input.
	 * 
	 * Returns: void.
	 */
	public static void createReservation(Connection dbconn, Scanner scanner) {
		System.out.println("\n--- Create a Reservation ---\n");
		
		// get driver email from user
		System.out.print("Driver Email: ");
		String driverEmail = scanner.nextLine().trim();
		
		if (driverEmail.isEmpty()) {
			System.out.println("Please enter a valid email.");
			return;
		}
		
		// get all of drivers registered vehicles
		String driverVehiclesSQL = "SELECT vinNumber, make, model, connectorType "
                + "FROM " + TABLE_PREFIX + "Vehicle "
                + "WHERE driverEmail = '" + driverEmail + "'";

		QueryResult driverVehiclesQueryRes = SqlDmlHelper.executeQuery(dbconn, driverVehiclesSQL);
		if ((driverVehiclesQueryRes == null) || driverVehiclesQueryRes.rows.isEmpty()) {
			System.out.println("You have no registered vehicles. Please register a vehicle before making a reservation.");
			return;
		}
		
		// display drivers registered vehicles and allow them to choose which one to make a reservation for
		SqlDmlHelper.modifiedPrintResults(driverVehiclesQueryRes);
		System.out.print("\nPlease enter the number of the vehicle you would like to make a reservation for: ");
		
		String strSelectedVehicle = scanner.nextLine().trim();
		
		int selectedVehicle;
		try {
			selectedVehicle = Integer.parseInt(strSelectedVehicle);
		} catch (NumberFormatException e) {
			System.out.println("\nInvalid selection. Please enter an option from the list of reservations.\n");
			return;
		}
		
		// ensures user does not select a vehicle that is not listed
		if (selectedVehicle < 1 || selectedVehicle > driverVehiclesQueryRes.rows.size()) {
			System.out.println("\nInvalid selection. Please enter an option from the list of vehicles.\n");
			return;
		}
		
		String selectedVinNumber = driverVehiclesQueryRes.rows.get(selectedVehicle - 1)[0];
		String vehicleConnectorType = driverVehiclesQueryRes.rows.get(selectedVehicle - 1)[3];
		
		// prompt user to input chargerID for charger they want to make a reservation on
		System.out.print("\nCharger ID: ");
		
		Integer chargerID = null;
		
		try {
			chargerID = Integer.parseInt(scanner.nextLine().trim());
		} catch (NumberFormatException e) {
			System.out.println("Invalid chargerID input. Please input a number");
			return;
		}
		
		// prompt user to enter start/end time for their requested reservation
		Timestamp startTime = SqlDmlHelper.promptTimestamp(scanner, "Start Time");
		Timestamp endTime = SqlDmlHelper.promptTimestamp(scanner, "End Time");
		
		if (startTime == null || endTime == null) return;
		
		LocalDateTime start = startTime.toLocalDateTime();
		LocalDateTime end = endTime.toLocalDateTime();
		
		// ensures entered times are in the future
		if (!start.isAfter(LocalDateTime.now()) || !end.isAfter(start) 
				|| !start.toLocalDate().equals(end.toLocalDate())) {
			System.out.println("Reservation Error: Must be for future time window and start/end on the same day.");
			return;
		}
		
		String startTimeStr = start.format(TIME_FORMAT);
		String endTimeStr = end.format(TIME_FORMAT);
		
		double requestedHours = Duration.between(start, end).toMinutes() / 60.0;
		
		String planLimitSQL = "SELECT " + TABLE_PREFIX + "Plan.reservationLimit "
							+ "FROM " + TABLE_PREFIX + "Plan "
							+ "JOIN " + TABLE_PREFIX + "Driver ON " + TABLE_PREFIX + "Driver.planID = " + TABLE_PREFIX + "Plan.planID "
							+ "WHERE email = '" + driverEmail + "'";
		
		String currentReservationsSQL = "SELECT weeklyReservationHours "
										+ "FROM " + TABLE_PREFIX + "Driver "
										+ "WHERE email = '" + driverEmail + "'";
		
		String connectorTypeSQL = "SELECT " + TABLE_PREFIX + "Charger.connectorType "
										+ "FROM " + TABLE_PREFIX + "Charger "
										+ "WHERE " + TABLE_PREFIX + "Charger.chargerID = " + chargerID;	
		
		String maintenanceStatusSQL = "SELECT COUNT(*) "
									+ "FROM " + TABLE_PREFIX + "MaintenanceTicket "
									+ "WHERE chargerID = " + chargerID + " AND resolutionDate IS NULL";
		
		String overlappingReservationsSQL = "SELECT COUNT(*) "
											+ "FROM " + TABLE_PREFIX + "Reservation "
											+ "WHERE chargerID = " + chargerID 
											+ " AND startTime < TO_DATE('" + endTimeStr + "', 'YYYY-MM-DD HH24:MI')" 
											+ " AND endTime > TO_DATE('" + startTimeStr + "', 'YYYY-MM-DD HH24:MI')";
		
		String insertSQL = "INSERT INTO " + TABLE_PREFIX + "Reservation "
							+ "VALUES ('" + driverEmail + "', TO_DATE('" + startTimeStr + "', 'YYYY-MM-DD HH24:MI'), " 
							+ "TO_DATE('" + endTimeStr + "', 'YYYY-MM-DD HH24:MI'), " + chargerID + ", '" + selectedVinNumber + "') ";
		
		String updateDriverHoursSQL = "UPDATE " + TABLE_PREFIX + "Driver"
									+ " SET weeklyReservationHours = weeklyReservationHours + " + requestedHours
									+ " WHERE email = '" + driverEmail + "'";
		
		// check if planLimit allows for more reservations
		QueryResult planLimitQueryRes = SqlDmlHelper.executeQuery(dbconn, planLimitSQL);
		QueryResult currentReservationsQueryRes = SqlDmlHelper.executeQuery(dbconn, currentReservationsSQL);
		
		double remainingReservationHours;
		double planLimit;
		double currentReservations;
		
		if (planLimitQueryRes == null || currentReservationsQueryRes == null) {
			return;
		}
		
		try {
			if (!planLimitQueryRes.rows.isEmpty() && !currentReservationsQueryRes.rows.isEmpty()) {
				planLimit = Double.parseDouble(planLimitQueryRes.rows.get(0)[0]);
				currentReservations = Double.parseDouble(currentReservationsQueryRes.rows.get(0)[0]);
			} else {
				System.out.println("Empty query result returned. Please try again.");
				return;
			}
		} catch (NumberFormatException e) {
			System.out.println("Invalid information was entered into database.");
			return;
		}
		
		remainingReservationHours = planLimit - currentReservations;
		
		if  (remainingReservationHours < requestedHours) {
			System.out.println("Requested reservation time exceeds plan reservation hours limit. Please try again.");
			return;
		}
		
		// compare connector types on selected vehicle and selected charger to ensure they match
		QueryResult connectorTypes = SqlDmlHelper.executeQuery(dbconn, connectorTypeSQL);
		String chargerConnectorType;
		
		if (!(connectorTypes == null) && !connectorTypes.rows.isEmpty()) {
			chargerConnectorType = connectorTypes.rows.get(0)[0];
		} else {
			System.out.println("Charger not found. Please try again.");
			return;
		}
		
		if (!vehicleConnectorType.equals(chargerConnectorType)) {
			System.out.println("Selected charger does not match selected vehicles connector type. Please try again and select another charger.");
			return;
		}
		
		// check if selected charger is undergoing maintenance
		QueryResult maintenanceStatusQueryRes = SqlDmlHelper.executeQuery(dbconn, maintenanceStatusSQL);
		String maintenanceStatus;
		
		if (!(maintenanceStatusQueryRes == null) && !maintenanceStatusQueryRes.rows.isEmpty()) {
			maintenanceStatus = maintenanceStatusQueryRes.rows.get(0)[0];
		} else {
			System.out.println("Empty query result returned. Please try again.");
			return;
		}
		
		if (!maintenanceStatus.equals("0")) {
			System.out.println("Selected charger is undergoing maintenance. Please try again and select another charger.");
			return;
		}
		
		// check if selected charger has overlapping reservation(s)
		QueryResult overlappingReservationQueryRes = SqlDmlHelper.executeQuery(dbconn, overlappingReservationsSQL);
		String overlappingReservations;
		
		if (!(overlappingReservationQueryRes == null) && !overlappingReservationQueryRes.rows.isEmpty()) {
			overlappingReservations = overlappingReservationQueryRes.rows.get(0)[0];
		} else {
			System.out.println("Empty query result returned. Please try again.");
			return;
		}
		
		if (!overlappingReservations.equals("0")) {
			System.out.println("Selected charger has overlapping reservation(s). Please try again and select another charger.");
			return;
		}
		
		// insert new reservation into DB
		int rowsInserted = SqlDmlHelper.executeUpdate(dbconn, insertSQL);
		
		
		// subtract reserved hours from driver's plan if reservation was made for current calendar week
		LocalDateTime now = LocalDateTime.now();
		LocalDate thisMonday = now.toLocalDate().minusDays(now.getDayOfWeek().getValue() - 1);
		LocalDate reservationMonday = start.toLocalDate().minusDays(start.getDayOfWeek().getValue() - 1);

		if (thisMonday.equals(reservationMonday)) {
		    int rowsUpdated = SqlDmlHelper.executeUpdate(dbconn, updateDriverHoursSQL);
		    if (rowsUpdated <= 0) {
		        System.out.println("An issue occurred when updating driver hours.");
		        return;
		    }
		}
		
		if (rowsInserted > 0) {
			System.out.println("Reservation successfully created!");
		} else {
			System.out.println("An issue occurred when updating the database. Please try again.");
			return;
		}	
			
	}
	
	/*
	 * deleteReservation(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Prompts the user for a driver email, gets and displays all future
	 * 			reservations for that driver that have not yet been used for a
	 * 			charging session, and deletes the user-selected reservation
	 * 			from the database. Refunds the deleted reservation's hour(s) back to the
	 * 			driver's weeklyReservationHours if the reservation was for the current
	 * 			calendar week.
	 * 
	 * Pre-conditions: dbconn is an open, valid JDBC connection to the Oracle
	 * 				database with access to the rubygilliland schema tables, and scanner is
	 * 				initialized to read user input from standard input.
	 * 
	 * Post-conditions: If a valid unused future reservation is selected, the row is
	 * 				deleted from Reservation, weeklyReservationHours in Driver is adjusted (when
	 * 				applicable), and a confirmation message is printed to standard output; otherwise,
	 * 				an error message is displayed and no records are removed.
	 * 
	 * Parameters: dbconn - active JDBC Connection to the Oracle database.
	 *             scanner - Scanner instance used to read interactive user input.
	 * 
	 * Returns: void.
	 */
	public static void deleteReservation(Connection dbconn, Scanner scanner) {
		System.out.println("\n--- Delete a Reservation ---\n");
		
		// prompt user to enter email
		System.out.print("Driver Email: ");
		String driverEmail = scanner.nextLine().trim();
		
		if (driverEmail.isEmpty()) {
			System.out.println("Please enter a valid email.");
			return;
		}
		
		String today = LocalDateTime.now().format(TIME_FORMAT);
		
		String currentReservationsSQL = "SELECT " + TABLE_PREFIX + "Reservation.ROWID, " 
												+ TABLE_PREFIX + "Reservation.startTime, "
												+ TABLE_PREFIX + "Reservation.endTime, "
												+ TABLE_PREFIX + "Reservation.chargerID, "
												+ TABLE_PREFIX + "Reservation.vinNumber "
										+ "FROM " + TABLE_PREFIX + "Reservation "
										+ "WHERE " + TABLE_PREFIX + "Reservation.driverEmail = '" + driverEmail + "'"
										+ " AND startTime > TO_DATE('" + today + "', 'YYYY-MM-DD HH24:MI')"
										+ " AND NOT EXISTS ("
											+ "	SELECT *"
											+ "	FROM " + TABLE_PREFIX + "ChargingSession "
											+ "WHERE " + TABLE_PREFIX + "Reservation.chargerID = " + TABLE_PREFIX + "ChargingSession.chargerID "
											+ "AND " + TABLE_PREFIX + "Reservation.startTime <= " + TABLE_PREFIX + "ChargingSession.startTime "
											+ "AND " + TABLE_PREFIX + "Reservation.endTime > " + TABLE_PREFIX + "ChargingSession.startTime"
										+ ")";
		
		// check if driver has any current reservations
		QueryResult currentReservationsQueryRes = SqlDmlHelper.executeQuery(dbconn, currentReservationsSQL);
		
		if ((currentReservationsQueryRes == null) || currentReservationsQueryRes.rows.isEmpty()) {
			System.out.println("You have no unused reservations.");
			return;
		}
		
		// display driver's current reservations and allow them to select one for deletion
		SqlDmlHelper.modifiedPrintResults(currentReservationsQueryRes);
		System.out.print("\nPlease enter the number of the reservation you would like to delete: ");
		
		String strSelectedRes = scanner.nextLine().trim();
		int selectedRes;
		
		try {
			selectedRes = Integer.parseInt(strSelectedRes);
		} catch (NumberFormatException e) {
			System.out.println("\nInvalid selection. Please enter an option from the list of reservations.\n");
			return;
		}
		
		if (selectedRes < 1 || selectedRes > currentReservationsQueryRes.rows.size()) {
			System.out.println("\nInvalid selection. Please enter an option from the list of reservations.\n");
			return;
		}
		
		// delete selected reservation from DB
		String selectedRowID = currentReservationsQueryRes.rows.get(selectedRes - 1)[0];
		String selectedStartTime = currentReservationsQueryRes.rows.get(selectedRes - 1)[1];
		String selectedEndTime = currentReservationsQueryRes.rows.get(selectedRes - 1)[2];
		
		String deletion = "DELETE FROM " + TABLE_PREFIX + "Reservation "
						+ "WHERE ROWID = '" + selectedRowID + "'";
		
		int rowsRemoved = SqlDmlHelper.executeUpdate(dbconn, deletion);
		if (rowsRemoved < 1) {
			System.out.println("An issue ocurred with the deletion. Please try again.");
			return;
		} else if (rowsRemoved > 1) {
			System.out.println("More than one row was deleted. DBMS error.");
			return;
		}

		// if deleted reservation was for current week, add deleted reservations hours back to drivers reservation hours for the week (aka refund hours)
		LocalDateTime selectedReservationStartTime = LocalDateTime.parse(selectedStartTime.substring(0, 16), TIME_FORMAT);
		LocalDateTime selectedReservationEndTime = LocalDateTime.parse(selectedEndTime.substring(0, 16), TIME_FORMAT);
		double hoursToRefund = Duration.between(selectedReservationStartTime, selectedReservationEndTime).toMinutes() / 60.0;

		LocalDateTime now = LocalDateTime.now();
		LocalDate thisMonday = now.toLocalDate().minusDays(now.getDayOfWeek().getValue() - 1);
		LocalDate reservationMonday = selectedReservationStartTime.toLocalDate().minusDays(selectedReservationStartTime.getDayOfWeek().getValue() - 1);

		if (thisMonday.equals(reservationMonday)) {
		    String refundHoursSQL = "UPDATE " + TABLE_PREFIX + "Driver "
		                          + "SET weeklyReservationHours = weeklyReservationHours - " + hoursToRefund + " "
		                          + "WHERE email = '" + driverEmail + "'";
		    SqlDmlHelper.executeUpdate(dbconn, refundHoursSQL);
		}

		System.out.println("Your reservation under " + driverEmail + " for " + selectedStartTime + " was successfully deleted.");
		
	}
	
	/*
	 * StartAChargingSession(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Initiates a new active charging session by prompting the user for
	 * 			their account email, vehicle, and the charger ID for their desired charger. Verifies
	 * 			connector compatibility, ensures the charger is not under maintenance or
	 * 			currently in use, confirms no conflicting reservations on the charger,
	 * 			checks that the selected vehicle is not already charging, looks up the
	 * 			driver's plan charging rate, and inserts a new ChargingSession row (and
	 * 			links to reservation held by the driver when applicable).
	 * 
	 * Pre-conditions: dbconn is an open, valid JDBC connection to the Oracle
	 * 				database with access to the rubygilliland schema tables, and scanner is
	 * 				initialized to read user input from standard input.
	 * 
	 * Post-conditions: If all availability and compatibility checks pass, a new
	 * 					ChargingSession row (with endTime set to NULL) is inserted into ChargingSession and
	 * 					confirmation with the applied rate is printed. Otherwise,
	 * 					an error message is displayed and no session is started.
	 * 
	 * Parameters: dbconn - active JDBC Connection to the Oracle database.
	 *             scanner - Scanner instance used to read interactive user input.
	 * 
	 * Returns: void.
	 */
	public static void StartAChargingSession(Connection dbconn, Scanner scanner) {
		// Verify vehicle and charger availability, respect existing reservations, and record the applicable charging rate.
		
		System.out.println("\n--- Start a Charging Session ---\n");
		
		// prompt user to enter email
		System.out.print("Driver Email: ");
		String driverEmail = scanner.nextLine().trim();
		
		if (driverEmail.isEmpty()) {
			System.out.println("Please enter a valid email.");
			return;
		}
		
		String driverVehiclesSQL = "SELECT vinNumber, make, model, connectorType "
					                + "FROM " + TABLE_PREFIX + "Vehicle "
					                + "WHERE driverEmail = '" + driverEmail + "'";

		QueryResult driverVehiclesQueryRes = SqlDmlHelper.executeQuery(dbconn, driverVehiclesSQL);
		
		if ((driverVehiclesQueryRes == null) || driverVehiclesQueryRes.rows.isEmpty()) {
			System.out.println("You have no registered vehicles. Please register a vehicle before starting a charging session.");
			return;
		}
		
		SqlDmlHelper.modifiedPrintResults(driverVehiclesQueryRes);
		System.out.print("\nPlease enter the number of the vehicle you would like to start a charging session for: ");
		
		String strSelectedVehicle = scanner.nextLine().trim();
		
		int selectedVehicle;
		try {
			selectedVehicle = Integer.parseInt(strSelectedVehicle);
		} catch (NumberFormatException e) {
			System.out.println("\nInvalid selection. Please enter an option from the list of vehicles.\n");
			return;
		}
		
		if (selectedVehicle < 1 || selectedVehicle > driverVehiclesQueryRes.rows.size()) {
			System.out.println("\nInvalid selection. Please enter an option from the list of vehicles.\n");
			return;
		}
		
		String selectedVinNumber = driverVehiclesQueryRes.rows.get(selectedVehicle - 1)[0];
		String vehicleConnectorType = driverVehiclesQueryRes.rows.get(selectedVehicle - 1)[3];
		
		System.out.print("\nCharger ID: ");
		
		Integer chargerID = null;
		
		try {
			chargerID = Integer.parseInt(scanner.nextLine().trim());
		} catch (NumberFormatException e) {
			System.out.println("Invalid chargerID input. Please input a number");
			return;
		}
		
		String connectorTypeSQL = "SELECT " + TABLE_PREFIX + "Charger.connectorType "
								+ "FROM " + TABLE_PREFIX + "Charger "
								+ "WHERE " + TABLE_PREFIX + "Charger.chargerID = " + chargerID;	
		
		String maintenanceStatusSQL = "SELECT COUNT(*) "
									+ "FROM " + TABLE_PREFIX + "MaintenanceTicket "
									+ "WHERE chargerID = " + chargerID + " AND resolutionDate IS NULL";
		
		String overlappingSessionsSQL = "SELECT COUNT(*) "
										+ "FROM " + TABLE_PREFIX + "ChargingSession "
										+ "WHERE chargerID = " + chargerID 
										+ " AND endTime IS NULL";
		
		String overlappingVehicleUseSQL = "SELECT COUNT(*) "
										+ "FROM " + TABLE_PREFIX + "ChargingSession "
										+ "WHERE vinNumber = '" + selectedVinNumber + "'" 
										+ " AND endTime IS NULL";
		
		String today = LocalDateTime.now().format(TIME_FORMAT);
		
		String driverUsingReservationSQL = "SELECT startTime "
						                + "FROM " + TABLE_PREFIX + "Reservation "
						                + "WHERE chargerID = " + chargerID 
						                + " AND startTime <= TO_DATE('" + today + "', 'YYYY-MM-DD HH24:MI')" 
						                + " AND endTime > TO_DATE('" + today + "', 'YYYY-MM-DD HH24:MI') "
						                + "AND driverEmail = '" + driverEmail + "'"
						                + " AND vinNumber = '" + selectedVinNumber + "'";

		
		String overlappingReservationsSQL = "SELECT COUNT(*) "
										+ "FROM " + TABLE_PREFIX + "Reservation "
										+ "WHERE chargerID = " + chargerID 
										+ " AND startTime <= TO_DATE('" + today + "', 'YYYY-MM-DD HH24:MI')" 
										+ " AND endTime > TO_DATE('" + today + "', 'YYYY-MM-DD HH24:MI') "
										+ "AND driverEmail <> '" + driverEmail + "'";
		
		String chargingLvlSQL = "SELECT chargingLvl "
								+ "FROM " + TABLE_PREFIX + "Charger "
								+ "WHERE chargerID = " + chargerID;
		
		// compare connector Types to ensure they match
		QueryResult connectorTypes = SqlDmlHelper.executeQuery(dbconn, connectorTypeSQL);
		String chargerConnectorType;
		
		if (!(connectorTypes == null) && !connectorTypes.rows.isEmpty()) {
			chargerConnectorType = connectorTypes.rows.get(0)[0];
		} else {
			System.out.println("Charger not found. Please try again.");
			return;
		}
		
		if (!vehicleConnectorType.equals(chargerConnectorType)) {
			System.out.println("Selected charger does not match selected vehicles connector type. Please try again and select another charger.");
			return;
		}
		
		// check if selected charger is undergoing maintenance
		QueryResult maintenanceStatusQueryRes = SqlDmlHelper.executeQuery(dbconn, maintenanceStatusSQL);
		String maintenanceStatus;
		
		if (!(maintenanceStatusQueryRes == null) && !maintenanceStatusQueryRes.rows.isEmpty()) {
			maintenanceStatus = maintenanceStatusQueryRes.rows.get(0)[0];
		} else {
			System.out.println("Empty query result returned. Please try again.");
			return;
		}
		
		if (!maintenanceStatus.equals("0")) {
			System.out.println("Selected charger is undergoing maintenance. Please try again and select another charger.");
			return;
		}
		
		// ensure there are no overlapping sessions on the selected charger
		QueryResult overlappingSessionsQueryRes = SqlDmlHelper.executeQuery(dbconn, overlappingSessionsSQL);
		if (overlappingSessionsQueryRes == null || overlappingSessionsQueryRes.rows.isEmpty()) {
			System.out.println("Empty query result returned. Please try again.");
			return;
		} else if (!(overlappingSessionsQueryRes.rows.get(0)[0].equals("0"))) {
			System.out.println("Selected charger is currently in use. Please select a different charger.");
			return;
		}
		
		// check if driver has reservation on charger for this time
		boolean driverUsingReservation = false;
		String reservationStartTime = null;
		
		QueryResult driverUsingReservationQueryRes = SqlDmlHelper.executeQuery(dbconn, driverUsingReservationSQL);
		if (driverUsingReservationQueryRes == null) {
			return;
		} else if (!driverUsingReservationQueryRes.rows.isEmpty()) {
			driverUsingReservation = true;
			reservationStartTime = driverUsingReservationQueryRes.rows.get(0)[0];
		}
		
		// ensure there are no overlapping reservations on the selected charger
		QueryResult overlappingReservationsQueryRes = SqlDmlHelper.executeQuery(dbconn, overlappingReservationsSQL);
		if (overlappingReservationsQueryRes == null || overlappingReservationsQueryRes.rows.isEmpty()) {
			System.out.println("Empty query result returned. Please try again.");
			return;
		} else if (!(overlappingReservationsQueryRes.rows.get(0)[0].equals("0"))) {
			System.out.println("Selected charger has overlapping reservation(s). Please try again and select another charger.");
			return;
		}
		
		// ensure the vehicle is not in use
		QueryResult overlappingVehicleUseQueryRes = SqlDmlHelper.executeQuery(dbconn, overlappingVehicleUseSQL);
		if (overlappingVehicleUseQueryRes == null || overlappingVehicleUseQueryRes.rows.isEmpty()) {
			System.out.println("Empty query result returned. Please try again.");
			return;
		} else if (!(overlappingVehicleUseQueryRes.rows.get(0)[0].equals("0"))) {
			System.out.println("Selected vehicle is already in a charging session.");
			return;
		}
		
		// get charging level of selected charger
		QueryResult chargingLvlQueryRes = SqlDmlHelper.executeQuery(dbconn, chargingLvlSQL);
		if (chargingLvlQueryRes == null || chargingLvlQueryRes.rows.isEmpty()) {
			System.out.println("Empty query result returned. Please try again.");
			return;
		} 
		
		String chargingLvl = chargingLvlQueryRes.rows.get(0)[0];
		
		String chargingRateSQL;
		
		// get charging rate based on driver's plan and charger chargingLvl
		if (chargingLvl.equals("DC Fast")) {
			chargingRateSQL = "SELECT " + TABLE_PREFIX + "Plan.pricePerKWhDC "
							+ "FROM " + TABLE_PREFIX + "Plan "
							+ "JOIN " + TABLE_PREFIX + "Driver ON " + TABLE_PREFIX + "Driver.planID = "
							+ TABLE_PREFIX + "Plan.planID "
							+ "WHERE " + TABLE_PREFIX + "Driver.email = '" + driverEmail + "'";
		} else {
			chargingRateSQL = "SELECT " + TABLE_PREFIX + "Plan.pricePerKWhLvl2 "
					+ "FROM " + TABLE_PREFIX + "Plan "
					+ "JOIN " + TABLE_PREFIX + "Driver ON " + TABLE_PREFIX + "Driver.planID = "
					+ TABLE_PREFIX + "Plan.planID "
					+ "WHERE " + TABLE_PREFIX + "Driver.email = '" + driverEmail + "'";
		}
		
		QueryResult chargingRateQueryRes = SqlDmlHelper.executeQuery(dbconn, chargingRateSQL);
		if (chargingRateQueryRes == null || chargingRateQueryRes.rows.isEmpty()) {
			System.out.println("Empty query result returned. Please try again.");
			return;
		} 
		
		double chargingRate;
		try {
			chargingRate = Double.parseDouble(chargingRateQueryRes.rows.get(0)[0]); 
			
		} catch (NumberFormatException e) {
			System.out.println("Invalid information was entered into database.");
			return;
		}
		
		// insert new session into ChargingSessions table
				
		String resEmailVal = "NULL";
		String resStartVal = "NULL";

		if (driverUsingReservation && reservationStartTime != null) {
		    resEmailVal = "'" + driverEmail + "'";
		    resStartVal = "TO_DATE('" + reservationStartTime.substring(0, 16) + "', 'YYYY-MM-DD HH24:MI')";
		}

		String insertSessionSQL = "INSERT INTO " + TABLE_PREFIX + "ChargingSession "
		                        + "VALUES (" + chargerID + ", "
		                        + "TO_DATE('" + today + "', 'YYYY-MM-DD HH24:MI'), "
		                        + "NULL, NULL, " + chargingRate + ", "
		                        + "'" + selectedVinNumber + "', "
		                        + resEmailVal + ", " + resStartVal + ")";

		int rowsInserted = SqlDmlHelper.executeUpdate(dbconn, insertSessionSQL);
		if (rowsInserted > 0) {
		    System.out.println("Charging session started on Charger " + chargerID + " at $" + chargingRate + "/kWh!");
		} else {
		    System.out.println("Failed to start charging session. Please try again.");
		}
	}
	
	/*
	 * EndAChargingSession(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Completes an active charging session for a driver's selected vehicle
	 * 			by recording the current time as endTime (padded by one minute if ended
	 * 			within the start minute), calculating total energy delivered based on the
	 * 			charger's charging level and session duration, computing total cost, updating
	 * 			the ChargingSession record, and creating a corresponding unpaid Bill record.
	 * 
	 * Pre-conditions: dbconn is an open, valid JDBC connection to the Oracle
	 * 				database with access to the rubygilliland schema tables, and scanner is
	 * 				initialized to read user input from standard input.
	 * 
	 * Post-conditions: If the driver has an active charging session and selects a
	 * 					valid vehicle, ChargingSession is updated with endTime and energyUsed, a new
	 * 					'Unpaid' row is inserted into Bill, and a summary of the completed session
	 * 					and billed amount is printed.
	 * 
	 * Parameters: dbconn - active JDBC Connection to the Oracle database.
	 *             scanner - Scanner instance used to read interactive user input.
	 * 
	 * Returns: void.
	 */
	public static void EndAChargingSession(Connection dbconn, Scanner scanner) {
		// Record the end time and energy delivered, calculate the session cost, and create the corresponding charge (bill)
		System.out.println("\n --- End A Charging Session --- \n");
		
		// prompt user to enter email
		System.out.print("Driver Email: ");
		String driverEmail = scanner.nextLine().trim();
		
		if (driverEmail.isEmpty()) {
			System.out.println("Please enter a valid email.");
			return;
		}
		
		String driverVehiclesInSessionSQL = "SELECT v.vinNumber, v.make, v.model, v.connectorType, "
							                + "cs.chargerID, cs.startTime, cs.costPerKWh "
							                + "FROM " + TABLE_PREFIX + "Vehicle v "
							                + "JOIN " + TABLE_PREFIX + "ChargingSession cs "
							                + "ON v.vinNumber = cs.vinNumber "
							                + "WHERE v.driverEmail = '" + driverEmail + "' "
							                + "AND cs.endTime IS NULL";

		// check if user has vehicles currently in charging sessions
		QueryResult driverVehiclesQueryRes = SqlDmlHelper.executeQuery(dbconn, driverVehiclesInSessionSQL);
		
		if ((driverVehiclesQueryRes == null) || driverVehiclesQueryRes.rows.isEmpty()) {
		System.out.println("You have no vehicles currently in a charging session.");
		return;
		}
		
		SqlDmlHelper.modifiedPrintResults(driverVehiclesQueryRes);
		System.out.print("\nPlease enter the number of the vehicle you would like to end the charging session for: ");
		
		String strSelectedVehicle = scanner.nextLine().trim();
		
		int selectedVehicle;
		try {
			selectedVehicle = Integer.parseInt(strSelectedVehicle);
		} catch (NumberFormatException e) {
			System.out.println("\nInvalid selection. Please enter an option from the list of vehicles in charging sessions.\n");
			return;
		}
		
		if (selectedVehicle < 1 || selectedVehicle > driverVehiclesQueryRes.rows.size()) {
			System.out.println("\nInvalid selection. Please enter an option from the list of vehicles.\n");
			return;
		}
		
		// extract chosen vehicle vinNumber and chargerID
		String selectedVinNumber = driverVehiclesQueryRes.rows.get(selectedVehicle - 1)[0];
		
		int chargerID = Integer.parseInt(driverVehiclesQueryRes.rows.get(selectedVehicle - 1)[4]);
		
		// extract startTime and costPerKWh from query on ChargingSession
		String startTime = driverVehiclesQueryRes.rows.get(selectedVehicle - 1)[5].substring(0, 16);
		String costPerKWh = driverVehiclesQueryRes.rows.get(selectedVehicle - 1)[6];
		
		String chargingLvlSQL = "SELECT chargingLvl "
								+ "FROM " + TABLE_PREFIX + "Charger "
								+ "WHERE chargerID = " + chargerID; 
		
		double costPerKWhDouble;
		
		try {
			costPerKWhDouble = Double.parseDouble(costPerKWh);
		} catch (NumberFormatException e) {
			System.out.println("\nInvalid data was entered into database.\n");
			return;
		}
		
		// get charging level of selected charger
		QueryResult chargingLvlQueryRes = SqlDmlHelper.executeQuery(dbconn, chargingLvlSQL);
		if (chargingLvlQueryRes == null || chargingLvlQueryRes.rows.isEmpty()) {
			System.out.println("Empty query result returned. Please try again.");
			return;
		} 
		
		String chargingLvl = chargingLvlQueryRes.rows.get(0)[0];
		
		double energyDeliveredPerMin;
		
		// Level 2 Charger: delivers 0.1 kWh per minute
		if (chargingLvl.equals("Level 2")) {
			energyDeliveredPerMin = 0.1;
			
		// DC Charger: delivers 2.5 kWh per minute
		} else {
			energyDeliveredPerMin = 2.5;
		}
		LocalDateTime startTimeLDT = LocalDateTime.parse(startTime, TIME_FORMAT);

		LocalDateTime timeEnded = LocalDateTime.now();
		
		// if user immediately ends a charging session, pads to 1 minute
		if (!timeEnded.isAfter(startTimeLDT) || timeEnded.format(TIME_FORMAT).equals(startTime)) {
		    timeEnded = startTimeLDT.plusMinutes(1);
		}
		String timeEndedStr = timeEnded.format(TIME_FORMAT);
		
		
		double sessionDurationMinutes = Duration.between(startTimeLDT, timeEnded).toMinutes();
		
		double energyDelivered = sessionDurationMinutes * energyDeliveredPerMin;
		
		double sessionCost = energyDelivered * costPerKWhDouble;
		
		// update charging session with endTime and energyUsed
		
		
		String updateChargingSessionSQL = "UPDATE " + TABLE_PREFIX + "ChargingSession"
										+ " SET endTime = TO_DATE('" + timeEndedStr + "', 'YYYY-MM-DD HH24:MI')"
										+ ", energyUsed = " + energyDelivered
										+ " WHERE chargerID = " + chargerID 
										+ " AND startTime = TO_DATE('" + startTime + "', 'YYYY-MM-DD HH24:MI')";
		
		int rowsUpdated = SqlDmlHelper.executeUpdate(dbconn, updateChargingSessionSQL);
		
		if (rowsUpdated <= 0) {
	        System.out.println("An issue occurred when updating specified charging session.");
	        return;
	    } else if (rowsUpdated > 1) {
	    	System.out.println("More than one charging session was updated. DB error.");
	        return;
	    }
		
		// create and insert new bill into DB
		
		// chargerID, sessionStartTime, dateIssued as ChargingSession.endTime, amount as sessionCost, paymentStatus as 'Unpaid', paymentDate as NULL, driverEmail
		String insertionSQL = "INSERT INTO " + TABLE_PREFIX + "Bill "
							+ "VALUES(" + chargerID + ", TO_DATE('" + startTime + "', 'YYYY-MM-DD HH24:MI'), " + sessionCost
							+ ", TO_DATE('" + timeEndedStr + "', 'YYYY-MM-DD HH24:MI'), 'Unpaid', "
							+ "NULL, '" + driverEmail + "')";
		
		int rowsInserted = SqlDmlHelper.executeUpdate(dbconn, insertionSQL);
		if (rowsInserted <= 0) {
	        System.out.println("An issue occurred when creating a new Bill.");
	        return;
	    } else if (rowsInserted > 1) {
	    	System.out.println("More than one Bill was created. DB error.");
	        return;
	    }
		
		System.out.println("Charging session for vehicle " + selectedVinNumber + " successfully ended at " + timeEndedStr + "!");
		
		String roundedSessionCost = String.format("%.2f", sessionCost);
		System.out.println("A bill of $" + roundedSessionCost + " has been issued to " + driverEmail);
		
	}
}
