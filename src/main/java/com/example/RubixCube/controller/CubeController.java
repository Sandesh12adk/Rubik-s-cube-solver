package com.example.RubixCube.controller;


import com.example.RubixCube.model.RequestModel;
import com.example.RubixCube.service.CubeColorService;
import com.example.RubixCube.service.CubeService;
import com.example.RubixCube.service.SendCmdToEsp32;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@Controller
public class CubeController {
    private final CubeService cubeService;
    private final CubeColorService cubeColorService;
    private final SendCmdToEsp32 sendCmdToEsp32;

    public CubeController(CubeService cubeService, CubeColorService cubeColorService, SendCmdToEsp32 sendCmdToEsp32) {
        this.cubeService = cubeService;
        this.cubeColorService = cubeColorService;
        this.sendCmdToEsp32 = sendCmdToEsp32;
    }

    @PostMapping("/solve")
    public ResponseEntity<String> solve(@RequestBody RequestModel requestModel) {
        try {
            System.out.println("=== /solve endpoint called ===");
            System.out.println("Received cube string: " + requestModel.getCube());
            System.out.println("Cube length: " + (requestModel.getCube() != null ? requestModel.getCube().length() : "null"));

            // Basic validation
            if (requestModel.getCube() == null || requestModel.getCube().isEmpty()) {
                return ResponseEntity.badRequest().body("{\"error\": \"Cube string is empty\"}");
            }

            if (requestModel.getCube().length() != 54) {
                return ResponseEntity.badRequest().body(
                        String.format("{\"error\": \"Cube string must be exactly 54 characters. Got %d characters\"}",
                                requestModel.getCube().length())
                );
            }

            // Validate characters
            String cube = requestModel.getCube();
            for (char c : cube.toCharArray()) {
                if (!"UDFBLR".contains(String.valueOf(c))) {
                    return ResponseEntity.badRequest().body(
                            String.format("{\"error\": \"Invalid character '%c' in cube string. Only U,D,F,B,L,R allowed.\"}", c)
                    );
                }
            }

            // Get solution from CubeService
            String solution = cubeService.solve(requestModel);
            sendCmdToEsp32.send(solution);
            // Return solution to frontend
            return ResponseEntity.ok("{\"solution\": \"" + solution + "\"}");
        } catch (Exception e) {
            System.err.println("Error in /solve endpoint: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadAndGetCubeString(
            @RequestParam("front") MultipartFile front,
            @RequestParam("back") MultipartFile back,
            @RequestParam("left") MultipartFile left,
            @RequestParam("right") MultipartFile right,
            @RequestParam("top") MultipartFile top,
            @RequestParam("bottom") MultipartFile bottom
    ) {
        try {
            System.out.println("=== /upload endpoint called ===");

            // Check if all files are provided
            if (front.isEmpty() || back.isEmpty() || left.isEmpty() || right.isEmpty() || top.isEmpty() || bottom.isEmpty()) {
                return ResponseEntity.badRequest().body("All 6 face images are required");
            }

            // THE FIX: IMPORTANT - Different cube solvers expect different orientations!
            // For Kociemba solver:
            // We need to map PHYSICAL faces to Kociemba's ABSTRACT face order

            System.out.println("Mapping physical faces to Kociemba order...");
            System.out.println("Physical faces: Front=" + front.getOriginalFilename() +
                    ", Back=" + back.getOriginalFilename() +
                    ", Left=" + left.getOriginalFilename() +
                    ", Right=" + right.getOriginalFilename() +
                    ", Top=" + top.getOriginalFilename() +
                    ", Bottom=" + bottom.getOriginalFilename());

            // OPTION 1: If your photos are taken with standard orientation
            // Kociemba expects: U (white up), F (green front)
            // Your mapping might need to be:
            // top -> U, right -> R, front -> F, bottom -> D, left -> L, back -> B

            String cubeString = cubeColorService.generateKociembaString(
                    top,     // U (White) - Top
                    right,   // R (Red) - Right
                    front,   // F (Green) - Front
                    bottom,  // D (Yellow) - Bottom
                    left,    // L (Orange) - Left
                    back     // B (Blue) - Back
            );

            System.out.println("Returning cube string: " + cubeString);
            System.out.println("Cube string length: " + cubeString.length());

            // Print the cube string in readable format
            printCubeStringFormat(cubeString);

            return ResponseEntity.ok(cubeString);
        } catch (Exception e) {
            System.err.println("Error in /upload endpoint: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error: " + e.getMessage());
        }
    }

    private void printCubeStringFormat(String cubeString) {
        System.out.println("\n=== CUBE STRING FORMAT ===");
        String[] faceNames = {"U (White)", "R (Red)", "F (Green)", "D (Yellow)", "L (Orange)", "B (Blue)"};
        for (int face = 0; face < 6; face++) {
            System.out.printf("%-12s: ", faceNames[face]);
            for (int i = 0; i < 9; i++) {
                System.out.print(cubeString.charAt(face * 9 + i));
                if ((i + 1) % 3 == 0 && i < 8) System.out.print(" ");
            }
            System.out.println();
        }
    }

    // Optional: Add a health check endpoint
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Server is running");
    }
    @PostMapping("/debug-cube")
    public ResponseEntity<String> debugCubeString(@RequestBody String cubeString) {
        System.out.println("=== DEBUG CUBE STRING ===");
        System.out.println("Length: " + cubeString.length());

        // Print in face format
        String[] faces = {"U", "R", "F", "D", "L", "B"};
        for (int f = 0; f < 6; f++) {
            System.out.print(faces[f] + ": ");
            for (int i = 0; i < 9; i++) {
                int idx = f * 9 + i;
                System.out.print(cubeString.charAt(idx));
                if ((i + 1) % 3 == 0 && i < 8) System.out.print(" ");
            }
            System.out.println();
        }

        // Count colors
        Map<Character, Integer> counts = new HashMap<>();
        for (char c : cubeString.toCharArray()) {
            counts.put(c, counts.getOrDefault(c, 0) + 1);
        }

        System.out.println("\nColor counts:");
        for (char color : "URFDLB".toCharArray()) {
            System.out.println(color + ": " + counts.getOrDefault(color, 0));
        }

        return ResponseEntity.ok("Debug output printed to console");
    }
}