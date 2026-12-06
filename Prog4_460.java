// This is the final prog

import java.sql.*;
import java.util.ArrayList;
import java.util.Scanner;

public class Prog4_460 {
	// magic lectura -> aloe access spell
	private static final String ORACLE_URL =   
            "jdbc:oracle:thin:@aloe.cs.arizona.edu:1521:oracle";
	
	private static final String DEFAULT_USER = "rubygilliland";
	private static final String DEFAULT_PASS = "****";
	
	private static final String TABLE_PREFIX = "rubygilliland";
	
	private static Map<Integer, Runnable> numsToMethods; 
		
	public static void main(String[] args) {
		// if no args are given, default to my Oracle user and pass
		String user = DEFAULT_USER;
		String pass = DEFAULT_PASS;
		
		if (args.length == 2) {
			user = args[0];
			pass = args[1];
			
		// if the wrong amount of args is given (not 0 or 2) print usage message
		} else if (args.length != 0) {
			System.out.println("\nUsage: java Prog3 <username> <password>\n"
					+ "where <username> is your Oracle DBMS username, "
					+ "and <password> is your Oracle password (not your system password).\n");
			System.exit(-1);
		}
		
		// load the (Oracle) JDBC driver by initializing its base class, 'oracle.jdbc.OracleDriver'.
		try {
			Class.forName("oracle.jdbc.OracleDriver");
		} catch (ClassNotFoundException e) {
			System.err.println("ClassNotFoundException:  "
                    + "Error loading Oracle JDBC driver.\n"
                    + "Verfiy that the driver is included in your CLASSPATH.");
			System.exit(-1);
		}
		
		// make and return a database connection to the user's Oracle database
		Connection dbconn = null;
		Scanner scanner = null;
		try {
			
			// establish connection to aloe
			dbconn = DriverManager.getConnection(ORACLE_URL, user, pass);
			
			// initialize scanner for user input
			scanner = new Scanner(System.in);
			boolean running = true;
			
			// while loop to continually ask for user input
			while(running) {
				displayFunctionalityOptions();
				displayQueryOptions();
				System.out.print("Enter your function/query (1-15): ");
				String functionQueryNum = scanner.nextLine().trim();
				int intFunctionQueryNum = 0;
							
				try {
					intFunctionQueryNum = Integer.parseInt(functionQueryNum);
					
					if (intFunctionQueryNum < 1 || intFunctionQueryNum > 15) {
						System.out.println("\nInvalid selection. Please enter an option from 1 to 15.\n");
					}
				} catch (NumberFormatException e) {
					
					System.out.println("\nInvalid selection. Please enter an option from 1 to 15.\n");
				}
				// entering 15 allows user to quit program
				if (intFunctionQueryNum == 15) {
					System.out.println("\nExiting Application...");
					running = false;
					break;
				} else {
					Runnable method = numsToMethods.get(intFunctionQueryNum);
					method.run();
				}
	          		
			}
		
		// if JDBC connect cannot be made, print message
		} catch (SQLException e) {
			System.err.println("SQLException: Could not open JDBC connection.");
			System.err.println("\tMessage: " + e.getMessage());
			System.err.println("\tSQLState: " + e.getSQLState());
			System.err.println("\tErrorCode: " + e.getErrorCode());
			
		// if application error occurs, print error message
		} catch (Exception e) {
			System.err.println("Application Error: " + e.getMessage());
			
		// safety finally that closes database connection and scanner whenever program exits or crashes
		} finally {
			try {
				if (scanner != null) {
					scanner.close();
				}
				
				if (dbconn != null && !dbconn.isClosed()) {
					dbconn.close();
				}
			} catch (SQLException e) {
				System.err.println("Warning: Error closing database connection: " + e.getMessage());
			}
		}
	}
	
	/*
	 * populateNumsToMethods()
	 * 
	 * Purpose:
	 * 
	 * Pre-conditions:
	 * 
	 * Post-conditions:
	 * 
	 * Parameters:
	 * 
	 * Returns: void.
	 */
	
	public static void populateNumsToMethods() {
		numsToMethods = new Map<Integer, Runnable>();
		ArrayList<Runnable> methods = new ArrayList<Runnable>();
		
		methods.add(null); // RegisterADriver
		methods.add(null); // RegisterAVehicle
		methods.add(null); // CreateAReservation
		methods.add(null); // DeleteAReservation
		methods.add(null); // StartAChargingSession
		methods.add(null); // EndAChargingSession
		methods.add(null); // RecordAPayment
		methods.add(null); // UpdateChargingRates
		methods.add(null); // OpenAMaintenanceTicket
		methods.add(null); // ResolveAMaintenanceTicket
		methods.add(null); // QueryOne
		methods.add(null); // QueryTwo
		methods.add(null); // QueryThree
		methods.add(null); // QueryFour

		for (int i = 0; i < 14; i++) {
			numsToMethods.put(i + 1, methods.get(i));
		}
	}
	
	/*
	 * displayFunctionalityOptions()
	 * 
	 * Purpose:
	 * 
	 * Pre-conditions:
	 * 
	 * Post-conditions:
	 * 
	 * Parameters: None.
	 * 
	 * Returns: void.
	 */
	
	public static void displayFunctionalityOptions() {
		System.out.println("--- Functionality Options for [] Charging Network DBMS ---\n");
		
		System.out.println("1. Register a Driver");
		
		System.out.println("2. Register a Vehicle");
		
		System.out.println("3. Create a Reservation");
		
		System.out.println("4. Delete a Reservation");
		
		System.out.println("5. Start a Charging Session");
		
		System.out.println("6. End a Charging Session");
				
		System.out.println("7. Record a Payment");
		
		System.out.println("8. Update Charging Rates");
		
		System.out.println("9. Open a Maintenance Ticket");
		
		System.out.println("10. Resolve a Maintenance Ticket");
		
	}
	
	/*
	 * displayQueryOptions()
	 * 
	 * Purpose: Prints the application header and the five interactive menu
	 * options (Queries 1 through 4 plus Quit) to standard output.
	 * 
	 * Pre-conditions: None.
	 * 
	 * Post-conditions: Menu text is displayed on standard output with no changes
	 * to program state.
	 * 
	 * Parameters: None.
	 * 
	 * Returns: void.
	 */
	private static void displayQueryOptions() {
		System.out.println(" --- Query Options for ... ---\n");
		
		System.out.println("11. []\n");
		
		System.out.println("12. []\n");
		
		System.out.println("13. []\n");
		
		System.out.println("14. []\n");
		
		System.out.println("15. Quit");
	}
}