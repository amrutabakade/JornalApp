package Amruaz.journalApp.cache;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import Amruaz.journalApp.Repository.ConfigRepository;
import jakarta.annotation.PostConstruct;
import Amruaz.journalApp.Entity.Config;

@Component
public class AppCache {
	
	@Autowired
	private ConfigRepository configRepository;

	public  Map<String, String> appCache;
	
	@PostConstruct
	public void init()
	{
		appCache = new HashMap<>();
		List<Config> all =  configRepository.findAll();
		
		for(Config config : all)
		{
			appCache.put(config.getKey(), config.getValue());
		}
	}
}
