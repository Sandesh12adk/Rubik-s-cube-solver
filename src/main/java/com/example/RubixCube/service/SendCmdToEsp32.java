package com.example.RubixCube.service;

import com.example.RubixCube.model.RequestModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class SendCmdToEsp32 {

    private final CubeService cubeService;
    private final SimpMessagingTemplate messagingTemplate;

    // Constructor injection (recommended over field injection)
    @Autowired
    public SendCmdToEsp32(CubeService cubeService, SimpMessagingTemplate messagingTemplate) {
        this.cubeService = cubeService;
        this.messagingTemplate = messagingTemplate;
    }

    public String send(RequestModel requestModel) {
        // Get the solution from the solver
        String solution = cubeService.solve(requestModel);

        // Convert solution to commands for ESP32
        String commands = convertSolutionToCommands(solution);

        // Send commands to ESP32 via WebSocket
        messagingTemplate.convertAndSend("/topic/cube-commands", commands);
        System.out.println("Commands sent to ESP32 on topic '/topic/cube-commands': " + commands);

        return solution; // Return the original solution to the client
    }

    private String convertSolutionToCommands(String solution) {
        if (solution == null || solution.trim().isEmpty()) {
            return "";
        }

        // Remove any extra spaces and split into individual moves
        String[] moves = solution.trim().split("\\s+");

        // Convert to ESP32-friendly format
        StringBuilder commands = new StringBuilder();
        for (int i = 0; i < moves.length; i++) {
            if (i > 0) {
                commands.append(",");
            }
            // Convert prime notation (') to 'p' for easier parsing on ESP32
            String move = moves[i].replace("'", "p");
            commands.append(move);
        }
        return commands.toString();
    }
}