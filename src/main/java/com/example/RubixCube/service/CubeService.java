package com.example.RubixCube.service;


import com.example.RubixCube.model.RequestModel;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;

@Service
public class CubeService {
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String URL = "http://localhost:5000/solve";

    public CubeService(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    public String solve(RequestModel requestModel) {
        // Set headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));

        try {
            // Convert RequestModel to JSON string
            String requestBody = objectMapper.writeValueAsString(requestModel);

            // Debug: Print what we're sending
            System.out.println("=== DEBUG: Sending to solver ===");
            System.out.println("Cube string: " + requestModel.getCube());
            System.out.println("Request body: " + requestBody);

            // Validate cube string before sending
            if (requestModel.getCube() == null || requestModel.getCube().length() != 54) {
                throw new RuntimeException("Invalid cube string: must be exactly 54 characters");
            }

            HttpEntity<String> request = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(
                    URL,
                    request,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                String responseBody = response.getBody();
                System.out.println("Solver response: " + responseBody);

                // Parse the response
                if (responseBody.contains("solution")) {
                    // JSON response: {"solution": "R U R' U'"}
                    String solution = responseBody.replaceAll(".*\"solution\"\\s*:\\s*\"([^\"]+)\".*", "$1");
                    System.out.println("Extracted solution: " + solution);
                    return solution.trim();
                } else if (responseBody.contains("error")) {
                    throw new RuntimeException("Solver error: " + responseBody);
                } else {
                    // Assume it's plain text solution
                    return responseBody.trim();
                }
            } else {
                throw new RuntimeException("Solver returned status: " + response.getStatusCode());
            }

        } catch (Exception e) {
            System.err.println("Error in CubeService: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Error calling solver: " + e.getMessage(), e);
        }
    }
}
