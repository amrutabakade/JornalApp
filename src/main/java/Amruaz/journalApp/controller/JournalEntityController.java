package Amruaz.journalApp.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;



import Amruaz.journalApp.Entity.JournalEntry;
import Amruaz.journalApp.Entity.UserEntry;
import Amruaz.journalApp.Service.EntryStatsService;
import Amruaz.journalApp.Service.JournalEntryService;
import Amruaz.journalApp.Service.UserEntryService;
import Amruaz.journalApp.model.JournalStats;


@RestController
@RequestMapping("/jrnl")
public class JournalEntityController {

	@Autowired
	private JournalEntryService journalEntryService;
	
	@Autowired
	private UserEntryService userEntryService;

	@Autowired
	private EntryStatsService entryStatsService;

	/** Activity counters for the logged-in user, maintained in Redis by the Kafka consumer. */
	@GetMapping("/stats")
	public JournalStats getStats()
	{
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		return entryStatsService.getStats(authentication.getName());
	}
	
	@GetMapping
	public List<JournalEntry> getAllJournalEntriesOfuser()
	{
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		UserEntry userEntry = userEntryService.findByUserName(authentication.getName());
		List<JournalEntry> journalEntries = userEntry.getJournalEntries();
		return journalEntries;
	}
	
	@PostMapping
	public boolean createEntry(@RequestBody JournalEntry myEntry)
	{
		try {
			Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
			UserEntry userEntry = userEntryService.findByUserName(authentication.getName());
			journalEntryService.saveEntry(myEntry, userEntry);				
		}catch(Exception e){
			System.out.println("problem in journal entry post request");
		}
		return true;
	}
	
	@GetMapping("/{id}")
	public ResponseEntity<JournalEntry> getJournalEntryById(@PathVariable String id) {
	    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
	    String username = authentication.getName();

	    UserEntry user = userEntryService.findByUserName(username);
	    if (user == null) {
	        return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
	    }

	    // Check if the user owns this entry
	    boolean ownsEntry = user.getJournalEntries()
	        .stream()
	        .anyMatch(x -> x.getId().equals(id));

	    if (!ownsEntry) {
	        return new ResponseEntity<>(HttpStatus.FORBIDDEN);
	    }

	    // Fetch entry safely
	    Optional<JournalEntry> journalEntry = journalEntryService.findById(id);
	    return journalEntry
	        .map(entry -> new ResponseEntity<>(entry, HttpStatus.OK))
	        .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
	}



	
	@DeleteMapping("/{id}")
	public boolean deleteJornalEntryById(@PathVariable String id)
	{
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		UserEntry userEntry = userEntryService.findByUserName(authentication.getName());
		
		boolean removed = userEntry.getJournalEntries().removeIf(x->x.getId().equals(id));
		
		if(removed)
		{
			userEntryService.saveUser(userEntry);
			journalEntryService.deleteById(id, userEntry.getUsername());
			return true;
			
		}
		return false;
	}
	
	@PutMapping("/{id}")
	public ResponseEntity<JournalEntry> updateJornalEntryById(@PathVariable String id, @RequestBody JournalEntry myEntry )
	{
		return journalEntryService.updateEntry(id, myEntry);
	}
	
}

