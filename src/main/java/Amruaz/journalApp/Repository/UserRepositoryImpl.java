package Amruaz.journalApp.Repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import Amruaz.journalApp.Entity.UserEntry;

public class UserRepositoryImpl {

	@Autowired
	private MongoTemplate mongoTemplate;
	
	public List<UserEntry> getUsersForSentimentAnalysis()
	{
		Query query = new Query();
		query.addCriteria(Criteria.where("email").exists(true));
		query.addCriteria(Criteria.where("sentimentAnalysis").is(true));
		List<UserEntry> users = mongoTemplate.find(query, UserEntry.class);
		
		return users;
	}
}
