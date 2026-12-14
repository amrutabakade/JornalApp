package Amruaz.journalApp.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import Amruaz.journalApp.Entity.UserEntry;
import Amruaz.journalApp.Repository.UserEntryRepo;


@Component
public class UserEntryService {
	@Autowired
	private UserEntryRepo userEntryRepo;
	
	
	// we need to create instance for logger int evry class but slf4j removes this problem
	private static final Logger logger = LoggerFactory.getLogger(UserEntryRepo.class);
	
	
	private static final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
	
	@CacheEvict(value = "userEntry" , key = "#userEntry.username")
	public void saveNewUser(UserEntry userEntry)
	{
		userEntry.setPassword(passwordEncoder.encode(userEntry.getPassword()));
		userEntry.setRoles(Arrays.asList("USER"));
		userEntryRepo.save(userEntry);
	}
	
	@CacheEvict(value = "userEntry", key = "#userEntry.username")
	public void saveUser(UserEntry userEntry)
	{
		userEntryRepo.save(userEntry);
	}
	
	@CacheEvict(value = "userEntry", key = "#userEntry.username")
	public void saveAdmin(UserEntry userEntry) {
		// TODO Auto-generated method stub
		userEntry.setPassword(passwordEncoder.encode(userEntry.getPassword()));
		userEntry.setRoles(Arrays.asList("USER", "ADMIN"));
		userEntryRepo.save(userEntry);
	}

	public List<UserEntry> findAll() {
		// TODO Auto-generated method stub
		return userEntryRepo.findAll();
	}

	public Optional<UserEntry> findById(ObjectId id) {
        return userEntryRepo.findById(id);
    }

    public void deleteById(ObjectId id) {
        userEntryRepo.deleteById(id);
    }

    @Cacheable(value = "userEntry")
    public UserEntry findByUserName(String username)
    {
    	System.out.println("Fetching user from MongoDB");
    	return userEntryRepo.findByUsername(username);
    }
    
    @Caching(evict = {
    		@CacheEvict(value = "userEntry", key = "T(org.springframework.security.core.context.SecurityContextHolder).getContext().getAuthentication().getName()"),
    		@CacheEvict(value = "userEntry", key = "#newEntry.username", condition = "#newEntry.username != null")
    })
    public ResponseEntity<?> updateEntry(UserEntry newEntry) {
    	Authentication authentication =  SecurityContextHolder.getContext().getAuthentication();
    	String username = authentication.getName();
    	UserEntry curUser =  userEntryRepo.findByUsername(username);
        
    	curUser.setUsername(newEntry.getUsername());
    	curUser.setPassword(newEntry.getPassword());
        
        saveNewUser(curUser);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @CacheEvict(value = "userEntry", key = "T(org.springframework.security.core.context.SecurityContextHolder).getContext().getAuthentication().getName()")
	public void deleteByUserName(UserEntry myEntry) {
		// TODO Auto-generated method stub
		Authentication authentication =  SecurityContextHolder.getContext().getAuthentication();
    	String username = authentication.getName();
    	userEntryRepo.deleteByUsername(username);
    	return;
	}


}
