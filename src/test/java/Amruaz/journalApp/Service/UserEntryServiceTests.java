package Amruaz.journalApp.Service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import Amruaz.journalApp.Entity.UserEntry;
import Amruaz.journalApp.Repository.UserEntryRepo;

public class UserEntryServiceTests {
	
	@Autowired
	private UserEntryRepo userRepository;
	
	@Test
	public void testByUserName()
	{
		UserEntry user = userRepository.findByUsername("newuser");
		assertNotNull(user);
	}

}
