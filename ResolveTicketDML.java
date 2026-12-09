import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Scanner;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;


public class ResolveTicketDML {
    private static final String TABLE_PREFIX = "rubygilliland.";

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



    /*
    Resolve a Maintenance Ticket: Record a user–provided resolution date and time,
    along with repair notes. The resolution date and time must be later than the opening date and time.
    The charger may be used again when no unresolved tickets remain
     */
    public static void rseolveTicket(Connection dbconn, Scanner scanner){
        System.out.println("\n--- Resolve a Ticket ---\n");

        System.out.println("Enter ticket's Charger ID: ");
        String chargerID = scanner.nextLine().trim();

        System.out.println("Enter the ticket ID: ");
        String ticketID = scanner.nextLine().trim();





        String ticketOpenDateSQL = "SELECT t.openDate "
                + "FROM " + TABLE_PREFIX + "MaintenanceTicket t "
                + "WHERE t.chargerID = '" + chargerID +"' "
                + "AND t.ticketID = '" + ticketID +"'";

        // collects the open date of the ticket
        QueryResult ticketOpenDateQueryRes = SqlDmlHelper.executeQuery(dbconn, ticketOpenDateSQL);

        if ((ticketOpenDateQueryRes == null)) {
            System.out.println("Ticket does not exist.");
            return;
        }


        System.out.println("Enter resolution date: ");
        String endDate = scanner.nextLine().trim();

        // put this here because repairNotes might be empty
        if (chargerID.isEmpty() || ticketID.isEmpty() || endDate.isEmpty()) {
            System.out.println("One or more fields were left blank, all fields are required.");
            return;
        }

        System.out.println("Provide any repair notes (leave blank if none): ");
        String repairNotes = scanner.nextLine().trim();











    }


}