package com.example.RubixCube.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
public class WebSocketController {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/send-command")
    @SendTo("/topic/cube-commands")
    public String sendCommand(String command) {
        // Process the command if needed
        return command;
    }

    // You can add more message handling methods here
}
