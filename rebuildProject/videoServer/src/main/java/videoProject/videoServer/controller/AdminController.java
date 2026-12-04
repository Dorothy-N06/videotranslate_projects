package videoProject.videoServer.controller;

import java.time.Instant;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import videoProject.videoServer.dto.GlobalStatsResponse;
import videoProject.videoServer.dto.ShutdownResponse;
import videoProject.videoServer.dto.UptimeResponse;
import videoProject.videoServer.exception.ErrorResponse;
import videoProject.videoServer.service.AdminService;

@RestController
public class AdminController {
	private final AdminService adminService;
	
	public AdminController(AdminService adminService) {
		this.adminService = adminService; 
	}
	
	@GetMapping(value="/api/v1/admin/uptime")
	public UptimeResponse uptime() {
		return adminService.getUptime();
	}
	
	@GetMapping(value="/api/v1/admin/stats")
	public GlobalStatsResponse getStats() {
		return adminService.getStats();
		
	}
	
	@PostMapping(value="/api/v1/admin/shutdown")
	public ResponseEntity<?> shutdown (HttpServletRequest request){
		boolean accepted = adminService.requestShutdown();
		if (!accepted) {
			ErrorResponse errorResponse = new ErrorResponse(
					Instant.now(), 409, "Conflict",
					"Graceful shutdown is already in progress.",
					request.getRequestURI());
			return ResponseEntity
					.status(409)
					.body(errorResponse);
		}
		ShutdownResponse shutdownResponse = new ShutdownResponse("Graceful shutdown requested.");
	    return ResponseEntity.status(202).body(shutdownResponse);
	}
}
