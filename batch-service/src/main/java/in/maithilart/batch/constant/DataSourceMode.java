package in.maithilart.batch.constant;

public enum DataSourceMode {
    PRIMARY_DB,                 // Run on batch service's primary DB and default schema
    SAME_DB_DIFFERENT_SCHEMA,   // Run on primary DB instance, but switch schema context (e.g. order_schema, product_schema)
    EXTERNAL_DB                 // Run on a separate physical database instance registered in DataSourceRegistry
}
