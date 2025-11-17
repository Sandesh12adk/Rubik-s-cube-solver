package com.example.RubixCube;

import com.example.RubixCube.model.RequestModel;
import com.example.RubixCube.model.ResponseModel;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URI;

@Service
public class CubeService {
    private final RestTemplate restTemplate;
    private final String URL= "http://localhost:5000/solve";
    public CubeService(RestTemplate restTemplate){
        this.restTemplate= restTemplate;
    }
    public String solve(RequestModel requestModel) {
        ResponseEntity<ResponseModel> response = restTemplate.postForEntity(
                URL,
                requestModel,
                ResponseModel.class
                );
        if (response.getStatusCode().is2xxSuccessful()) {
            return response.getBody().getSolution();
        }
        throw new RuntimeException("Solver.py is having issue");
    }
}
