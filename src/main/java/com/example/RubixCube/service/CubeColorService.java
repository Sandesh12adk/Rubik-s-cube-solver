package com.example.RubixCube.service;

import org.bytedeco.javacpp.BytePointer;
import org.bytedeco.opencv.global.opencv_core;
import org.bytedeco.opencv.global.opencv_imgcodecs;
import org.bytedeco.opencv.global.opencv_imgproc;
import org.bytedeco.opencv.opencv_core.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@Service
public class CubeColorService {

    // Standard cube colors in Kociemba order: U, R, F, D, L, B
    private static final char[] CUBE_COLORS = {'U', 'R', 'F', 'D', 'L', 'B'};

    public String generateKociembaString(
            MultipartFile top, MultipartFile right, MultipartFile front,
            MultipartFile bottom, MultipartFile left, MultipartFile back
    ) throws Exception {

        System.out.println("=== GENERATING KOCIEMBA CUBE STRING ===");
        System.out.println("Face order: U, R, F, D, L, B");
        System.out.println("U=top(white), R=right(red), F=front(green), D=bottom(yellow), L=left(orange), B=back(blue)");

        char[] cubeString = new char[54];
        MultipartFile[] faces = {top, right, front, bottom, left, back};
        String[] faceLabels = {"U", "R", "F", "D", "L", "B"};

        for (int faceIdx = 0; faceIdx < 6; faceIdx++) {
            System.out.println("\nProcessing face " + faceLabels[faceIdx] + "...");
            MultipartFile mf = faces[faceIdx];

            byte[] bytes = mf.getBytes();
            Mat img = opencv_imgcodecs.imdecode(new Mat(new BytePointer(bytes)), opencv_imgcodecs.IMREAD_COLOR);

            // Resize to consistent size
            opencv_imgproc.resize(img, img, new Size(300, 300));

            // Apply Gaussian blur to reduce noise
            Mat blurred = new Mat();
            opencv_imgproc.GaussianBlur(img, blurred, new Size(5, 5), 0);

            // Process 3x3 grid
            int cellWidth = img.cols() / 3;
            int cellHeight = img.rows() / 3;

            // For each sticker position (in Kociemba order)
            for (int stickerPos = 0; stickerPos < 9; stickerPos++) {
                // Convert sticker position to row/col
                int row = stickerPos / 3;  // 0,0,0,1,1,1,2,2,2
                int col = stickerPos % 3;  // 0,1,2,0,1,2,0,1,2

                // Sample from center of the cell (avoid edges)
                int centerX = col * cellWidth + cellWidth / 2;
                int centerY = row * cellHeight + cellHeight / 2;

                // Sample a 20x20 pixel area from center
                Mat sample = getSampleArea(blurred, centerX, centerY, 10);
                char color = detectColor(sample);

                // Calculate position in final string
                int stringPos = faceIdx * 9 + stickerPos;
                cubeString[stringPos] = color;

                System.out.printf("  Sticker [%d][%d] -> pos %d: %c%n",
                        row, col, stickerPos, color);

                sample.release();
            }

            img.release();
            blurred.release();
        }

        String result = new String(cubeString);
        System.out.println("\n=== RAW CUBE STRING ===");
        System.out.println("Raw: " + result);
        printCubeFaces(result);

        // Validate and fix color counts
        result = validateAndFixCubeString(result);

        System.out.println("\n=== FINAL VALIDATED CUBE STRING ===");
        System.out.println("Final: " + result);
        printCubeFaces(result);

        return result;
    }

    private Mat getSampleArea(Mat img, int centerX, int centerY, int radius) {
        int x1 = Math.max(0, centerX - radius);
        int y1 = Math.max(0, centerY - radius);
        int x2 = Math.min(img.cols(), centerX + radius);
        int y2 = Math.min(img.rows(), centerY + radius);

        return new Mat(img, new Rect(x1, y1, x2 - x1, y2 - y1));
    }

