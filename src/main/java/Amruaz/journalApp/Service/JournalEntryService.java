package Amruaz.journalApp.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import Amruaz.journalApp.Entity.JournalEntry;
import Amruaz.journalApp.Entity.UserEntry;
import Amruaz.journalApp.Repository.JournalEntryRepo;

@Component
public class JournalEntryService {

	@Autowired
	private JournalEntryRepo journalEntryRepo;
	
	@Autowired
	private UserEntryService userEntryService;
	
	
	
	@Transactional
	public void saveEntry(JournalEntry journalEntry, UserEntry userEntry)
	{
		try
		{
			JournalEntry saved = journalEntryRepo.save(journalEntry);
			userEntry.getJournalEntries().add(saved);
			userEntryService.saveUser(userEntry);
		}catch(Exception e) {
			
			System.out.println("some error in commiting"+ e);	
		}
		
	}

	public List<JournalEntry> findAll() {
		// TODO Auto-generated method stub
		return journalEntryRepo.findAll();
	}

	public Optional<JournalEntry> findById(String id) {
        return journalEntryRepo.findById(id);
    }

    public void deleteById(String id) {
        journalEntryRepo.deleteById(id);
    }

    public ResponseEntity<JournalEntry> updateEntry(String id, JournalEntry newEntry) {
    	Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		UserEntry userEntry = userEntryService.findByUserName(authentication.getName());
		List<JournalEntry> collect = userEntry.getJournalEntries().stream().filter(x->x.getId().equals(id)).collect(Collectors.toList());
		
		if(!collect.isEmpty())
		{
			journalEntryRepo.findById(id)
		            .map(existing -> {
		                existing.setTitle(newEntry.getTitle());
		                existing.setContent(newEntry.getContent());
		                existing.setDate(newEntry.getDate());
		                return journalEntryRepo.save(existing);
		            });
		}
        return new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }
}
