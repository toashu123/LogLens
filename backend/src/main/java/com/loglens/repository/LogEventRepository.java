package com.loglens.repository;

import com.loglens.model.LogEvent;
import org.springframework.data.mongodb.repository.MongoRepository;

// MongoRepository: Provides built-in MongoDB database operations.
// LogEvent: Specifies which model this repository manages.
// String: Specifies the type of document ID.
public interface LogEventRepository extends MongoRepository<LogEvent, String> {

}