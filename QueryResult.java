/*
 * Class: QueryResult
 * Author: Ruby Gilliland
 * Depends on: java.util.List
 * Inheritance: does not extend or implement anything
 *
 * Purpose: Lightweight immutable data-transfer container that stores the
 * 			results of a JDBC SQL SELECT query, pairing an array of
 * 			column header labels with a list of string arrays representing each row.
 * 			Returned by SqlDmlHelper.executeQuery() for methods to inspect row counts,
 * 			extract field values for validation or interactive selection, and format
 * 			tabular output after the underlying ResultSet and Statement have been closed.
 *
 * Public constants/variables:
 *   headers - public final String[] containing the result set's column names
 *              in column-index order.
 *   rows - public final List<String[]> containing one String[] per fetched
 *          record, with SQL NULL values represented as "NULL".
 *
 * Constructors:
 *   QueryResult(String[], List<String[]>) - Initializes headers and rows with
 *                                           the provided column names and row
 *                                           data list.
 *
 * Methods: None (data container accessed directly via public final fields).
 */
import java.util.List;

public class QueryResult {
        public final String[] headers;
        public final List<String[]> rows;

        /*
    	 * QueryResult(String[] headers, List<String[]> rows)
    	 * 
    	 * Purpose: Constructs a QueryResult instance by storing the given column
    	 * 			header array and list of string row arrays.
    	 * 
    	 * Pre-conditions: headers and rows are non-null collections extracted from
    	 * 					an executed JDBC ResultSet where each row array matches headers.length.
    	 * 
    	 * Post-conditions: Initializes the public final headers and rows fields
    	 * 					with the supplied references.
    	 * 
    	 * Parameters: headers - String array of column names from ResultSetMetaData.
    	 *             rows - List of String arrays representing fetched data rows.
    	 * 
    	 * Returns: None (constructor).
    	 */
        public QueryResult(String[] headers, List<String[]> rows) {
            this.headers = headers;
            this.rows = rows;
        }
   }
