package com.loglens.repository;

import com.loglens.model.LogEvent;
import org.springframework.data.mongodb.repository.MongoRepository;

// MongoRepository: Provides built-in MongoDB database operations.
// LogEvent: Specifies which model this repository manages.
// String: Specifies the type of document ID.
//
// findAll(Pageable) is inherited from MongoRepository and is already used by
// LogIngestionService#getAllLogs. Do not declare it again here: a method named
// "findall" (lowercase "a") is parsed as a property query and fails startup
// with "No property 'findall' found for type 'LogEvent'".
public interface LogEventRepository extends MongoRepository<LogEvent, String> {
}
