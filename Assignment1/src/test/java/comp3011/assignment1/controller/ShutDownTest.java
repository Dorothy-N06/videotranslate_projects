package comp3011.assignment1.controller;

import comp3011.assignment1.dto.ErrorResponse;
import comp3011.assignment1.service.ServerService;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.springframework.mock.web.MockHttpServletRequest;
import comp3011.assignment1.dto.ShutdownResponse;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class ShutDownTest {
	
    @Test
    void returns202ForShutdownRequest() {
    	ServerService serverService = new ServerService(() -> {});

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/admin/shutdown");

        AdminController controller = new AdminController(serverService);
        ResponseEntity<?> response = controller.shutdown(request);
        assertEquals(202, response.getStatusCode().value());
        ShutdownResponse body = (ShutdownResponse) response.getBody();
        assertEquals("Graceful shutdown requested.", body.message());
    }
    
    @Test
    void returns409ForShutdownRequest() {
    	ServerService serverService = new ServerService(() -> {});

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/admin/shutdown");

        AdminController controller = new AdminController(serverService);

        controller.shutdown(request);
        ResponseEntity<?> response = controller.shutdown(request);
        assertEquals(409, response.getStatusCode().value());

        ErrorResponse body = (ErrorResponse) response.getBody();
        assertEquals(409, body.status());
        assertEquals("Graceful shutdown is already in progress.", body.message());
        assertEquals("/api/v1/admin/shutdown", body.path());
    }
    
    @Test
    void concurrentShutdownCalls() throws InterruptedException{
    	ServerService serverService = new ServerService(() -> {});
    	AdminController controller = new AdminController(serverService);
    	
    	List<Integer> statusCodes = IntStream.range(0, 20)
    			.parallel()
    			.mapToObj(i -> {
    				MockHttpServletRequest request = new MockHttpServletRequest();
    				request.setRequestURI("/api/v1/admin/shutdown");
                    return controller.shutdown(request).getStatusCode().value();
    				
    			}).collect(Collectors.toList());
    	long acceptedCount = statusCodes.stream().filter(code -> code == 202).count();
        long conflictCount = statusCodes.stream().filter(code -> code == 409).count();
        
        assertEquals(1, acceptedCount, "Must have 1 request retrieve 202");
        assertEquals(19, conflictCount, "Others receive 409");
    			
    	
    }
}