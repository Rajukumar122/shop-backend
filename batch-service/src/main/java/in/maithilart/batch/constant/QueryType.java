package in.maithilart.batch.constant;

public enum QueryType {
    BATCH_UPDATE,     // Executes bulk update/insert statements
    SELECT_EXPORT,    // Streams select query output to file or JSON/CSV format
    DATA_TRANSFER     // Transfers chunked data from one source table/schema to another
}
