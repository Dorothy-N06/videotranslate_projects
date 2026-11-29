
package comp3011.assignment1.controller;

import comp3011.assignment1.dto.UptimeResponse;
import comp3011.assignment1.service.ServerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import comp3011.assignment1.dto.ShutdownResponse;
import comp3011.assignment1.dto.GlobalStatsResponse;
import comp3011.assignment1.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import comp3011.assignment1.dto.GlobalUsageResponse;


@RestController
public class AdminController {
	private final ServerService serverService;

	public AdminController(ServerService serverService) {
		this.serverService = serverService;
	}
	@GetMapping(value="/api/v1/admin/uptime")
	public UptimeResponse uptime() {
		return serverService.getUptime();
	}

	@PostMapping(value="/api/v1/admin/shutdown")
	public ResponseEntity<?> shutdown(HttpServletRequest request) {
		boolean accepted = serverService.requestShutdown();
		
		if (!accepted) {
			ErrorResponse errorResponse = new ErrorResponse(
					Instant.now().toString(), 409, "Conflict",
					"Graceful shutdown is already in progress.",
					request.getRequestURI());
			return ResponseEntity
					.status(409)
					.body(errorResponse);
		}
		
		ShutdownResponse shutdownResponse = new ShutdownResponse("Graceful shutdown requested.");
	    return ResponseEntity.status(202).body(shutdownResponse);
	}
	
	@GetMapping(value="api/v1/global/stats")
	public ResponseEntity<GlobalStatsResponse> globalStats(){
		GlobalStatsResponse stats = serverService.getGlobalStats();
		return ResponseEntity.ok(stats);
		
	}
	
	
	@GetMapping("/api/v1/global/usage")
	public GlobalUsageResponse globalUsage() {
		return serverService.getGlobalUsage();
		
	}
	
	}