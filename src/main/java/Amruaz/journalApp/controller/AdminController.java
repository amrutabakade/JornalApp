package Amruaz.journalApp.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import Amruaz.journalApp.Entity.UserEntry;
import Amruaz.journalApp.Schedular.UserSchedular;
import Amruaz.journalApp.Service.UserEntryService;
import Amruaz.journalApp.cache.AppCache;

@RestController
@RequestMapping("/admin")
public class AdminController {

	@Autowired
	private UserEntryService userEntryService;
	
	@Autowired
	private AppCache appCache;

	@Autowired
	private UserSchedular userSchedular;

	/** Runs the weekly sentiment job on demand (handy for demos instead of waiting for Sunday 9am). */
	@PostMapping("/trigger-weekly-report")
	public void triggerWeeklyReport()
	{
		userSchedular.fetchUsersAndSendMail();
	}
	
	@GetMapping("/all-users")
	public List<UserEntry>  getAllUsers()
	{
		return userEntryService.findAll();
	}
	
	
	@PostMapping("/create-admin")
	public void createAdmin(@RequestBody UserEntry user)
	{
		userEntryService.saveAdmin(user);
	}
	
	@GetMapping("clear-cache")
	public void clearAppCache()
	{
		appCache.init();
	}
}
