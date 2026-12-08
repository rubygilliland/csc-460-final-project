import java.sql.Connection;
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
	
	public static void createReservation(Connection dbconn, Scanner scanner) {
		System.out.println("\n--- Create a Reservation ---\n");
		
		System.out.print("Driver Email: ");
		String driverEmail = scanner.nextLine().trim();
		
		System.out.print("\nCharger ID: ");
		
		Integer chargerID = null;
		
		try {
			chargerID = Integer.parseInt(scanner.nextLine().trim());
		} catch (NumberFormatException e) {
			System.out.println("Invalid chargerID input. Please input a number");
			return;
		}
		
		String driverVehiclesSQL = "SELECT vinNumber, make, model, connectorType "
					                + "FROM " + TABLE_PREFIX + "Vehicle "
					                + "WHERE driverEmail = '" + driverEmail + "'";
		
		QueryResult driverVehiclesQueryRes = executeQuery(dbconn, driverVehiclesSQL);
		if ((driverVehiclesQueryRes == null) || driverVehiclesQueryRes.rows.isEmpty()) {
			System.out.println("You have no registered vehicles. Please register a vehicle before making a reservation.");
			return;
		}
		
		modifiedPrintResults(driverVehiclesQueryRes);
		System.out.print("\nPlease enter the number of the vehicle you would like to make a reservation for: ");
		
		String strSelectedVehicle = scanner.nextLine().trim();
		
		int selectedVehicle;
		try {
			selectedVehicle = Integer.parseInt(strSelectedVehicle);
		} catch (NumberFormatException e) {
			System.out.println("\nInvalid selection. Please enter an option from the list of reservations.\n");
			return;
		}
		
		if (selectedVehicle < 1 || selectedVehicle > driverVehiclesQueryRes.rows.size()) {
			System.out.println("\nInvalid selection. Please enter an option from the list of vehicles.\n");
			return;
		}
		
		String selectedVinNumber = driverVehiclesQueryRes.rows.get(selectedVehicle - 1)[0];
		String vehicleConnectorType = driverVehiclesQueryRes.rows.get(selectedVehicle - 1)[3];
		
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
		
		String connectorTypeSQL = "SELECT " + TABLE_PREFIX + "Charger.connectorType "
										+ "FROM " + TABLE_PREFIX + "Charger "
										+ "WHERE " + TABLE_PREFIX + "Charger.chargerID = " + chargerID;	
		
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
							+ "TO_DATE('" + endTimeStr + "', 'YYYY-MM-DD HH24:MI'), " + chargerID + ", '" + selectedVinNumber + "') ";
		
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
		String chargerConnectorType;
		
		if (!(connectorTypes == null) && !connectorTypes.rows.isEmpty()) {
			chargerConnectorType = connectorTypes.rows.get(0)[0];
		} else {
			System.out.println("Charger not found. Please try again.");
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
		
		LocalDateTime now = LocalDateTime.now();
		LocalDate thisMonday = now.toLocalDate().minusDays(now.getDayOfWeek().getValue() - 1);
		LocalDate reservationMonday = start.toLocalDate().minusDays(start.getDayOfWeek().getValue() - 1);

		if (thisMonday.equals(reservationMonday)) {
		    int rowsUpdated = executeUpdate(dbconn, updateDriverHoursSQL);
		    if (rowsUpdated <= 0) {
		        System.out.println("An issue occurred when updating driver hours.");
		        return;
		    }
		}
		
		if (rowsInserted > 0) {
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
        for (int i = 1; i < result.headers.length; i ++) {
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
	
}
