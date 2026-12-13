package in.maithilart.batch.constant;

public enum ExecutionMode {
    INTERNAL,     // Invokes a Spring Bean inside this batch-service
    REMOTE_HTTP   // Dispatches HTTP POST/PUT to a target microservice endpoint
}
