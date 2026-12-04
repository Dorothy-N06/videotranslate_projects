package videoProject.videoServer.controller;

import org.springframework.web.bind.annotation.GetMapping;

import videoProject.videoServer.dto.GlobalStatsResponse;
import videoProject.videoServer.dto.UptimeResponse;
import videoProject.videoServer.service.AdminService;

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
}
