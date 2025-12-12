package com.example.RubixCube.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Collections;

@RestController
public class TestController {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @GetMapping("/test-ws")
    public String testWebSocket() {
        String testMessage = "R,U,L,D,F,B";
        System.out.println("Sending test message: " + testMessage);

        // Method 1: Via STOMP
        messagingTemplate.convertAndSend("/topic/cube-commands", testMessage);

        // Method 2: Try with custom headers
        messagingTemplate.convertAndSend("/topic/cube-commands", testMessage,
                Collections.singletonMap("simpMessageType", "MESSAGE"));

        return "Test message sent: " + testMessage;
    }
}