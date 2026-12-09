import java.sql.Connection;
import java.util.Scanner;

public class NetworkDml {
	
	// Mark an unpaid charge as paid and record the payment date
	public static void RecordAPayment(Connection dbconn, Scanner scanner) {
		
	}
	
	// Update the Level 2 or DC Fast charging rate for an existing pricing plan. The change must not affect the recorded rates or costs of earlier charging sessions.
	public static void UpdateChargingRates(Connection dbconn, Scanner scanner) {
			
	}
	
	// Record the issue, a user–provided opening date and time, and assign an existing technician. Reject the operation if the charger is currently in use
	public static void OpenAMaintenanceTicket(Connection dbconn, Scanner scanner) {
		
	}
	
	// Record a user–provided resolution date and time, along with repair
	// notes. The resolution date and time must be later than the opening date and time. The charger may be
	// used again when no unresolved tickets remain.
	public static void ResolveAMaintenanceTicke(Connection dbconn, Scanner scanner) {
		
	}
}
