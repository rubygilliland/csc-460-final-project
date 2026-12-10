import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;


public class RegistrationDml {
	private static final String TABLE_PREFIX = "rubygilliland.";
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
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
		
		// get driver email, and other required vehicle info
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
	public static boolean planIDExists(QueryResult plans, String planID) {
		for (String[] row: plans.rows) {
			if(row[0].equals(planID)) {
				return true;
			}
		}
		return false;
	}
}
