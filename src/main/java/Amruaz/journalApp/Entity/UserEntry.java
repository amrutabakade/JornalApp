package Amruaz.journalApp.Entity;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import com.mongodb.lang.NonNull;



@Document(collection="UserEntity")

public class UserEntry {
	
	@Id
	private String id;
	
	@Indexed(unique=true) //--> only created when configured in application properties
	@NonNull
	private String username;
	
	private String email;
	
	private boolean sentimentAnalysis;
	
	@NonNull
	private String password;
	
	//every user will have many journal 
	@DBRef
	private List<JournalEntry> journalEntries = new ArrayList<>();
	
	@NonNull
	private List<String> Roles = new ArrayList<>();

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public List<JournalEntry> getJournalEntries() {
		return journalEntries;
	}

	public void setJournalEntries(List<JournalEntry> journalEntries) {
		this.journalEntries = journalEntries;
	}

	public List<String> getRoles() {
		return Roles;
	}

	public void setRoles(List<String> roles) {
		Roles = roles;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public boolean isSentimentAnalysis() {
		return sentimentAnalysis;
	}

	public void setSentimentAnalysis(boolean sentimentAnalysis) {
		this.sentimentAnalysis = sentimentAnalysis;
	}
	
	
}
