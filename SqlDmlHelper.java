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
		
		// prints specified timestamp layout for user
        System.out.print(label + " (YYYY-MM-DD HH:MM): ");
        String input = scanner.nextLine().trim();
        
        // if user does not enter correct input, print message and return null value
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
		
		// prints specified date layout for user
        System.out.print(label + " (YYYY-MM-DD): ");
        String input = scanner.nextLine().trim();
        
     // if user does not enter correct input, print message and return null value
        try {
            return LocalDate.parse(input, DATE_FORMAT);
        } catch (DateTimeParseException e) {
            System.out.println("Invalid format. Expected YYYY-MM-DD");
            return null;
        }
    }

	/*
	 * modifiedPrintResults(QueryResult result)
	 * 
	 * Purpose: Prints the contents of a QueryResult as a 1-indexed numbered
	 * 			list in fixed-width columns while omitting column index 0 (such as a
	 * 			primary key or ROWID for selection lookup).
	 * 
	 * Pre-conditions: result is either null or a valid QueryResult containing
	 * 					at least two columns if non-empty.
	 * 
	 * Post-conditions: If result is null, returns immediately. If result has no
	 * 					rows, prints "No matching records found." Otherwise, prints the
	 * 					numbered table output without mutating result.
	 * 
	 * Parameters: result - QueryResult object containing headers and row data.
	 * 
	 * Returns: void.
	 */
	public static void modifiedPrintResults(QueryResult result) {
		if (result == null) return;
		
		// no records were returned in query
		if (result.rows.isEmpty()) {
            System.out.println("No matching records found.\n");
            return;
        }

        // print column headers -- skipping first one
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
	
	/*
	 * printResults(QueryResult result)
	 * 
	 * Purpose: Prints all column headers and data rows of a QueryResult
	 * 			in aligned 22-character fixed-width columns.
	 * 
	 * Pre-conditions: result is either null or a valid QueryResult instance.
	 * 
	 * Post-conditions: If result is null, returns immediately. If result has no
	 * 					rows, prints "No matching records found." Otherwise, prints the
	 * 					full formatted table without mutating result.
	 * 
	 * Parameters: result -- QueryResult object containing headers and row data.
	 * 
	 * Returns: void.
	 */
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
	
	/*
	 * executeUpdate(Connection dbconn, String sql)
	 * 
	 * Purpose: Executes a SQL data manipulation statement (INSERT, UPDATE, or
	 * 			DELETE) against the Oracle database and closes the JDBC Statement
	 * 			resource within a finally block.
	 * 
	 * Pre-conditions: dbconn is an open, valid JDBC Connection and sql is a
	 * 				 valid DML statement.
	 * 
	 * Post-conditions: Executes the statement against the database, closes the
	 * 					Statement cursor, and returns the count of affected rows (or -1 if a
	 * 					SQLException occurs, printing details to standard error).
	 * 
	 * Parameters: dbconn - active JDBC Connection to the Oracle database.
	 *             sql - SQL DML statement string to execute.
	 * 
	 * Returns: int representing the number of rows affected, or -1 on SQL error.
	 */
	public static int executeUpdate(Connection dbconn, String sql) {
		Statement stmt = null;
		try {
			stmt = dbconn.createStatement();
			return stmt.executeUpdate(sql);
			
		// prints error if occurs
		} catch (SQLException e) {
			System.err.println("SQLException: Could not execute update.");
			System.err.println("\tMessage:   " + e.getMessage());
			System.err.println("\tSQLState:  " + e.getSQLState());
			System.err.println("\tErrorCode: " + e.getErrorCode());
			return -1;
			
		// closes statement
		} finally {
			try {
				if (stmt != null) stmt.close();
			} catch (SQLException e) {
				System.err.println("Warning: Error closing statement: " + e.getMessage());
			}
		}
	}
	
	/*
	 * executeQuery(Connection dbconn, String query)
	 * 
	 * Purpose: Executes a SQL SELECT query against the Oracle database, extracts
	 * 			column metadata and row values (converting SQL NULLs to the string "NULL"),
	 * 			puts them into a QueryResult object, and closes both ResultSet and
	 * 			Statement resources within a finally block.
	 * 
	 * Pre-conditions: dbconn is an open, valid JDBC Connection and query is a
	 * syntactically valid SELECT statement.
	 * 
	 * Post-conditions: Closes the ResultSet and Statement resources and returns a
	 * populated QueryResult object; if a SQLException occurs, prints diagnostic
	 * error details to standard error and returns null.
	 * 
	 * Parameters: dbconn - active JDBC Connection to the Oracle database.
	 *             query - SQL SELECT query string to execute.
	 * 
	 * Returns: QueryResult containing column headers and string row arrays, or
	 *          null if a database error occurs.
	 */
	public static QueryResult executeQuery(Connection dbconn, String query) {
		Statement stmt = null;
		ResultSet answer = null;
		
		// organizes result data into a QueryResult object
		try {
			stmt = dbconn.createStatement();
			answer = stmt.executeQuery(query);
			
			ResultSetMetaData answerMetaData = answer.getMetaData();
			int colCount = answerMetaData.getColumnCount();
			
			// column headers are populated into colHeaders of QueryResult object
			String[] colHeaders = new String[colCount];
			for (int i = 0; i < colCount; i++) {
                colHeaders[i] = answerMetaData.getColumnName(i + 1);
            }
			
			List<String[]> rows = new ArrayList<>();
			
			// insert all data from query into QueryResult rows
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
		
		// prints error if occurs
		} catch (SQLException e) { 
			System.err.println("SQLException: Could not fetch query results.");
			System.err.println("\tMessage:   " + e.getMessage());
            System.err.println("\tSQLState:  " + e.getSQLState());
            System.err.println("\tErrorCode: " + e.getErrorCode());
            
        // closes statement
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
