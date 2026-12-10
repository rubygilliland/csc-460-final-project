
/*
 * Class: Prog4_460
 * Author: Ruby Gilliland
 * Depends on: java.sql.*, java.util.*, RegistrationDml, ReservationSessionDml,
 *             Queries, SqlDmlHelper, QueryResult
 *             
 * Inheritance: does not extend or implement anything
 *
 * Purpose: Provides a command-line interface for Utkarsh's Favorite Company
 * 			Charging Network DBMS stored in an Oracle database on aloe via JDBC. Supports
 * 			ten interactive DML operations (driver/vehicle registration, charger
 * 			reservations, charging session tracking, billing/payments, plan
 * 			rate updates, and maintenance ticket management) alongside four analytical
 * 			 queries covering charger utilization, unpaid driver balances,
 * 			charger model maintenance metrics, and technician ticket workloads.
 *
 * Notes on Environment Setup:
 *   The Oracle JDBC driver can be found at
 *     /usr/lib/oracle/19.8/client64/lib/ojdbc8.jar
 *   on the lectura system in the UofA CS dept.
 *
 *   To compile and execute this program on lectura:
 *
 *     1. Add the Oracle JDBC driver to your CLASSPATH environment variable:
 *
 *          export CLASSPATH=/usr/lib/oracle/19.8/client64/lib/ojdbc8.jar:${CLASSPATH}
 *
 *        (or supply the -cp flag directly when running javac and java).
 *
 *     2. Compile all Java source files:
 *
 *          javac *.java
 *
 *     3. Finally, run the program:
 *
 *          java Prog4_460
 *          or
 *          java Prog4_460 <oracle username> <oracle password>
 *
 * Public constants/variables:
 *   ORACLE_URL - JDBC connection URL targeting aloe.cs.arizona.edu:1521:oracle.
 *
 * Constructors: None (default no-argument constructor).
 *
 * Methods:
 *   main(String[]) - Entry point; parses arguments or prompts for Oracle
 *                     credentials, opens JDBC connection, manages the
 *                     interactive operation/query loop, and guarantees resource
 *                     cleanup.
 *   displayFunctionalityOptions() - Prints the ten interactive DML operation
 *                                    menu options (1 through 10).
 *   displayQueryOptions() - Prints the four analytical query options (11
 *                            through 14) and the quit option (15).
 */
import java.sql.*;
import java.util.*;

public class Prog4_460 {
	// magic lectura -> aloe access spell
	private static final String ORACLE_URL =   
            "jdbc:oracle:thin:@aloe.cs.arizona.edu:1521:oracle";	
	
	/*
	 * main(String[] args)
	 * 
	 * Purpose: Acts as the primary driver and entry point of the program.
	 * Parses command-line arguments or prompted user input to resolve database 
	 * credentials, registers the Oracle JDBC driver, connects
	 * to aloe, and enters the interactive query dispatch loop. Guarantees
	 * that open Scanner and database Connection resources are cleanly closed
	 * upon program termination within a finally block.
	 * 
	 * Pre-conditions: The Oracle JDBC driver (ojdbc8.jar) is present in the
	 * CLASSPATH, and the database server on aloe is accessible.
	 * 
	 * Post-conditions: Any selected queries are executed, output is written
	 * to standard output, and allocated JDBC and stream resources are closed.
	 * 
	 * Parameters: args -- String array of command-line arguments; must contain
	 *                     either 0 elements or 2 elements (<username> <password>).
	 * 
	 * Returns: void.
	 */
	public static void main(String[] args) {
		
		// initialize user and pass for Oracle login
		String user = null;
		String pass = null;
		
		// initialize scanner for user input
		Scanner scanner = new Scanner(System.in);

		if (args.length == 2) {
		    user = args[0];
		    pass = args[1];
		    
		} else if (args.length == 0) {
		    System.out.print("Oracle Username: ");
		    user = scanner.nextLine().trim();
		    System.out.print("Oracle Password: ");
		    pass = scanner.nextLine().trim();
		
		} else  {
			// if the wrong amount of args is given (not 0 or 2) print usage message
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
		try {
			
			// establish connection to aloe
			dbconn = DriverManager.getConnection(ORACLE_URL, user, pass);
			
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
					
					switch (intFunctionQueryNum) {
					
					case 1:  RegistrationDml.registerDriver(dbconn, scanner); break;
					case 2:  RegistrationDml.registerVehicle(dbconn, scanner); break;
					case 3:  ReservationSessionDml.createReservation(dbconn, scanner); break;
					case 4:  ReservationSessionDml.deleteReservation(dbconn, scanner); break;
					case 5:  ReservationSessionDml.startAChargingSession(dbconn, scanner); break;
					case 6:  ReservationSessionDml.endAChargingSession(dbconn, scanner); break;
					case 7:  NetworkDml.recordPayment(dbconn, scanner); break;
					case 8:  NetworkDml.updateChargingRates(dbconn, scanner); break;
					case 9:  NetworkDml.openMaintenanceTicket(dbconn, scanner); break;
					case 10: NetworkDml.resolveTicket(dbconn, scanner); break;
					case 11: Queries.queryOne(dbconn, scanner); break;
					case 12: Queries.queryTwo(dbconn, scanner); break;
					case 13: Queries.queryThree(dbconn, scanner); break;
					case 14: Queries.queryFour(dbconn, scanner); break;
					
					// entering 15 allows user to quit program
					case 15:
						System.out.println("\nExiting Application...");
						running = false;
						break;
				}
				} catch (NumberFormatException e) {
			
					System.out.println("\nInvalid selection. Please enter an option from 1 to 15.\n");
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
	 * displayFunctionalityOptions()
	 * 
	 * Purpose: Prints the application header and the ten interactive menu
	 * 			options (DML operations 1 through 10) to standard output.
	 * 
	 * Pre-conditions: None.
	 * 
	 * Post-conditions: Menu text is displayed on standard output with no changes
	 * 					to program state.
	 * 
	 * Parameters: None.
	 * 
	 * Returns: void.
	 */
	
	public static void displayFunctionalityOptions() {
		System.out.println("--- Functionality Options for Utkarsh’s Favorite Company"
				+ " Charging Network DBMS ---\n");
		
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
	 * 			options (Queries 1 through 4) to standard output.
	 * 
	 * Pre-conditions: None.
	 * 
	 * Post-conditions: Menu text is displayed on standard output with no changes
	 * 					to program state.
	 * 
	 * Parameters: None.
	 * 
	 * Returns: void.
	 */
	private static void displayQueryOptions() {
		System.out.println("\n --- Query Options for Utkarsh’s Favorite Company"
								+ " Charging Network DBMS ---\n");
		
		System.out.println("11. For a given station and date range, list each charger with its number of completed sessions, total energy\n"
						+ " delivered (kWh), and utilization percentage (hours spent charging divided by the total hours in the\n"
						+ " range, multiplied by 100).\n");
		
		System.out.println("12. List all drivers who have unpaid charges, including their name, email, total amount owed, and the date\n"
						+ " of their most recent completed charging session.\n");
		
		System.out.println("13. For each charger model, list the number of maintenance tickets opened in the past twelve months and\n"
						+ " the average resolution time in hours for those tickets that have been resolved.\n");
		
		System.out.println("14. For a given city, list each technician based in that city along with the total number \n"
						+ "of maintenance tickets assigned to them, and the number of resolved tickets.\n");
		
		System.out.println("15. Quit\n");
	}
}