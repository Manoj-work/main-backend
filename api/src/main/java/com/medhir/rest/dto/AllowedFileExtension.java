package com.medhir.rest.dto;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Getter
public enum AllowedFileExtension {
    JPG(".jpg"),
    JPEG(".jpeg"),
    PNG(".png"),
    PDF(".pdf");

    private final String extension;

    AllowedFileExtension(String extension) {
        this.extension = extension;
    }

    // Checks if filename ends with a valid extension
    public static boolean isAllowed(String filename) {
        if (filename == null) return false;
        return Arrays.stream(values())
                .anyMatch(ext -> filename.toLowerCase().endsWith(ext.getExtension()));
    }

    // Returns a string like [.jpg, .jpeg, .png, .pdf]
    public static List<String> getAllExtensions() {
        return Arrays.stream(values())
                .map(AllowedFileExtension::getExtension)
                .collect(Collectors.toList());
    }
}
