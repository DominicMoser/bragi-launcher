package com.dmoser.codyssey.bragi.launcher;

import org.jline.utils.AttributedString;
import org.jline.utils.AttributedStringBuilder;
import org.jline.utils.AttributedStyle;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.regex.Pattern;

public class ResourceReader {

    public static String readFileFromResources(String filename) {
        // Try to load the file from the resources folder
        try (InputStream inputStream = ResourceReader.class.getClassLoader().getResourceAsStream(filename)) {
            if (inputStream == null) {
                throw new IOException("File not found: " + filename);
            }

            // Read the input stream into a byte array (no character encoding conversion)
            byte[] fileBytes = inputStream.readAllBytes();

            // Convert the byte array to a String using UTF-8 encoding
            String content = new String(fileBytes, StandardCharsets.UTF_8);

            AttributedStringBuilder sb = new AttributedStringBuilder();
            var blockStyle = AttributedStyle.DEFAULT.foreground(75, 230, 255).background(AttributedStyle.RED);
            var fontStyle = AttributedStyle.DEFAULT.foreground(75, 230, 255);
            sb.append(content)
                    .styleMatches(Pattern.compile("█"), blockStyle)
                    .styleMatches(Pattern.compile("(?<![a-zA-Z0-9])[\\/\\\\_(),`](?![a-zA-Z0-9])"), fontStyle)
            ;

            return sb.toAnsi();


        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static String parseCustomStyles(String input) {
        // Return empty if input is null or empty
        if (input == null || input.isEmpty()) {
            return new AttributedString("", AttributedStyle.DEFAULT).toAnsi();
        }
        // Define the style to apply (green + bold in this example)
        AttributedStyle style =
                AttributedStyle.DEFAULT.foreground(AttributedStyle.BLUE).background(AttributedStyle.BLUE);


        AttributedStringBuilder sb = new AttributedStringBuilder();
        int index = 0;
        // Loop to find all [1]... [0] sections
        while (index < input.length()) {
            int start = input.indexOf("[1]", index);
            if (start < 0) {
                // No more styled markers, append the rest as default
                sb.append(input.substring(index));
                break;
            }
            // Append any text before the styled section
            sb.append(input.substring(index, start));
            int end = input.indexOf("[0]", start);
            if (end < 0) {
                // No closing marker: append rest and exit
                sb.append(input.substring(start + 3));
                break;
            }
            // Extract the styled text between [1] and [0]
            String between = input.substring(start + 3, end);
            // Apply the styled format to this segment
            sb.style(style).append(between).style(AttributedStyle.DEFAULT);
            // Move past the closing marker
            index = end + 3;
        }
        // Build and return the AttributedString
        return sb.toAttributedString().toAnsi();
    }


}