package Amruaz.journalApp.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import Amruaz.journalApp.Repository.UserRepositoryImpl;

@SpringBootTest
public class UserRepositoryImplTests {

	@Autowired
	private UserRepositoryImpl userRepositoryImpl;
	
	@Test
	public void testSaveNewUser()
	{
		userRepositoryImpl.getUsersForSentimentAnalysis();
	}
}