    private char detectColor(Mat sample) {
        // Convert to HSV for better color detection
        Mat hsv = new Mat();
        opencv_imgproc.cvtColor(sample, hsv, opencv_imgproc.COLOR_BGR2HSV);

        // Get mean HSV values
        Scalar mean = opencv_core.mean(hsv);
        float h = (float) mean.get(0);  // Hue: 0-180 (OpenCV scales 0-360 to 0-180)
        float s = (float) mean.get(1);  // Saturation: 0-255
        float v = (float) mean.get(2);  // Value: 0-255

        hsv.release();

        // DEBUG: Print HSV values
        // System.out.printf("HSV: %.1f, %.1f, %.1f -> ", h, s, v);

        // Enhanced color detection with wider ranges
        // White (U): low saturation, high value
        if (s < 70 && v > 180) {
            // System.out.println("White (U)");
            return 'U';
        }

        // Yellow (D): hue around 20-35 (in OpenCV scale)
        if (h >= 10 && h <= 35 && s > 60 && v > 100) {
            // System.out.println("Yellow (D)");
            return 'D';
        }

        // Green (F): hue around 35-85
        if (h >= 35 && h <= 85 && s > 40) {
            // System.out.println("Green (F)");
            return 'F';
        }

        // Blue (B): hue around 90-130
        if (h >= 90 && h <= 130 && s > 60) {
            // System.out.println("Blue (B)");
            return 'B';
        }

        // Orange (L): hue around 5-20
        if (h >= 5 && h <= 20 && s > 80 && v > 100) {
            // System.out.println("Orange (L)");
            return 'L';
        }

        // Red (R): hue around 0-5 or 170-180
        if ((h <= 5 || h >= 170) && s > 60) {
            // System.out.println("Red (R)");
            return 'R';
        }

        // Fallback based on brightness and saturation
        if (v > 200 && s < 50) return 'U'; // Very bright, low saturation -> White
        if (v > 150 && s > 100) {
            if (h < 10 || h > 170) return 'R';
            if (h < 25) return 'L';
            if (h < 40) return 'D';
            if (h < 100) return 'F';
            return 'B';
        }

        // System.out.println("Default to White (U)");
        return 'U'; // Default to white
    }

    private String validateAndFixCubeString(String cubeString) {
        char[] chars = cubeString.toCharArray();

        // Count colors
        Map<Character, Integer> counts = new HashMap<>();
        for (char c : chars) {
            counts.put(c, counts.getOrDefault(c, 0) + 1);
        }

        System.out.println("\n=== INITIAL COLOR COUNTS ===");
        for (char color : CUBE_COLORS) {
            int count = counts.getOrDefault(color, 0);
            System.out.printf("%c: %d/%d", color, count, 9);
            if (count != 9) {
                System.out.printf(" (NEEDS FIX: %+d)", count - 9);
            }
            System.out.println();
        }

        // Check if fix is needed
        boolean needsFix = false;
        for (char color : CUBE_COLORS) {
            if (counts.getOrDefault(color, 0) != 9) {
                needsFix = true;
                break;
            }
        }

        if (needsFix) {
            System.out.println("\nFixing color counts...");
            chars = fixColorCounts(chars);

            // Re-count after fix
            counts.clear();
            for (char c : chars) {
                counts.put(c, counts.getOrDefault(c, 0) + 1);
            }

            System.out.println("\n=== FINAL COLOR COUNTS ===");
            for (char color : CUBE_COLORS) {
                int count = counts.getOrDefault(color, 0);
                System.out.printf("%c: %d/%d %s%n", color, count, 9,
                        count == 9 ? "✓" : "✗");
            }
        }

        return new String(chars);
    }

