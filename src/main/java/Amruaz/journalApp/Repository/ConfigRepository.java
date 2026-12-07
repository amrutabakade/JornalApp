package Amruaz.journalApp.Repository;

import org.bson.types.ObjectId;

import org.springframework.data.mongodb.repository.MongoRepository;

import Amruaz.journalApp.Entity.Config;



public interface ConfigRepository extends MongoRepository<Config, ObjectId>{

}
