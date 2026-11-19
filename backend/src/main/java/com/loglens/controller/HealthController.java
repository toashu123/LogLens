package com.loglens.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController  //Marks the class as a REST controller. Return values are written to the HTTP response body.
@RequestMapping("/api/v1") //Defines the common URL prefix.
public class HealthController {
    
    @GetMapping("/health") //Maps HTTP GET requests to the method.
    public Map<String, String> health(){
        //Spring's HTTP message conversion mechanism uses Jackson to serialize the returned Map into JSON.
        return Map.of(
                "application", "LogLens",
                "status", "UP",
                "message", "LogLens backend is running"
        );
    }
}