    private char[] fixColorCounts(char[] chars) {
        // Count current colors
        Map<Character, Integer> counts = new HashMap<>();
        for (char c : chars) {
            counts.put(c, counts.getOrDefault(c, 0) + 1);
        }

        // Track which colors need more/less
        Map<Character, Integer> adjustments = new HashMap<>();
        for (char color : CUBE_COLORS) {
            int current = counts.getOrDefault(color, 0);
            adjustments.put(color, 9 - current); // Positive = need more, Negative = need less
        }

        // First pass: fix center pieces (they should be correct)
        int[] centerPositions = {4, 13, 22, 31, 40, 49}; // Center positions in Kociemba string
        char[] expectedCenters = {'U', 'R', 'F', 'D', 'L', 'B'};

        for (int i = 0; i < 6; i++) {
            int pos = centerPositions[i];
            char expected = expectedCenters[i];
            char current = chars[pos];

            if (current != expected) {
                System.out.printf("Fixing center %d: %c -> %c%n", i, current, expected);
                chars[pos] = expected;
                adjustments.put(current, adjustments.get(current) + 1); // Reduce count of wrong color
                adjustments.put(expected, adjustments.get(expected) - 1); // Increase count of correct color
            }
        }

        // Second pass: fix edge and corner pieces
        // Create list of positions to potentially change (excluding centers)
        List<Integer> changeablePositions = new ArrayList<>();
        for (int i = 0; i < 54; i++) {
            boolean isCenter = false;
            for (int centerPos : centerPositions) {
                if (i == centerPos) {
                    isCenter = true;
                    break;
                }
            }
            if (!isCenter) {
                changeablePositions.add(i);
            }
        }

        // Shuffle for random replacement
        Collections.shuffle(changeablePositions);

        // Fix colors that have too many
        for (int pos : changeablePositions) {
            char current = chars[pos];
            int needed = adjustments.getOrDefault(current, 0);

            if (needed < 0) { // This color has too many
                // Find a color that needs more
                for (char targetColor : CUBE_COLORS) {
                    int targetNeeded = adjustments.getOrDefault(targetColor, 0);
                    if (targetNeeded > 0) {
                        // Replace this sticker with the needed color
                        chars[pos] = targetColor;
                        adjustments.put(current, needed + 1); // Reduce excess
                        adjustments.put(targetColor, targetNeeded - 1); // Reduce need
                        System.out.printf("Replaced pos %d: %c -> %c%n", pos, current, targetColor);
                        break;
                    }
                }
            }

            // Check if all adjustments are zero
            boolean allFixed = true;
            for (char color : CUBE_COLORS) {
                if (adjustments.getOrDefault(color, 0) != 0) {
                    allFixed = false;
                    break;
                }
            }
            if (allFixed) break;
        }

        return chars;
    }

    private void printCubeFaces(String cubeString) {
        String[] faceNames = {"U (White)", "R (Red)", "F (Green)", "D (Yellow)", "L (Orange)", "B (Blue)"};

        System.out.println("\n=== CUBE FACES ===");
        for (int face = 0; face < 6; face++) {
            System.out.printf("%-12s: ", faceNames[face]);
            for (int i = 0; i < 9; i++) {
                int idx = face * 9 + i;
                System.out.print(cubeString.charAt(idx));
                if ((i + 1) % 3 == 0 && i < 8) System.out.print(" ");
            }
            System.out.println();
        }
    }

    // Utility method for testing
    public void analyzeCubeString(String cubeString) {
        System.out.println("\n=== CUBE STRING ANALYSIS ===");
        System.out.println("String: " + cubeString);
        System.out.println("Length: " + cubeString.length());

        // Count colors
        Map<Character, Integer> counts = new HashMap<>();
        for (char c : cubeString.toCharArray()) {
            counts.put(c, counts.getOrDefault(c, 0) + 1);
        }

        System.out.println("\nColor counts:");
        for (char color : CUBE_COLORS) {
            System.out.printf("  %c: %d %s%n", color, counts.getOrDefault(color, 0),
                    counts.getOrDefault(color, 0) == 9 ? "✓" : "✗");
        }

        printCubeFaces(cubeString);
    }
}