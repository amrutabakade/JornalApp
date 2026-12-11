package Amruaz.journalApp.Repository;


import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import Amruaz.journalApp.Entity.UserEntry;

@Repository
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
