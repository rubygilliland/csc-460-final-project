import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Scanner;
import java.sql.Timestamp;
import java.time.Duration;
//import java.time.format;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.sql.PreparedStatement;
import java.sql.ResultSetMetaData;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.List;





public class ResolveTicketDML {
    private static final String TABLE_PREFIX = "rubygilliland.";
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy:MM:dd:HH:mm");
    /*
     * resolveTicket(Connection dbconn, Scanner scanner)
     *
     * Purpose: Resolves a given Maintence Ticket. Asks user for chargerID
     * and ticketID to identify the correct ticket. Upon recieving the
     * correct ticket user is prompted for a resolution date and any
     * repair notes for the ticket.
     *
     * Pre-conditions: A connection to the DB has been established and
     * the scanner for user input has been initialized. In order to
     * successfully resolve the ticket, the ticket must exist.
     *
     * Post-conditions: If the ticket is found the resolve date must be
     * later then the open date of the ticket.
     *
     * Parameters: dbconn is the connection to the oracle DB, and scanner
     * is used to accept user input.
     *
     * Returns: void.
     */
    public static void resolveTicket(Connection dbconn, Scanner scanner){
        System.out.println("\n--- Resolve a Ticket ---\n");

        //collects chargerID and TicketID for the correct ticket to resolve
        System.out.println("Enter ticket's Charger ID: ");
        String chargerID = scanner.nextLine().trim();

        System.out.println("Enter the ticket ID: ");
        String ticketID = scanner.nextLine().trim();

        // collects the open date of the ticket
        String ticketOpenDateSQL = "SELECT t.openDate "
                + "FROM " + TABLE_PREFIX + "MaintenanceTicket t "
                + "WHERE t.chargerID = '" + chargerID +"' "
                + "AND t.ticketID = '" + ticketID +"' "
                + "AND t.resolutionDate IS NULL";

        QueryResult ticketOpenDateQueryRes = SqlDmlHelper.executeQuery(dbconn, ticketOpenDateSQL);

        if ((ticketOpenDateQueryRes.rows.get(0)[0] == null || ticketOpenDateQueryRes.rows.isEmpty())) {
            System.out.println("Ticket does not exist or is already closed.");
            return;
        }

        // collects resolution date
        System.out.println("Enter resolution date (form: yyyy:MM:dd:HH:mm): ");
        String endDate = scanner.nextLine().trim();

        // put this here because repairNotes might be empty
        if (chargerID.isEmpty() || ticketID.isEmpty() || endDate.isEmpty()) {
            System.out.println("One or more fields were left blank, all fields are required.");
            return;
        }

        //collects repair notes
        System.out.println("Provide any repair notes (leave blank if none): ");
        String repairNotes = scanner.nextLine().trim();


        LocalDateTime openDateObject = LocalDateTime.parse(ticketOpenDateQueryRes.rows.get(0)[0], formatter);
        LocalDateTime closeDateObject = LocalDateTime.parse(endDate, formatter);


        // checks if open date is before close date
        if (openDateObject.isAfter(closeDateObject)) {
            System.out.println("Cannot proceed as resolution Date is earlier than the ticket open date");
            return;
        }

        // updates the repair notes and sets the resolution date
        String updateTicketSQL = "UPDATE " + TABLE_PREFIX + "MaintenanceTicket " + "SET resolutionDate = '"
                + endDate + "', " + "repairNotes = '" + repairNotes + "' " + "WHERE chargerID = '"
                + chargerID + "' " + "AND ticketID = '" + ticketID + "'";

        int rowsUpdated = SqlDmlHelper.executeUpdate(dbconn, updateTicketSQL);
        if (rowsUpdated >= 1) {
            System.out.println("Ticket successfully closed!");
        } else {
            System.out.println("Failed to close ticket.");
        }
    }
}