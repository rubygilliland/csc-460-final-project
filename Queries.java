/*
 * Class: Queries
 * Author: Ruby Gilliland
 * Depends on: java.sql.Connection, java.util.Scanner, java.time.*,
 *             SqlDmlHelper, QueryResult
 * Inheritance: does not extend or implement anything
 *
 * Purpose: Provides static analytical reporting methods for the Utkarsh's
 * 			Favorite Company Charging Network DBMS. Executes four SQL queries
 * 			to report charger utilization metrics over a user-specified date range, 
 * 			unpaid driver balances and most recent session
 * 			dates, 12-month maintenance ticket counts and average resolution times by
 * 			charger model, and technician ticket amounts by city.
 *
 * Public constants/variables: none -- TABLE_PREFIX is private static final
 * 							and all query methods are exposed as public static methods.
 *
 * Constructors: None (default no-argument constructor. Utility class with
 *               static methods only).
 *
 * Methods:
 *   queryOne(Connection, Scanner) -- Lists completed sessions, energy delivered,
 *                                    and utilization percentage per charger at
 *                                    a given station over a date range.
 *   queryTwo(Connection, Scanner) -- Lists drivers with unpaid bills, total
 *                                    amount owed, and most recent completed
 *                                    session date.
 *   queryThree(Connection, Scanner) -- Lists 12-month maintenance ticket counts
 *                                      and average resolution hours per charger
 *                                      model.
 *   queryFour(Connection, Scanner) -- Lists assigned and resolved ticket counts
 *                                     for technicians in a given city, ordered
 *                                     by unresolved tickets descending.
 */
