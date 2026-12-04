package videoProject.videoServer.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import videoProject.videoServer.dto.ShutdownResponse;
import videoProject.videoServer.exception.ErrorResponse;
import videoProject.videoServer.service.AdminService;

public class AdminControllerTest {
	@Test
	void return202ForShutdownRequest() {
		AdminService adminService = new AdminService (() -> {});
		MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/admin/shutdown");
        AdminController controller = new AdminController(adminService);
        
        ResponseEntity<?> response = controller.shutdown(request);
        assertEquals(202, response.getStatusCode().value());
        ShutdownResponse body = (ShutdownResponse) response.getBody();
        assertEquals("Graceful shutdown requested.", body.message());

	}
	
    @Test
    void returns409ForShutdownRequest() {
    	AdminService adminService = new AdminService(() -> {});

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/admin/shutdown");

        AdminController controller = new AdminController(adminService);
        // request shutdown once
        controller.shutdown(request);
        ResponseEntity<?> response = controller.shutdown(request);
        assertEquals(409, response.getStatusCode().value());

        ErrorResponse body = (ErrorResponse) response.getBody();
        assertEquals(409, body.status());
        assertEquals("Graceful shutdown is already in progress.", body.message());
        assertEquals("/api/v1/admin/shutdown", body.path());
    };
}