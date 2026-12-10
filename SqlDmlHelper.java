/*
 * Class: SqlDmlHelper
 * Author: Ruby Gilliland
 * Depends on: java.sql.*, java.time.*, java.util.*, QueryResult
 * Inheritance: does not extend or implement anything
 *
 * Purpose: Provides shared static JDBC execution, input-parsing, and console
 * 			output formatting utilities for the Utkarsh's Favorite Company Charging
 * 			Network DBMS. Handles prompting and validating timestamp and date inputs,
 * 			executing SQL updates and queries with guaranteed JDBC resource cleanup,
 * 			materializing ResultSets into QueryResult containers, and printing tabular
 * 			query results in both full and numbered-selection formats.
 *
 * Public constants/variables: none -- all constants are private static final
 * and all helper functionality is exposed through public static methods.
 *
 * Constructors: None (default no-argument constructor. Utility class with
 *               static methods only).
 *
 * Methods:
 *   promptTimestamp(Scanner, String) -- Prompts for and parses a timestamp in
 *                                       YYYY-MM-DD HH:MM format.
 *   promptDate(Scanner, String) -- Prompts for and parses a calendar date in
 *                                  YYYY-MM-DD format.
 *   modifiedPrintResults(QueryResult) -- Prints a numbered table skipping the
 *                                        first column for interactive row selection.
 *   printResults(QueryResult) -- Prints all columns and rows of a QueryResult
 *                                in a formatted fixed-width table.
 *   executeUpdate(Connection, String) -- Executes an INSERT, UPDATE, or DELETE
 *                                        SQL statement and returns affected row
 *                                        count.
 *   executeQuery(Connection, String) -- Executes a SELECT SQL query and wraps
 *                                       column headers and rows into a
 *                                       QueryResult object.
 */
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class SqlDmlHelper {
	
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
	
	/*
	 * promptTimestamp(Scanner scanner, String label)
	 * 
	 * Purpose: Displays a formatted prompt using the given label and reads a
	 * 			timestamp string from input, parsing it from YYYY-MM-DD HH:MM
	 * 			format into a java.sql.Timestamp object.
	 * 
	 * Pre-conditions: scanner is initialized to read from standard input and
	 * l				label is a non-null descriptive prompt string.
	 * 
	 * Post-conditions: Returns a valid Timestamp corresponding to the user's
	 * 					input if formatted properly. Otherwise, prints an error message to
	 * 					standard output and returns null.
	 * 
	 * Parameters: scanner - Scanner instance used to read interactive user input.
	 *             label - Descriptive field label displayed in the prompt.
	 * 
	 * Returns: Timestamp representing the parsed date and time, or null if invalid.
	 */
	public static Timestamp promptTimestamp(Scanner scanner, String label) {
        System.out.print(label + " (YYYY-MM-DD HH:MM): ");
        String input = scanner.nextLine().trim();
        try {
            return Timestamp.valueOf(LocalDateTime.parse(input, TIME_FORMAT));
        } catch (DateTimeParseException e) {
            System.out.println("Invalid format. Expected YYYY-MM-DD HH:MM.");
            return null;
        }
    }
	
	/*
	 * promptDate(Scanner scanner, String label)
	 * 
	 * Purpose: Displays a formatted prompt using the given label and reads a
	 * 			calendar date string from standard input, parsing it from YYYY-MM-DD
	 * 			format into a java.time.LocalDate object.
	 * 
	 * Pre-conditions: scanner is initialized to read from standard input and
	 * 					label is a non-null descriptive prompt string.
	 * 
	 * Post-conditions: Returns a valid LocalDate corresponding to the user's
	 * 					input if formatted properly; otherwise, prints an error message to
	 * 					standard output and returns null.
	 * 
	 * Parameters: scanner - Scanner instance used to read interactive user input.
	 *             label - Descriptive field label displayed in the prompt.
	 * 
	 * Returns: LocalDate representing the parsed calendar date, or null if invalid.
	 */
	public static LocalDate promptDate(Scanner scanner, String label) {
        System.out.print(label + " (YYYY-MM-DD): ");
        String input = scanner.nextLine().trim();
        try {
            return LocalDate.parse(input, DATE_FORMAT);
        } catch (DateTimeParseException e) {
            System.out.println("Invalid format. Expected YYYY-MM-DD");
            return null;
        }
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
}
