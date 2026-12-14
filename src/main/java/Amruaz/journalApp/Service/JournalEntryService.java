package Amruaz.journalApp.Service;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import Amruaz.journalApp.Entity.JournalEntry;
import Amruaz.journalApp.Entity.UserEntry;
import Amruaz.journalApp.Repository.JournalEntryRepo;
import Amruaz.journalApp.config.RedisCacheConfig;
import Amruaz.journalApp.kafka.KafkaEventPublisher;
import Amruaz.journalApp.model.JournalEntryEvent;
import Amruaz.journalApp.model.JournalEventType;

@Component
public class JournalEntryService {

	private static final Logger log = LoggerFactory.getLogger(JournalEntryService.class);

	@Autowired
	private JournalEntryRepo journalEntryRepo;
	
	@Autowired
	private UserEntryService userEntryService;

	@Autowired
	private KafkaEventPublisher kafkaEventPublisher;
	
	@Transactional
	public void saveEntry(JournalEntry journalEntry, UserEntry userEntry)
	{
		try
		{
			JournalEntry saved = journalEntryRepo.save(journalEntry);
			userEntry.getJournalEntries().add(saved);
			userEntryService.saveUser(userEntry);

			kafkaEventPublisher.publishJournalEvent(
					JournalEntryEvent.of(JournalEventType.CREATED, userEntry.getUsername(), saved.getId()));
		}catch(Exception e) {
			log.error("some error in commiting", e);
		}
		
	}

	public List<JournalEntry> findAll() {
		return journalEntryRepo.findAll();
	}

	/** Read-through Redis cache: first call hits MongoDB, later calls are served from Redis. */
	@Cacheable(cacheNames = RedisCacheConfig.JOURNAL_ENTRIES, key = "#id", unless = "#result == null || #result.isEmpty()")
	public Optional<JournalEntry> findById(String id) {
        return journalEntryRepo.findById(id);
    }

	@CacheEvict(cacheNames = RedisCacheConfig.JOURNAL_ENTRIES, key = "#id")
    public void deleteById(String id, String username) {
        journalEntryRepo.deleteById(id);
        kafkaEventPublisher.publishJournalEvent(JournalEntryEvent.of(JournalEventType.DELETED, username, id));
    }

	@CacheEvict(cacheNames = RedisCacheConfig.JOURNAL_ENTRIES, key = "#id")
    public ResponseEntity<JournalEntry> updateEntry(String id, JournalEntry newEntry) {
    	Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		UserEntry userEntry = userEntryService.findByUserName(authentication.getName());
		boolean ownsEntry = userEntry.getJournalEntries().stream().anyMatch(x -> x.getId().equals(id));

		if(!ownsEntry)
		{
			return new ResponseEntity<>(HttpStatus.NOT_FOUND);
		}

		return journalEntryRepo.findById(id)
				.map(existing -> {
					existing.setTitle(newEntry.getTitle());
					existing.setContent(newEntry.getContent());
					existing.setDate(newEntry.getDate());
					JournalEntry saved = journalEntryRepo.save(existing);
					kafkaEventPublisher.publishJournalEvent(
							JournalEntryEvent.of(JournalEventType.UPDATED, userEntry.getUsername(), id));
					return new ResponseEntity<>(saved, HttpStatus.OK);
				})
				.orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }
}
