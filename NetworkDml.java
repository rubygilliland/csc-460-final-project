import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

public class NetworkDml {
	private static final String TABLE_PREFIX = "rubygilliland.";
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
	
	/*
	 * recordPayment(Connection dbconn, Scanner scanner)
	 * 
	 * Purpose: Mark an unpaid bill as 'paid' and record payment date.
	 * 
	 * Pre-conditions: A connection to the DB has been established and 
	 * 					the scanner for user input has been initialized. There must be 
	 * 					a registered driver with an unpaid bill in order to record a 
	 * 					payment.
	 * 
	 * Post-conditions: If payment was successfully recorded, payment 
	 * 					status in Bill will be marked as 'paid' and payment date will be 
	 * 					set to the current date/time. Otherwise, an approriate error or 
	 * 					message will be displayed and no changes will be made to the DB.
	 * 
	 * Parameters: dbconn is the connection to the oracle DB, and scanner
	 * 				is used to accept user input.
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
	 * 			existing pricing plan.
	 * 
	 * Pre-conditions: A connection to the DB has been established and 
	 * 				the scanner for user input has been initialized. There must be 
	 * 				at least one plan in Plant table in order to update a charging
	 * 				rate.
	 * 
	 * Post-conditions: If all input passes validation and update is 
	 * 					successful, the charging rate for an existing pricing plan will 
	 * 					be updated. The change does not affect the recorded rates or 
	 * 					costs of earlier charging sessions. Otherwise, and appropriate 
	 * 					message will be displayed and no changes will be made to the DB.
	 * 
	 * Parameters: dbconn is the connection to the oracle DB, and scanner
	 * 				is used to accept user input. 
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
		if(!RegistrationDml.planIDExists(plans, planID)) {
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
	 * 			recording the issue, a user–provided opening date and time, 
	 * 			and assigning an existing technician. Reject the operation 
	 * 			if the charger is currently in use.
	 * 
	 * Pre-conditions: A connection to the DB has been established and 
	 * 				the scanner for user input has been initialized. There must be 
	 * 				a at least one charger and one existing technician. In order to 
	 * 				open a maintenance ticket the charger can't be in use.
	 * 
	 * Post-conditions: If all input passed validation and the insertion 
	 * 					is successful, then the ticket will be inserted into the 
	 * 					MaintenanceTicket table with a generated ticket ID. Resolution date
	 * 					and repair notes will initially be NULL. Charger can't be used 
	 * 					until all maintenance tickets have been resolved. Otherwise, an
	 * 					appropriate message will be displayed and no changes to DB.
	 * 
	 * Parameters: dbconn is the connection to the oracle DB, and scanner
	 * 			is used to accept user input.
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
	
	/*
	 * technicianIDExists(QueryResult plans, String planID)
	 * 
	 * Purpose: Checks if a technician exists with the corresponding ID. 
	 * 			If so, returns true, false otherwise.
	 * 
	 * Pre-conditions: Assumes parameter technicians is not null & the 
	 * 					first column of each row is the technicianID. 
	 * 
	 * Post-conditions: No changes made.
	 * 
	 * Parameters: technicians is a QueryResult of all retrieved technicians
	 * 				from the technician table. technicianID is the ID to check for 
	 * 				existence.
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

	/*
	 * printBills()
	 * 
	 * Purpose: Prints the Bills from a given QueryResult object
	 * 
	 * Pre-conditions: None.
	 * 
	 * Post-conditions: Text is displayed on standard output with no changes
	 * 					to program state.
	 * 
	 * Parameters: QueryResult Bills is a valid non-null QueryResult object that
	 * 				contains Bill row(s).
	 * 
	 * Returns: void.
	 */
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
	
