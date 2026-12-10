import java.util.List;

public class QueryResult {
        public final String[] headers;
        public final List<String[]> rows;

        public QueryResult(String[] headers, List<String[]> rows) {
            this.headers = headers;
            this.rows = rows;
        }
    }
