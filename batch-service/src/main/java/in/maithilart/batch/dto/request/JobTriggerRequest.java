package in.maithilart.batch.dto.request;

import java.util.Map;

public class JobTriggerRequest {

    // Dynamic runtime parameters that override default parameters
    private Map<String, Object> parameters;

    private String triggeredBy = "ADMIN_UI";

    public JobTriggerRequest() {
    }

    public JobTriggerRequest(Map<String, Object> parameters, String triggeredBy) {
        this.parameters = parameters;
        this.triggeredBy = triggeredBy != null ? triggeredBy : "ADMIN_UI";
    }

    public Map<String, Object> getParameters() {
        return parameters;
    }

    public void setParameters(Map<String, Object> parameters) {
        this.parameters = parameters;
    }

    public String getTriggeredBy() {
        return triggeredBy;
    }

    public void setTriggeredBy(String triggeredBy) {
        this.triggeredBy = triggeredBy;
    }
}