    /*
     * resolveTicket(Connection dbconn, Scanner scanner)
     *
     * Purpose: Resolves a given Maintence Ticket. Asks user for chargerID
     * 			and ticketID to identify the correct ticket. Upon recieving the
     * 			correct ticket user is prompted for a resolution date and any
     * 			repair notes for the ticket.
     *
     * Pre-conditions: A connection to the DB has been established and
     * 			the scanner for user input has been initialized. In order to
     * 			successfully resolve the ticket, the ticket must exist.
     *
     * Post-conditions: If the ticket is found the resolve date must be
     * 				later then the open date of the ticket.
     *
     * Parameters: dbconn is the connection to the oracle DB, and scanner
     * 			is used to accept user input.
     *
     * Returns: void.
     */
	public static void resolveTicket(Connection dbconn, Scanner scanner) {
        System.out.println("\n--- Resolve a Ticket ---\n");
        
     // display all currently open maintenance tickets
        String openTicketsSQL = "SELECT chargerID, ticketID, issueCategory, openDate, technicianID "
                				+ "FROM " + TABLE_PREFIX + "MaintenanceTicket "
                				+ "WHERE resolutionDate IS NULL "
                				+ "ORDER BY openDate, chargerID, ticketID";

        QueryResult openTicketsRes = SqlDmlHelper.executeQuery(dbconn, openTicketsSQL);
        if (openTicketsRes == null) {
            return;
        }
        if (openTicketsRes.rows.isEmpty()) {
            System.out.println("There are currently no open maintenance tickets.");
            return;
        }

        System.out.println("Open Maintenance Tickets:");
        SqlDmlHelper.printResults(openTicketsRes);

        // collects chargerID and ticketID for the correct ticket to resolve
        System.out.print("Enter ticket's Charger ID: ");
        String chargerIDStr = scanner.nextLine().trim();

        System.out.print("Enter the ticket ID: ");
        String ticketIDStr = scanner.nextLine().trim();

        if (chargerIDStr.isEmpty() || ticketIDStr.isEmpty()) {
            System.out.println("Charger ID and Ticket ID are required.");
            return;
        }

        int chargerID;
        int ticketID;
        try {
            chargerID = Integer.parseInt(chargerIDStr);
            ticketID = Integer.parseInt(ticketIDStr);
        } catch (NumberFormatException e) {
            System.out.println("Charger ID and Ticket ID must be valid integers.");
            return;
        }

        // collects the open date of the ticket
        String ticketOpenDateSQL = "SELECT t.openDate "
                + "FROM " + TABLE_PREFIX + "MaintenanceTicket t "
                + "WHERE t.chargerID = " + chargerID + " "
                + "AND t.ticketID = " + ticketID + " "
                + "AND t.resolutionDate IS NULL";

        QueryResult ticketOpenDateQueryRes = SqlDmlHelper.executeQuery(dbconn, ticketOpenDateSQL);

        if (ticketOpenDateQueryRes == null || ticketOpenDateQueryRes.rows.isEmpty()
                || "NULL".equals(ticketOpenDateQueryRes.rows.get(0)[0])) {
            System.out.println("Ticket does not exist or is already closed.");
            return;
        }

        // collects resolution date
        Timestamp closeTimestamp = SqlDmlHelper.promptTimestamp(scanner, "Resolution Date");
        if (closeTimestamp == null) {
            return;
        }

        // collects repair notes
        System.out.print("Provide any repair notes (leave blank if none): ");
        String repairNotes = scanner.nextLine().trim().replace("'", "''");

        String openDateStr = ticketOpenDateQueryRes.rows.get(0)[0].substring(0, 16);
        LocalDateTime openDateObject = LocalDateTime.parse(openDateStr, TIME_FORMAT);
        LocalDateTime closeDateObject = closeTimestamp.toLocalDateTime();

        // checks if open date is before close date
        if (openDateObject.isAfter(closeDateObject)) {
            System.out.println("Cannot proceed as resolution date is earlier than the ticket open date.");
            return;
        }

        String endDateFormatted = closeDateObject.format(TIME_FORMAT);
        String repairNotesSQL = "";
        if (repairNotes.isEmpty()) {
            repairNotes = "NULL";
        } else {
        	repairNotesSQL = "'" + repairNotes + "'";
        }

        // updates the repair notes and sets the resolution date
        String updateTicketSQL = "UPDATE " + TABLE_PREFIX + "MaintenanceTicket "
                + "SET resolutionDate = TO_DATE('" + endDateFormatted + "', 'YYYY-MM-DD HH24:MI'), "
                + "repairNotes = " + repairNotesSQL + " "
                + "WHERE chargerID = " + chargerID + " "
                + "AND ticketID = " + ticketID;

        int rowsUpdated = SqlDmlHelper.executeUpdate(dbconn, updateTicketSQL);
        if (rowsUpdated >= 1) {
            System.out.println("Ticket successfully closed!");
        } else {
            System.out.println("Failed to close ticket.");
        }
    }
}