import java.sql.Connection;
import java.util.Scanner;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Queries {
	private static final String TABLE_PREFIX = "rubygilliland.";

	/*
	 * queryOne(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Prompts the user for a station ID and a date range, 
	 * 			then queries and displays each charger at that station along with
	 * 			its completed session count, total energy delivered (kWh), and utilization
	 * 			percentage across the specified date range, including chargers with zero
	 * 			sessions.
	 * 
	 * Pre-conditions: dbconn is an open, valid JDBC connection to the Oracle
	 * 				database with access to the rubygilliland schema tables, and scanner is
	 * 				initialized to read user input from standard input.
	 * 
	 * Post-conditions: If valid station ID and date inputs are provided, the
	 * 					charger utilization report is printed with no changes
	 * 					made to the database. Otherwise, an error message is displayed.
	 * 	
	 * Parameters: dbconn - active JDBC Connection to the Oracle database.
	 *             scanner - Scanner instance used to read interactive user input.
	 * 
	 * Returns: void.
	 */
	public static void queryOne(Connection dbconn, Scanner scanner) {
		System.out.println("\nQuery 1 Running...\n");
		
		// get station from user
		System.out.print("Enter stationID: ");
		String selectedStationID = scanner.nextLine().trim();
		
		if (selectedStationID.isEmpty()) {
			System.out.println("Please enter a valid stationID.");
			return;
		}
		
		int stationID = 0;
		try {
			stationID = Integer.parseInt(selectedStationID);
		} catch (NumberFormatException e) {
			System.out.println("Station ID should be an integer.");
			return;
		}
		
		// get date range from user
		System.out.println("Enter a date range:");
		LocalDate firstDate = SqlDmlHelper.promptDate(scanner, "Start Date");
		if (firstDate == null) return;
		
		LocalDate secondDate = SqlDmlHelper.promptDate(scanner, "End Date");
		if (secondDate == null) return;
		
		if (secondDate.isBefore(firstDate)) {
			System.out.println("Start date must be before end date in date range.");
			return;
		}
		
		Double durationHours = (ChronoUnit.DAYS.between(firstDate, secondDate) + 1) * 24.0;
		
		String firstDateStr = firstDate.toString();
		String secondDateStr = secondDate.toString();
		
		// query
		
		String queryTwoSQL = "SELECT c.chargerID, "
								+ "COUNT(cs.endTime) AS completedSessions, "
								+ "NVL(SUM(cs.energyUsed), 0) AS totalEnergyDeliveredInKWh, "
								+ "ROUND((NVL(SUM(cs.endTime - cs.startTime), 0) * 24) / " + durationHours + " * 100, 2) AS utilizationPercentage "
							+ "FROM " + TABLE_PREFIX + "Charger c "
							+ "LEFT OUTER JOIN " + TABLE_PREFIX + "ChargingSession cs ON c.chargerID = cs.chargerID "
							+ "AND cs.endTime IS NOT NULL "
							+ "AND cs.startTime >= TO_DATE('" + firstDateStr + "', 'YYYY-MM-DD HH24:MI') "
							+ "AND cs.endTime < TO_DATE('" + secondDateStr + "', 'YYYY-MM-DD HH24:MI') "
							+ "WHERE c.stationID = " + stationID
							+ " GROUP BY c.chargerID "
							+ "ORDER BY c.chargerID";
		
		QueryResult queryOneQueryResult = SqlDmlHelper.executeQuery(dbconn, queryTwoSQL);
		SqlDmlHelper.printResults(queryOneQueryResult);
	}
	
	/*
	 * queryTwo(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Queries and displays all drivers who currently have unpaid bills,
	 * 			listing their first name, last name, email address, total unpaid balance
	 * 			owed, and the date of their most recent completed charging session.
	 * 
	 * Pre-conditions: dbconn is an open, valid JDBC connection to the Oracle
	 * 				database with access to the rubygilliland schema tables, and scanner is
	 * 				initialized to read user input from standard input.
	 * 
	 * Post-conditions: The formatted report of drivers with unpaid charges is
	 * 					printed with no modifications to the database.
	 * 
	 * Parameters: dbconn - active JDBC Connection to the Oracle database.
	 *             scanner - Scanner instance used to read interactive user input.
	 * 
	 * Returns: void.
	 */
	public static void queryTwo(Connection dbconn, Scanner scanner) {
		System.out.println("\nQuery 2 Running...\n");
		
		String queryOneSQL = "SELECT d.fName, d.sName, d.email, SUM(b.amount) AS totalOwed, "
					           + "(SELECT TO_CHAR(MAX(cs.endTime), 'YYYY-MM-DD') "
					           + "FROM " + TABLE_PREFIX + "ChargingSession cs "
					           + "JOIN " + TABLE_PREFIX + "Vehicle v ON cs.vinNumber = v.vinNumber "
					           + "WHERE v.driverEmail = d.email "
					           + "AND cs.endTime IS NOT NULL) "
				           + "AS mostRecentSession "
		           + "FROM " + TABLE_PREFIX + "Driver d "
		           + "JOIN " + TABLE_PREFIX + "Bill b ON d.email = b.driverEmail "
		           + "WHERE b.paymentStatus = 'Unpaid' "
		           + "GROUP BY d.fName, d.sName, d.email";
		
		QueryResult queryOneQueryResult = SqlDmlHelper.executeQuery(dbconn, queryOneSQL);
		
		SqlDmlHelper.printResults(queryOneQueryResult);
	}

	/*
	 * queryThree(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Computes the date twelve months prior to the current date and
	 * 			queries each charger model to display the number of maintenance tickets
	 * 			opened within the past twelve months alongside the average resolution time
	 * 			in hours for resolved tickets, ordered from most to fewest tickets and
	 * 			including models with zero tickets.
	 * 
	 * Pre-conditions: dbconn is an open, valid JDBC connection to the Oracle
	 * 				database with access to the rubygilliland schema tables, and scanner is
	 * 				initialized to read user input from standard input.
	 * 
	 * Post-conditions: The formatted maintenance summary grouped by charger model
	 * 					is printed with no modifications to the database.
	 * 
	 * Parameters: dbconn - active JDBC Connection to the Oracle database.
	 *             scanner - Scanner instance used to read interactive user input.
	 * 
	 * Returns: void.
	 */
	public static void queryThree(Connection dbconn, Scanner scanner) {
		System.out.println("\nQuery 3 Running...\n");
		
		// get twelve months ago date string
		LocalDate today = LocalDate.now();
		LocalDate twelveMonthsAgoLD = today.minusMonths(12);
		String twelveMonthsAgo = twelveMonthsAgoLD.toString();
		
		// query
		String queryThreeSQL = "SELECT c.modelName, "
							 + "COUNT(mt.ticketID) AS maintenanceTickets, "
							 + "ROUND(AVG((mt.resolutionDate - mt.openDate) * 24), 2) AS avgTicketResolutionTime "
							 + "FROM " + TABLE_PREFIX + "Charger c "
							 + "LEFT OUTER JOIN " + TABLE_PREFIX + "MaintenanceTicket mt "
							 + "ON c.chargerID = mt.chargerID "
							 + "AND mt.openDate >= TO_DATE('" + twelveMonthsAgo + "', 'YYYY-MM-DD') "
							 + "GROUP BY c.modelName "
							 + "ORDER BY maintenanceTickets DESC, c.modelName";
		
		QueryResult queryThreeQueryResult = SqlDmlHelper.executeQuery(dbconn, queryThreeSQL);
		
		SqlDmlHelper.printResults(queryThreeQueryResult);
	}
	
	/*
	 * queryFour(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Prompts the user for a city name and lists every technician based
	 * 			in that city along with their total number of assigned maintenance tickets
	 * 			and resolved tickets, ordered from highest to lowest by unresolved ticket
	 * 			count.
	 * 
	 * Pre-conditions: dbconn is an open, valid JDBC connection to the Oracle
	 * 				database with access to the rubygilliland schema tables, and scanner is
	 * 				initialized to read user input from standard input.
	 * 
	 * Post-conditions: If a non-empty city is entered, the technician workload
	 * 					report is printed with no modifications to the database.
	 * 					Otherwise, an error message is displayed.
	 * 
	 * Parameters: dbconn - active JDBC Connection to the Oracle database.
	 *             scanner - Scanner instance used to read interactive user input.
	 * 
	 * Returns: void.
	 */
	public static void queryFour(Connection dbconn, Scanner scanner) {
		System.out.println("\nQuery 4 Running...\n");
		
		// get city from user
		System.out.print("Enter a city: ");
		String selectedCity = scanner.nextLine().trim();
		
		if (selectedCity.isEmpty()) {
			System.out.println("Please enter a valid city.");
			return;
		}
		
		// query
		String queryFourSQL = "SELECT t.technicianID, t.fName, t.sName, "
							+ "COUNT(mt.ticketID) AS assignedTickets, "
							+ "COUNT(mt.resolutionDate) AS resolvedTickets "
							+ "FROM " + TABLE_PREFIX + "Technician t "
							+ "LEFT OUTER JOIN " + TABLE_PREFIX + "MaintenanceTicket mt "
							+ "ON t.technicianID = mt.technicianID "
							+ "WHERE LOWER(t.city) = LOWER('" + selectedCity + "') "
							+ "GROUP BY t.technicianID, t.fName, t.sName "
							+ "ORDER BY (COUNT(mt.ticketID) - COUNT(mt.resolutionDate)) DESC, t.technicianID";
		
		QueryResult queryFourQueryResult = SqlDmlHelper.executeQuery(dbconn, queryFourSQL);
		
		SqlDmlHelper.printResults(queryFourQueryResult);
	
	}
}
