package com.example.RubixCube.model;

import lombok.Data;

@Data
public class RequestModel {
    private String cube;
    public String getCube(){
        return this.cube;
    }
}
