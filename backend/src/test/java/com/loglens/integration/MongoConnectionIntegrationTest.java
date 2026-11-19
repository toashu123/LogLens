
package com.loglens.integration;

import com.mongodb.client.MongoCollection;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class MongoConnectionIntegrationTest {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Test
    void shouldWriteAndReadDocumentFromMongoDB() {

        String testId = UUID.randomUUID().toString();

        MongoCollection<Document> collection =
                mongoTemplate.getCollection("loglens_connection_checks");

        Document document = new Document("_id", testId)
                .append("application", "LogLens")
                .append("status", "CONNECTED");

        try {
            // Write a document
            collection.insertOne(document);

            // Read the document
            Document savedDocument = collection.find(
                    new Document("_id", testId)
            ).first();

            // Verify the result
            assertNotNull(savedDocument);
            assertEquals("LogLens", savedDocument.getString("application"));
            assertEquals("CONNECTED", savedDocument.getString("status"));

        } finally {
            // Clean up the test document
            collection.deleteOne(new Document("_id", testId));
        }
    }
}
