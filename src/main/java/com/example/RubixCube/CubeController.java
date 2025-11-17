package com.example.RubixCube;

import com.example.RubixCube.model.RequestModel;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@Controller
public class CubeController {
    private final CubeService cubeService;
    public CubeController(CubeService cubeService){
        this.cubeService= cubeService;
    }
    @PostMapping("/solve")
    public ResponseEntity<String> solve(@RequestBody  RequestModel requestModel){
        return ResponseEntity.ok(cubeService.solve(requestModel));
    }
    @GetMapping("/getstate")
    public ResponseEntity<String> getState(){
        String cubeState= "DUUBULDBFRBFRRULLLBRDFFFBLURDBFDFDRFRULBLUFDURRBLBDUDL";
        return ResponseEntity.ok(cubeState);
    }
}
