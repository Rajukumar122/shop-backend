package in.maithilart.batch.controller;

import in.maithilart.batch.dto.request.DataSourceRegistryRequest;
import in.maithilart.batch.dto.response.ApiResponse;
import in.maithilart.batch.dto.response.DataSourceRegistryResponse;
import in.maithilart.batch.service.DataSourceRegistryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/datasources")
@Tag(name = "Multi-DB DataSource Registry", description = "APIs for registering and testing external microservice databases")
public class DataSourceRegistryController {

    private final DataSourceRegistryService dsService;

    public DataSourceRegistryController(DataSourceRegistryService dsService) {
        this.dsService = dsService;
    }

    @PostMapping
    @Operation(summary = "Register an external microservice database")
    public ResponseEntity<ApiResponse<DataSourceRegistryResponse>> registerDataSource(@Valid @RequestBody DataSourceRegistryRequest request) {
        DataSourceRegistryResponse response = dsService.registerDataSource(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, "DataSource registered successfully"));
    }

    @GetMapping
    @Operation(summary = "List all registered external databases")
    public ResponseEntity<ApiResponse<List<DataSourceRegistryResponse>>> listDataSources() {
        List<DataSourceRegistryResponse> list = dsService.listDataSources();
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get details of a registered database")
    public ResponseEntity<ApiResponse<DataSourceRegistryResponse>> getDataSource(@PathVariable Long id) {
        DataSourceRegistryResponse response = dsService.getDataSource(id);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/{id}/test-connection")
    @Operation(summary = "Test database connectivity for a registered datasource")
    public ResponseEntity<ApiResponse<Boolean>> testConnection(@PathVariable Long id) {
        boolean connected = dsService.testConnection(id);
        String msg = connected ? "Connection successful" : "Connection failed";
        return ResponseEntity.ok(ApiResponse.ok(connected, msg));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an external datasource registry entry")
    public ResponseEntity<ApiResponse<Void>> deleteDataSource(@PathVariable Long id) {
        dsService.deleteDataSource(id);
        return ResponseEntity.ok(ApiResponse.ok(null, "DataSource deleted successfully"));
    }
}
