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

		System.out.println("Enter first name: ");
		String fName = scanner.nextLine().trim();
		
		System.out.println("Enter last name: ");
		String sName = scanner.nextLine().trim();
		
		System.out.println("Enter email: ");
		String email = scanner.nextLine().trim();
		
		System.out.println("Enter phone number: ");
		String phone = scanner.nextLine().trim();
		
		if (fName.isEmpty() || sName.isEmpty() || email.isEmpty() || phone.isEmpty()) {
			System.out.println("One or more fields were left blank, all fields are required.");
			return;
		}
		
		String emailCheckSQL = "SELECT email "+ "FROM " + TABLE_PREFIX + "Driver " + "WHERE email = '" + email + "'";
		System.out.println(emailCheckSQL);
		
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
		
		String planSQL = "SELECT * "+ "FROM " + TABLE_PREFIX + "Plan ";
		QueryResult plans = executeQuery(dbconn, planSQL);
		
		if (plans == null) {
			return;
		}
		
		if(plans.rows.isEmpty()) {
			System.out.println("No plans currently available.");
			return;
		}
		
		System.out.println("\nAvailable Plans: ");
		printResults(plans);
		
		System.out.println("\nSelect a planID: ");
		String planID = scanner.nextLine().trim();
		
		if(!planIDExists(plans, planID)) {
			System.out.println("Invalid PlanID entered.");
			return;
		}
		
		String insertDriverSQL = "INSERT INTO " + TABLE_PREFIX + "Driver " 
		+ "(email, fName, sName, phone, registrationDate, weeklyReservationHours, "
		+ "planID) " + "VALUES ('" + email + "', '" + fName + "', '" + sName + "', '" 
		+ phone + "', " + "SYSDATE, 0, " + planID + ")";
		
		int rowsInserted = executeUpdate(dbconn, insertDriverSQL);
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
		
		if (email.isEmpty() || vinNumber.isEmpty() || make.isEmpty() || model.isEmpty() 
				|| yr.isEmpty() || licensePlate.isEmpty() || batteryCapacity.isEmpty() 
				|| connectorType.isEmpty()) {
			System.out.println("One or more fields were left blank, all fields are required.");
			return;
		}
		
		// Validate character lengths
