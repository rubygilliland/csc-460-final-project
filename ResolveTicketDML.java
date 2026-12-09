import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Scanner;



public class ResolveTicketDML {

/*
Resolve a Maintenance Ticket: Record a user–provided resolution date and time,
along with repair notes. The resolution date and time must be later than the opening date and time.
The charger may be used again when no unresolved tickets remain
 */
    public static void rseolveTicket(Connection dbconn, Scanner scanner){
        System.out.println("\n--- Resolve a Ticket ---\n");

        System.out.println("Enter ticket's Charger ID: ");
        String chargerID = scanner.nextLine().trim();

        System.out.println("Enter ticket ID: ");
        String ticketID = scanner.nextLine().trim();
        
        System.out.println("Enter resolution date: ");
        String endtime = scanner.nextLine().trim();

        System.out.println("Provide any repair notes: ");
        String repairNotes = scanner.nextLine().trim();


    }


}