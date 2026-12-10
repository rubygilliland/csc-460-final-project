import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.List;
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
	
	/*
	 * registerDriver(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Registers a driver by asking the user for info such as
	 * name, last name, email, phone #, and plan selection. Once info
	 * is collected & validated, the user will be registered & inserted 
	 * into the Driver table.
	 * 
	 * Pre-conditions: A connection to the DB has been established and 
	 * the scanner for user input has been initialized. In order to 
	 * successfully register there must exist at least one pricing plan. 
	 * 
	 * Post-conditions: If driver successfully registered, a new driver 
	 * is added to the Driver table. Otherwise, an error is displayed 
	 * & no driver is added.
	 * 
	 * Parameters: dbconn is the connection to the oracle DB, and scanner
	 * is used to accept user input.
	 * 
	 * Returns: void.
	 */
	public static void registerDriver(Connection dbconn, Scanner scanner) {
		System.out.println("\n--- Register a Driver ---\n");

		// get driver first name, last name, email and phone # from user
		System.out.println("Enter first name: ");
		String fName = scanner.nextLine().trim();
		
		System.out.println("Enter last name: ");
		String sName = scanner.nextLine().trim();
		
		System.out.println("Enter email: ");
		String email = scanner.nextLine().trim();
		
		System.out.println("Enter phone number: ");
		String phone = scanner.nextLine().trim();
		
		// ensure no required fields left blank
		if (fName.isEmpty() || sName.isEmpty() || email.isEmpty() || phone.isEmpty()) {
			System.out.println("One or more fields were left blank, all fields are required.");
			return;
		}
		
		// get the driver with email entered from user
		String emailCheckSQL = "SELECT email "+ "FROM " + TABLE_PREFIX + "Driver " + "WHERE email = '" + email + "'";
		
		// execute query and check if email already belongs to a driver
		try (Statement stmt = dbconn.createStatement()){
			ResultSet rs = stmt.executeQuery(emailCheckSQL);
			
			if(rs.next()) {
				System.out.println("Driver email already exists.");
				return;
			}
		} catch (SQLException e) {
			System.err.println("SQLException: Error checking email.");
			System.err.println("\tMessage:   " + e.getMessage());
            System.err.println("\tSQLState:  " + e.getSQLState());
            System.err.println("\tErrorCode: " + e.getErrorCode());
            return;
		}
		
		// get all existing pricing plans 
		String planSQL = "SELECT * "+ "FROM " + TABLE_PREFIX + "Plan ";
		QueryResult plans = SqlDmlHelper.executeQuery(dbconn, planSQL);
		
		// return if query failed
		if (plans == null) {
			return;
		}
		// ensure at least one pricing plan available
		if(plans.rows.isEmpty()) {
			System.out.println("No plans currently available.");
			return;
		}
		
		// display available pricing plans
		System.out.println("\nAvailable Plans: ");
		SqlDmlHelper.printResults(plans);
		
		// get/validate the selected planID from user
		System.out.println("\nSelect a planID: ");
		String planID = scanner.nextLine().trim();
		
		if(!planIDExists(plans, planID)) {
			System.out.println("Invalid PlanID entered.");
			return;
		}
		
		// All validation passed, prepare to insert driver/register driver
		// initialize registration date to sysdate and weekly reservation hrs to 0.
		String insertDriverSQL = "INSERT INTO " + TABLE_PREFIX + "Driver " 
		+ "(email, fName, sName, phone, registrationDate, weeklyReservationHours, "
		+ "planID) " + "VALUES ('" + email + "', '" + fName + "', '" + sName + "', '" 
		+ phone + "', " + "SYSDATE, 0, " + planID + ")";
		
		// execute insertion and check if it was successful
		int rowsInserted = SqlDmlHelper.executeUpdate(dbconn, insertDriverSQL);
		if(rowsInserted == 1) {
			System.out.println("Driver successfully registered!");
		} else {
			System.out.println("Failed to register driver.");
		}
	}
	
	/*
	 * registerVehicle(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Registers a vehicle by asking the user for info such as
	 * the driver's email, VIN, make, model, year, license plate, battery
	 * capacity, & connector type. Once info is collected & validated, 
	 * the vehicle will be registered & inserted into the Vehicle table.
	 * 
	 * Pre-conditions: A connection to the DB has been established and 
	 * the scanner for user input has been initialized. In order to 
	 * successfully register, a driver with the corresponding email must
	 * exist, & the VIN must not already exist in the Vehicle table. 
	 * 
	 * Post-conditions: If a vehicle successfully registered, a new vehicle 
	 * is added to the Vehicle table. Otherwise, an error is displayed 
	 * & no vehicle is added.
	 * 
	 * Parameters: dbconn is the connection to the oracle DB, and scanner
	 * is used to accept user input.
	 * 
	 * Returns: void.
	 */
	public static void registerVehicle(Connection dbconn, Scanner scanner) {
		System.out.println("\n--- Register a Vehicle ---\n");
		
		// get driver email, and other requuired vehicle info
		System.out.println("Enter driver's email: ");
		String email = scanner.nextLine().trim();
		
		System.out.println("Enter VIN: ");
		String vinNumber = scanner.nextLine().trim();
		
		System.out.println("Enter vehicle make: ");
		String make = scanner.nextLine().trim();
		
		System.out.println("Enter vehicle model: ");
		String model = scanner.nextLine().trim();
		
		System.out.println("Enter vehicle year (must be between 1990-2026): ");
		String yr = scanner.nextLine().trim();
		
		System.out.println("Enter license plate: ");
		String licensePlate = scanner.nextLine().trim();
		
		System.out.println("Enter battery capacity (must be > 0): ");
		String batteryCapacity = scanner.nextLine().trim();
		
		System.out.println("Enter connector type (J1772, CCS, NACS, CHAdeMO): ");
		String connectorType = scanner.nextLine().trim();
		
		// ensure no required fields left blank
		if (email.isEmpty() || vinNumber.isEmpty() || make.isEmpty() || model.isEmpty() 
				|| yr.isEmpty() || licensePlate.isEmpty() || batteryCapacity.isEmpty() 
				|| connectorType.isEmpty()) {
			System.out.println("One or more fields were left blank, all fields are required.");
			return;
		}
		
		int vehicleYear;
		double capacity;
		
		// ensure that vehicle year is a valid integer and capacity is valid double
		try {
			vehicleYear = Integer.parseInt(yr);
			capacity = Double.parseDouble(batteryCapacity);
		} catch (NumberFormatException e) {
			System.out.println("Invalid year or battery capacity.");
			return;
		}
		
		// validate vehicle year, battery capacity, and connector type
		if (vehicleYear < 1990 || vehicleYear > 2026) {
			System.out.println("Vehicle year must be between 1990 and 2026.");
			return;
		}
		if (capacity <= 0) {
			System.out.println("Battery capacity must be greater than 0.");
			return;
		}
		if (!connectorType.equals("J1772") && !connectorType.equals("CCS") 
				&& !connectorType.equals("NACS") && !connectorType.equals("CHAdeMO")) {
			System.out.println("Connector type must be one of the following: J1772, CCS, NACS, CHAdeMO.");
			return;
		}
		
		// prepare to check if the VIN already exists
		String vinCheckSQL = "SELECT vinNumber "+ "FROM " + TABLE_PREFIX + "Vehicle " 
				+ "WHERE vinNumber = '" + vinNumber + "'";
		
		// execute query and check if the vin already exists/ vehicle already registered
		try (Statement stmt = dbconn.createStatement()){
			ResultSet rs = stmt.executeQuery(vinCheckSQL);
			
			if(rs.next()) {
				System.out.println("A vehicle with this VIN already exists.");
				return;
			}
		} catch (SQLException e) {
			System.err.println("SQLException: Error checking VIN.");
			System.err.println("\tMessage:   " + e.getMessage());
            System.err.println("\tSQLState:  " + e.getSQLState());
            System.err.println("\tErrorCode: " + e.getErrorCode());
            return;
		}
		
		// prepare to check if the driver exists
		String driverCheckSQL = "SELECT email "+ "FROM " + TABLE_PREFIX + "Driver " 
				+ "WHERE email = '" + email + "'";
		
		// execute query and check if the driver registered 
		try (Statement stmt = dbconn.createStatement()){
			ResultSet rs = stmt.executeQuery(driverCheckSQL);
			
			if(!rs.next()) {
				System.out.println("No driver registered with this email.");
				return;
			}
		} catch (SQLException e) {
			System.err.println("SQLException: Error checking driver.");
			System.err.println("\tMessage:   " + e.getMessage());
            System.err.println("\tSQLState:  " + e.getSQLState());
            System.err.println("\tErrorCode: " + e.getErrorCode());
            return;
		}
		
		// prepare to insert/register vehicle 
		String insertVehicleSQL = "INSERT INTO " + TABLE_PREFIX + "Vehicle " 
		+ "(vinNumber, make, model, yr, licensePlate, batteryCapacity, "
		+ "connectorType, driverEmail) " + "VALUES ('" + vinNumber + "', '" + make + "', '" + model + "', " 
		+ vehicleYear + ", '" + licensePlate + "', " + capacity + ", '" + connectorType + "', '" + email + "')";
		
		// execute insertion and check if it was successful
		int rowsInserted = SqlDmlHelper.executeUpdate(dbconn, insertVehicleSQL);
		if(rowsInserted == 1) {
			System.out.println("Vehicle successfully registered!");
		} else {
			System.out.println("Failed to register vehicle.");
		}
	}
	
	// Reserve a charger for a vehicle. Verify the driver’s plan limit, connector compatibility, maintenance status, and conflicting reservations before inserting the record.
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
	
	// Delete a future reservation that has not been used for a charging session.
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
	 * recordPayment(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Mark an unpaid bill as 'paid' and record payment date.
	 * 
	 * Pre-conditions: A connection to the DB has been established and 
	 * the scanner for user input has been initialized. There must be 
	 * a registered driver with an unpaid bill in order to record a 
	 * payment.
	 * 
	 * Post-conditions: If payment was successfully recorded, payment 
	 * status in Bill will be marked as 'paid' and payment date will be 
	 * set to the current date/time. Otherwise, an approriate error or 
	 * message will be displayed and no changes will be made to the DB.
	 * 
	 * Parameters: dbconn is the connection to the oracle DB, and scanner
	 * is used to accept user input.
	 * 
	 * Returns: void.
	 */
	public static void recordPayment(Connection dbconn, Scanner scanner){
		System.out.println("\n--- Record a Payment ---\n");
		
		// get driver email from user and ensure field was not left blank
		System.out.println("Enter driver's email: ");
		String email = scanner.nextLine().trim();
		
		if (email.isEmpty()) {
			System.out.println("Email field is required.");
			return;
		}
		
		// prepare to check if the driver exists
		String emailCheckSQL = "SELECT email "+ "FROM " + TABLE_PREFIX + "Driver " + "WHERE email = '" + email + "'";
		
		// execute query and check if driver is registered
		try (Statement stmt = dbconn.createStatement()){
			ResultSet rs = stmt.executeQuery(emailCheckSQL);
			
			if(!rs.next()) {
				System.out.println("Driver email doesn't exist.");
				return;
			}
		} catch (SQLException e) {
			System.err.println("SQLException: Error checking email.");
			System.err.println("\tMessage:   " + e.getMessage());
            System.err.println("\tSQLState:  " + e.getSQLState());
            System.err.println("\tErrorCode: " + e.getErrorCode());
            return;
		}
		
		// prepare to check for all unpaid bills for the driver
		// format the sessionStarttime to preserve full date/time
		String unpaidBillsSQL = "SELECT chargerID, "
				+ "TO_CHAR(sessionStartTime, 'YYYY-MM-DD HH24:MI:SS') AS sessionStartTime, " 
				+ "amount, issueDate, paymentStatus, paymentDate, driverEmail " 
				+ "FROM " + TABLE_PREFIX + "Bill " 
				+ "WHERE driverEmail = '" + email + "' " + "AND paymentStatus = 'Unpaid'";
		
		// execute query and check if there are any unpaid bills
		QueryResult bills = SqlDmlHelper.executeQuery(dbconn, unpaidBillsSQL);
		
		if (bills == null) {
			return;
		}
	
		if (bills.rows.isEmpty()) {
			System.out.println("There are no unpaid bills!");
			return;
		}
		
		// display the unpaid bills
		System.out.println("\nUnpaid bills: ");
		printBills(bills);
		
		// collect the bill number from user
		System.out.println("Select a bill (by number): ");
		String selectedBillNumber = scanner.nextLine().trim();	
		
		// check that the bill number is a valid integer
		int billNumber;
		try {
			billNumber = Integer.parseInt(selectedBillNumber);
		} catch(NumberFormatException e) {
			System.out.println("Invalid selection");
			return;
		}
		
		// ensure bill number is within the valid range
		if (billNumber < 1 || billNumber > bills.rows.size()) {
			System.out.println("Invalid bill number.");
			return;
		}
		
		// get selected bill using 0 based index
		String[] selectedBill = bills.rows.get(billNumber -1);
		
		// get the two attributes of the bill's primary key
		String chargerID = selectedBill[0];
		String sessionStartTime = selectedBill[1];
		
		// prepare to update payment status and payment date
		String updateBillSQL = "UPDATE " + TABLE_PREFIX + "Bill " + "SET paymentStatus = 'Paid', "
		        + "paymentDate = SYSDATE " + "WHERE chargerID = " + chargerID + " "
		        + "AND sessionStartTime = TO_DATE('" + sessionStartTime + "', 'YYYY-MM-DD HH24:MI:SS') "
		        + "AND paymentStatus = 'Unpaid'";

		// execute update and check if payment was successfully recorded
		int rowsUpdated = SqlDmlHelper.executeUpdate(dbconn, updateBillSQL);
		if (rowsUpdated == 1) {
			System.out.println("Payment was successful!");
		} 
		else if (rowsUpdated == 0) {
			System.out.println("Bill has already been paid.");
		} 
		else {
			System.out.println("Payment Failed.");
		}
	}
	
	/*
	 * updateChargingRates(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Update the Level 2 or DC Fast charging rate for an 
	 * existing pricing plan.
	 * 
	 * Pre-conditions: A connection to the DB has been established and 
	 * the scanner for user input has been initialized. There must be 
	 * at least one plan in Plant table in order to update a charging
	 * rate.
	 * 
	 * Post-conditions: If all input passes validation and update is 
	 * successful, the charging rate for an existing pricing plan will 
	 * be updated. The change does not affect the recorded rates or 
	 * costs of earlier charging sessions. Otherwise, and appropriate 
	 * message will be displayed and no changes will be made to the DB.
	 * 
	 * Parameters: dbconn is the connection to the oracle DB, and scanner
	 * is used to accept user input. 
	 * 
	 * Returns: void.
	 */
	public static void updateChargingRates(Connection dbconn, Scanner scanner){
		System.out.println("\n--- Update Charging Rates ---\n");
		
		// prepare to get all pricing plans and execute query
		String planSQL = "SELECT * "+ "FROM " + TABLE_PREFIX + "Plan ";
		QueryResult plans = SqlDmlHelper.executeQuery(dbconn, planSQL);
		
		// return if query failed
		if (plans == null) {
			return;
		}
		// check if there are any plans available
		if(plans.rows.isEmpty()) {
			System.out.println("No plans currently available.");
			return;
		}
		
		// display the available plans
		System.out.println("\nAvailable Plans: ");
		SqlDmlHelper.printResults(plans);
		
		// collect selected planID from user
		System.out.println("\nSelect a planID: ");
		String planID = scanner.nextLine().trim();
		
		// check if a valid planID was entered
		if(!planIDExists(plans, planID)) {
			System.out.println("Invalid PlanID entered.");
			return;
		}
		
		// ask user which charging rate to update
		System.out.println("\nUpdate the Level 2 or DC Fast charging rate?");
		System.out.println("1. Level 2");
		System.out.println("2. DC Fast");
		String selection = scanner.nextLine().trim();
		
		// determine which charging rate column to update
		String chargingRateColumn;
		if (selection.equals("1")) {
			chargingRateColumn = "pricePerKWhLvl2";
		}
		else if (selection.equals("2")) {
			chargingRateColumn = "pricePerKWhDC";
		}
		else {
			System.out.println("Invalid charging rate selected.");
			return;
		}
		
		// collect the new charging rate from user
		System.out.println("\nEnter the new charging rate per kWh: ");
		String rate = scanner.nextLine().trim();
		
		double rateEntered;
		
		// confirm the rate is a valid double
		try {
			rateEntered = Double.parseDouble(rate);
		} catch (NumberFormatException e) {
			System.out.println("Invalid rate.");
			return;
		}
		
		if (rateEntered < 0) {
			System.out.println("Rate can't be negative.");
			return;
		}
		
		// validation passed, prepare to update the selected charging rate 
		String updateChargingRateSQL = "UPDATE " + TABLE_PREFIX + "Plan " + "SET " + chargingRateColumn 
				+ " = " + rateEntered + " " + "WHERE planID = " + planID;
		
		// execute update and check if it was successful
		int rowsUpdated = SqlDmlHelper.executeUpdate(dbconn, updateChargingRateSQL);
		if (rowsUpdated == 1) {
		    System.out.println("Charging rate successfully updated!");
		} else {
		    System.out.println("Failed to update charging rate.");
		}
	}
	
	/*
	 * openMaintenanceTicket(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Open a maintenance ticket for an existing charger by 
	 * recording the issue, a user–provided opening date and time, 
	 * and assigning an existing technician. Reject the operation 
	 * if the charger is currently in use.
	 * 
	 * Pre-conditions: A connection to the DB has been established and 
	 * the scanner for user input has been initialized. There must be 
	 * a at least one charger and one existing technician. In order to 
	 * open a maintenance ticket the charger can't be in use.
	 * 
	 * Post-conditions: If all input passed validation and the insertion 
	 * is successful, then the ticket will be inserted into the 
	 * MaintenanceTicket table with a generated ticket ID. Resolution date
	 * and repair notes will initially be NULL. Charger can't be used 
	 * until all maintenance tickets have been resolved. Otherwise, an
	 * appropriate message will be displayed and no changes to DB.
	 * 
	 * Parameters: dbconn is the connection to the oracle DB, and scanner
	 * is used to accept user input.
	 * 
	 * Returns: void.
	 */
	public static void openMaintenanceTicket(Connection dbconn, Scanner scanner){
	    System.out.println("\n--- Open a Maintenance Ticket ---\n");

		// get chargerID from user and ensure field was not left blank
	    System.out.println("Enter charger ID: ");
	    String chargerID = scanner.nextLine().trim();

	    if (chargerID.isEmpty()) {
	        System.out.println("Charger ID is required.");
	        return;
	    }

	    int id;
	    
	    // ensure id is a valid integer
	    try {
	        id = Integer.parseInt(chargerID);
	    } catch (NumberFormatException e) {
	        System.out.println("Invalid charger ID.");
	        return;
	    }
	    
	    // prepare check if charger exists
	    String chargerIDCheckSQL = "SELECT chargerID " + "FROM " + TABLE_PREFIX + "Charger "
	    		+ "WHERE chargerID = " + id;
	    
	    // check if the charger with the entered chargerID exists
	    try (Statement stmt = dbconn.createStatement()){
	    	ResultSet rs = stmt.executeQuery(chargerIDCheckSQL);
	    	
	    	if(!rs.next()) {
	    		System.out.println("Charger with that ID doesn't exist.");
	    		return;
	    	}
			
		} catch (SQLException e) {
			System.err.println("SQLException: Error checking charger.");
			System.err.println("\tMessage:   " + e.getMessage());
            System.err.println("\tSQLState:  " + e.getSQLState());
            System.err.println("\tErrorCode: " + e.getErrorCode());
            return;
		}
	    
	    // prepare to check for an active charging session
	    String activeSessionSQL = "SELECT chargerID " + "FROM " + TABLE_PREFIX + "ChargingSession "
	    		+ "WHERE chargerID = " + id + " " + "AND endTime IS NULL";
	    
	    // rejects operation if charger is in use
	    try (Statement stmt = dbconn.createStatement()){
	    	ResultSet rs = stmt.executeQuery(activeSessionSQL);
	    	
	    	if(rs.next()) {
	    		System.out.println("Charger is being used, can't open a maintenance ticket.");
	    		return;
	    	}
			
		} catch (SQLException e) {
			System.err.println("SQLException: Error checking charger sessions.");
			System.err.println("\tMessage:   " + e.getMessage());
            System.err.println("\tSQLState:  " + e.getSQLState());
            System.err.println("\tErrorCode: " + e.getErrorCode());
            return;
		}
	    
	    // collect issue category from user and confirm it's not left blank
	    System.out.println("Enter issue category: ");
	    String issueCategory = scanner.nextLine().trim();
	    
	    if(issueCategory.isEmpty()){
	    	System.out.println("Issue category is required.");
	    	return;
	    }
	    
	    // get and validate the opening date/time from user
	    Timestamp openDate = SqlDmlHelper.promptTimestamp(scanner, "Enter ticket open date and time");
	    
	    // return if an invalid date or time was entered
	    if(openDate == null) {
	    	return;
	    }
	    
	    // prepare to collect all existing technicians
	    String techniciansSQL = "SELECT * " + "FROM " + TABLE_PREFIX + "Technician";
	    
	    // execute query and check if the query failed or there are none available
	    QueryResult technicians = SqlDmlHelper.executeQuery(dbconn, techniciansSQL);
	    
	    if (technicians == null) {
	    	return;
	    }
	    if (technicians.rows.isEmpty()) {
	    	System.out.println("No technicians available.");
	    	return;
	    }
	    
	    // display all available technicians
	    System.out.println("\nAvailable Technicians: ");
	    SqlDmlHelper.printResults(technicians);
	    
	    // get and validate the selected technicianID
	    System.out.println("\nSelect a technicianID: ");
	    String technicianID = scanner.nextLine().trim();	
	    
	    if(!technicianIDExists(technicians, technicianID)) {
	    	System.out.println("Invalid technicianID entered.");
	    	return;
	    }
	    
	    // generates the next ticketID for specified charger, NVL
	    // handles chargers that don't have existing tickets
	    String ticketIDSQL = "SELECT NVL(MAX(ticketID), 0) + 1 " + "FROM " + TABLE_PREFIX
	    		+ "MaintenanceTicket " + "WHERE chargerID = " + id;
	    int ticketID;
	    
	    // execute query and get the generated ticketID
	    try (Statement stmt = dbconn.createStatement()){
	    	ResultSet rs = stmt.executeQuery(ticketIDSQL);
	    	
	    	if(rs.next()) {
	    		ticketID = rs.getInt(1);
	    	}
	    	else {
	    		System.out.println("Unable to generate ticketID.");
	    		return;
	    	}
		} catch (SQLException e) {
			System.err.println("SQLException: Error generating ticketID.");
			System.err.println("\tMessage:   " + e.getMessage());
            System.err.println("\tSQLState:  " + e.getSQLState());
            System.err.println("\tErrorCode: " + e.getErrorCode());
            return;
		}
	    
	    // prepare to insert a new maintenance ticket 
	    // initialize resolution date and repair notes to NULL
	    String insertMaintenanceTicketSQL = "INSERT INTO " + TABLE_PREFIX + "MaintenanceTicket "
	            + "(chargerID, ticketID, issueCategory, openDate, "
	            + "resolutionDate, repairNotes, technicianID) " + "VALUES (" + id + ", " 
	            + ticketID + ", " + "'" + issueCategory.replace("'", "''") + "', "
	            + "TO_DATE('" + openDate.toString().substring(0, 19) + "', 'YYYY-MM-DD HH24:MI:SS'), "
	            + "NULL, " + "NULL, " + technicianID + ")";
	    
	    // execute insertion and check if it was successful 
	    int rowsInserted = SqlDmlHelper.executeUpdate(dbconn, insertMaintenanceTicketSQL);
	    if (rowsInserted == 1) {
	        System.out.println("Maintenance ticket successfully opened!");
	    } else {
	        System.out.println("Failed to open maintenance ticket.");
	    }
	}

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
  /*
	 * planIDExists(QueryResult plans, String planID)
	 * 
	 * Purpose: Checks if a plan exists with the corresponding ID. 
	 * If so, returns true, false otherwise.
	 * 
	 * Pre-conditions: Assumes parameter plans is not null & the 
	 * first column of each row is the planID. 
	 * 
	 * Post-conditions: No changes made.
	 * 
	 * Parameters: plans is a QueryResult of all retrieved plans from
	 * the Plan table. planID is the ID to check for existence.
	 * 
	 * Returns: true if planID exists, false otherwise.
	 */
	private static boolean planIDExists(QueryResult plans, String planID) {
		for (String[] row: plans.rows) {
			if(row[0].equals(planID)) {
				return true;
			}
		}
		return false;
	}
	
	  /*
		 * technicianIDExists(QueryResult plans, String planID)
		 * 
		 * Purpose: Checks if a technician exists with the corresponding ID. 
		 * If so, returns true, false otherwise.
		 * 
		 * Pre-conditions: Assumes parameter technicians is not null & the 
		 * first column of each row is the technicianID. 
		 * 
		 * Post-conditions: No changes made.
		 * 
		 * Parameters: technicians is a QueryResult of all retrieved technicians
		 * from the technician table. technicianID is the ID to check for 
		 * existence.
		 * 
		 * Returns: true if planID exists, false otherwise.
		 */
		private static boolean technicianIDExists(QueryResult technicians, String technicianID) {
			for (String[] row: technicians.rows) {
				if(row[0].equals(technicianID)) {
					return true;
				}
			}
			return false;
		}
	
	private static void printBills(QueryResult bills) {
		for(int i = 0; i < bills.rows.size(); i++) {
			String[] row = bills.rows.get(i);
			
			System.out.println("\nBill #" + (i+1));
			System.out.println("Charger ID: " + row[0]);
			System.out.println("Session Start Time: " + row[1]);
			System.out.println("Amount: $" + row[2]);
			System.out.println("Issue Date: " + row[3]);
			System.out.println("Payment Status: " + row[4]);
			System.out.println("Payment Date: " + row[5]);
			System.out.println("Driver Email: " + row[6]);
		}
	}
	
}