//		if (vinNumber.length() > 17 || make.length() > 50
//		        || model.length() > 50 || licensePlate.length() > 15
//		        || email.length() > 100) {
//
//		    System.out.println("One or more fields exceed the maximum character length.");
//		    return;
//		}
		
		int vehicleYear;
		double capacity;
		
		try {
			vehicleYear = Integer.parseInt(yr);
			capacity = Double.parseDouble(batteryCapacity);
		} catch (NumberFormatException e) {
			System.out.println("Invalid year or battery capacity.");
			return;
		}
		
		if (vehicleYear < 1990 || vehicleYear > 2026) {
			System.out.println("Vehicle yer must be between 1990 and 2026.");
			return;
		}
		if (capacity <= 0) {
			System.out.println("Battery capacity must be greater than 0.");
			return;
		}
		if (!connectorType.equals("J1772") && !connectorType.equals("CCS") 
				&& !connectorType.equals("NACS") && !connectorType.equals("CHAdeMO")) {
			System.out.println("Connector type must be on of the following: J1772, CCS, NACS, CHAdeMO.");
			return;
		}
		
		String vinCheckSQL = "SELECT vinNumber "+ "FROM " + TABLE_PREFIX + "Vehicle " 
				+ "WHERE vinNumber = '" + vinNumber + "'";
		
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
		
		String driverCheckSQL = "SELECT email "+ "FROM " + TABLE_PREFIX + "Driver " 
				+ "WHERE email = '" + email + "'";
		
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
		
		String insertVehicleSQL = "INSERT INTO " + TABLE_PREFIX + "Vehicle " 
		+ "(vinNumber, make, model, yr, licensePlate, batteryCapacity, "
		+ "connectorType, driverEmail) " + "VALUES ('" + vinNumber + "', '" + make + "', '" + model + "', " 
		+ vehicleYear + ", '" + licensePlate + "', " + capacity + ", '" + connectorType + "', '" + email + "')";
		
		int rowsInserted = executeUpdate(dbconn, insertVehicleSQL);
		if(rowsInserted == 1) {
			System.out.println("Vehicle successfully registered!");
		} else {
			System.out.println("Failed to register vehicle.");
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
		
		String connectorTypeSQL = "SELECT " + TABLE_PREFIX + "Vehicle.connectorType, " + TABLE_PREFIX + "Charger.connectorType "
										+ "FROM " + TABLE_PREFIX + "Vehicle, " + TABLE_PREFIX + "Charger "
										+ "WHERE " + TABLE_PREFIX + "Vehicle.vinNumber = '" + vinNumber + "' "
										+ " AND " + TABLE_PREFIX + "Charger.chargerID = " + chargerID
										+ " AND " + TABLE_PREFIX + "Vehicle.driverEmail = '" + driverEmail + "'";
		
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
							+ "TO_DATE('" + endTimeStr + "', 'YYYY-MM-DD HH24:MI'), " + chargerID + ", '" + vinNumber + "') ";
		
		String updateDriverHoursSQL = "UPDATE " + TABLE_PREFIX + "Driver"
									+ " SET weeklyReservationHours = weeklyReservationHours + " + requestedHours
									+ " WHERE email = '" + driverEmail + "'";
		
		// check if planLimit allows for more reservations
		QueryResult planLimitQueryRes = executeQuery(dbconn, planLimitSQL);
		QueryResult currentReservationsQueryRes = executeQuery(dbconn, currentReservationsSQL);
		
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
		
		// compare connector Types to ensure they match
		QueryResult connectorTypes = executeQuery(dbconn, connectorTypeSQL);
		String vehicleConnectorType;
		String chargerConnectorType;
		
		if (!(connectorTypes == null) && !connectorTypes.rows.isEmpty()) {
			vehicleConnectorType = connectorTypes.rows.get(0)[0];
			chargerConnectorType = connectorTypes.rows.get(0)[1];
		} else {
			System.out.println("Empty query result returned. Please try again.");
			return;
		}
		
		if (!vehicleConnectorType.equals(chargerConnectorType)) {
			System.out.println("Selected charger does not match selected vehicles connector type. Please try again and select another charger.");
			return;
		}
		
		// check if selected charger is undergoing maintenance
		QueryResult maintenanceStatusQueryRes = executeQuery(dbconn, maintenanceStatusSQL);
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
		QueryResult overlappingReservationQueryRes = executeQuery(dbconn, overlappingReservationsSQL);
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
		
		int rowsInserted = executeUpdate(dbconn, insertSQL);
		int rowsUpdated = executeUpdate(dbconn, updateDriverHoursSQL);
		if (rowsInserted > 0 && rowsUpdated > 0) {
			System.out.println("Reservation successfully created!");
		} else {
			System.out.println("An issue occurred when updating the database. Please try again.");
			return;
		}	
			
	}
	
	public static void deleteReservation(Connection dbconn, Scanner scanner) {
		System.out.println("\n--- Delete a Reservation ---\n");
		
		System.out.print("Driver Email: ");
		String driverEmail = scanner.nextLine().trim();
		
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
		
		QueryResult currentReservationsQueryRes = executeQuery(dbconn, currentReservationsSQL);
		
		if ((currentReservationsQueryRes == null) || currentReservationsQueryRes.rows.isEmpty()) {
			System.out.println("You have no unused reservations.");
			return;
		}
		
		modifiedPrintResults(currentReservationsQueryRes);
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
		
		String selectedRowID = currentReservationsQueryRes.rows.get(selectedRes - 1)[0];
		String selectedStartTime = currentReservationsQueryRes.rows.get(selectedRes - 1)[1];
		String selectedEndTime = currentReservationsQueryRes.rows.get(selectedRes - 1)[2];
		
		String deletion = "DELETE FROM " + TABLE_PREFIX + "Reservation "
						+ "WHERE ROWID = '" + selectedRowID + "'";
		
		int rowsRemoved = executeUpdate(dbconn, deletion);
		if (rowsRemoved < 1) {
			System.out.println("An issue ocurred with the deletion. Please try again.");
			return;
		} else if (rowsRemoved > 1) {
			System.out.println("More than one row was deleted. DBMS error.");
			return;
		}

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
		    executeUpdate(dbconn, refundHoursSQL);
		}

		System.out.println("Your reservation under " + driverEmail + " for " + selectedStartTime + " was successfully deleted.");
		
	}
	
	public static void recordPayment(Connection dbconn, Scanner scanner){
		System.out.println("\n--- Record a Payment ---\n");
		
		System.out.println("Enter driver's email: ");
		String email = scanner.nextLine().trim();
		
		if (email.isEmpty()) {
			System.out.println("Email field is required.");
			return;
		}
		
		String emailCheckSQL = "SELECT driverEmail "+ "FROM " + TABLE_PREFIX + "Bill " + "WHERE driverEmail = '" + email + "'";
		System.out.println(emailCheckSQL);
		
		try (Statement stmt = dbconn.createStatement()){
			ResultSet rs = stmt.executeQuery(emailCheckSQL);
			
			if(!rs.next()) {
				System.out.println("Driver email doesn't exists.");
				return;
			}
		} catch (SQLException e) {
			System.err.println("SQLException: Error checking email.");
			System.err.println("\tMessage:   " + e.getMessage());
            System.err.println("\tSQLState:  " + e.getSQLState());
            System.err.println("\tErrorCode: " + e.getErrorCode());
            return;
		}
		
		// do we want all of bills info to be displayed or select info?
		String unpaidBillsSQL = "SELECT chargerID, "
				+ "TO_CHAR(sessionStartTime, 'YYYY-MM-DD HH24:MI:SS') AS sessionStartTime, " 
				+ "amount, issueDate, paymentStatus, paymentDate, driverEmail " 
				+ "FROM " + TABLE_PREFIX + "Bill " 
				+ "WHERE driverEmail = '" + email + "' " + "AND paymentStatus = 'Unpaid'";
		
		QueryResult bills = executeQuery(dbconn, unpaidBillsSQL);
		
		if (bills == null) {
			return;
		}
	
		if (bills.rows.isEmpty()) {
			System.out.println("There are no unpaid bills!");
			return;
		}
		System.out.println("\nUnpaid bills: ");
		printBills(bills);
		
		System.out.println("Select a bill: ");
		String selectedBillNumber = scanner.nextLine().trim();	
		
		int billNumber;
		try {
			billNumber = Integer.parseInt(selectedBillNumber);
		} catch(NumberFormatException e) {
			System.out.println("Invalid selection");
			return;
		}
		
		if (billNumber < 1 || billNumber > bills.rows.size()) {
			System.out.println("Invalid bill number.");
			return;
		}
		
		String[] selectedBill = bills.rows.get(billNumber -1);
		String chargerID = selectedBill[0];
		String sessionStartTime = selectedBill[1];
		
		String updateBillSQL = "UPDATE " + TABLE_PREFIX + "Bill " + "SET paymentStatus = 'Paid', "
		        + "paymentDate = SYSDATE " + "WHERE chargerID = " + chargerID + " "
		        + "AND sessionStartTime = TO_DATE('" + sessionStartTime + "', 'YYYY-MM-DD HH24:MI:SS') "
		        + "AND paymentStatus = 'Unpaid'";

		int rowsUpdated = executeUpdate(dbconn, updateBillSQL);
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
	
	public static void updateChargingRates(Connection dbconn, Scanner scanner){
		System.out.println("\n--- Update Charging Rates ---\n");
		
		String planSQL = "SELECT * "+ "FROM " + TABLE_PREFIX + "Plan ";
		QueryResult plans = executeQuery(dbconn, planSQL);
		
		if (plans == null) {
			return;
		}
		
		if(plans.rows.isEmpty()) {
			System.out.println("No plans currently available.");
			return;
		}
		
		System.out.println("\nAvailable Plans: ");
		printResults(plans);
		
		System.out.println("\nSelect a planID: ");
		String planID = scanner.nextLine().trim();
		
		if(!planIDExists(plans, planID)) {
			System.out.println("Invalid PlanID entered.");
			return;
		}
		
		System.out.println("\nUpdate the Level 2 or DC Fast charging rate?");
		System.out.println("1. Level 2");
		System.out.println("2. DC Fast");
		String selection = scanner.nextLine().trim();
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
		
		System.out.println("\nEnter the new charging rate per kWh: ");
		String rate = scanner.nextLine().trim();
		
		Double rateEntered;
		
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
		
		String updateChargingRateSQL = "UPDATE " + TABLE_PREFIX + "Plan " + "SET " + chargingRateColumn 
				+ " = " + rateEntered + " " + "WHERE planID = " + planID;
		
		int rowsUpdated = executeUpdate(dbconn, updateChargingRateSQL);
		if (rowsUpdated == 1) {
		    System.out.println("Charging rate successfully updated!");
		} else {
		    System.out.println("Failed to update charging rate.");
		}
	}
	
	public static class QueryResult {
        public final String[] headers;
        public final List<String[]> rows;

        public QueryResult(String[] headers, List<String[]> rows) {
            this.headers = headers;
            this.rows = rows;
        }
    }
	
	public static QueryResult executeQuery(Connection dbconn, String query) {
		Statement stmt = null;
		ResultSet answer = null;
		try {
			stmt = dbconn.createStatement();
			answer = stmt.executeQuery(query);
			
			ResultSetMetaData answerMetaData = answer.getMetaData();
			int colCount = answerMetaData.getColumnCount();
			
			String[] colHeaders = new String[colCount];
			for (int i = 0; i < colCount; i++) {
                colHeaders[i] = answerMetaData.getColumnName(i + 1);
            }
			
			List<String[]> rows = new ArrayList<>();
			
			while (answer.next()) {
				String[] row = new String[colCount];
				for (int i = 0; i < colCount; i++) {
					String val = answer.getString(i + 1);
					if (val != null) row[i] = val;
					else row[i] = "NULL";
				}
				rows.add(row);
			}
			
		return new QueryResult(colHeaders, rows);
			
		} catch (SQLException e) { 
			System.err.println("SQLException: Could not fetch query results.");
			System.err.println("\tMessage:   " + e.getMessage());
            System.err.println("\tSQLState:  " + e.getSQLState());
            System.err.println("\tErrorCode: " + e.getErrorCode());
		} finally {
            try {
                if (answer != null) answer.close();
                if (stmt != null) stmt.close();
            } catch (SQLException e) {
                System.err.println("Warning: Error closing cursor: " + e.getMessage());
            }
        }
		return null;
	}
	
	public static int executeUpdate(Connection dbconn, String sql) {
		Statement stmt = null;
		try {
			stmt = dbconn.createStatement();
			return stmt.executeUpdate(sql);
		} catch (SQLException e) {
			System.err.println("SQLException: Could not execute update.");
			System.err.println("\tMessage:   " + e.getMessage());
			System.err.println("\tSQLState:  " + e.getSQLState());
			System.err.println("\tErrorCode: " + e.getErrorCode());
			return -1;
		} finally {
			try {
				if (stmt != null) stmt.close();
			} catch (SQLException e) {
				System.err.println("Warning: Error closing statement: " + e.getMessage());
			}
		}
	}
	
	public static void printResults(QueryResult result) {
		if (result == null) return;
		
		if (result.rows.isEmpty()) {
            System.out.println("No matching records found.\n");
            return;
        }

        // print column headers
        for (String header : result.headers) {
            System.out.printf("%-22s", header);
        }
        System.out.println();

        // print rows
        for (String[] row : result.rows) {
            for (String cell : row) {
                System.out.printf("%-22s", cell);
            }
            System.out.println();
        }
        System.out.println();
    }
	
	public static void modifiedPrintResults(QueryResult result) {
		if (result == null) return;
		
		if (result.rows.isEmpty()) {
            System.out.println("No matching records found.\n");
            return;
        }

        // print column headers
		System.out.print("   ");
        for (int i = 0; i < result.headers.length; i ++) {
            System.out.printf("%-22s", result.headers[i]);
        }
        System.out.println();

        // print rows
        int i = 0;
        for (String[] row : result.rows) {
        	System.out.print((i + 1) + ". ");
            for (int j = 1; j < row.length; j++) {
                System.out.printf("%-22s", row[j]);
            }
        	i++;
            System.out.println();
        }
        System.out.println();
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
