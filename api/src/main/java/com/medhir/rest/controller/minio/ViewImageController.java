package com.medhir.rest.controller.minio;

import com.medhir.rest.utils.MinioService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;

@RestController
@RequestMapping("/minio")
@RequiredArgsConstructor
public class ViewImageController {

    private final MinioService minioService;

    @GetMapping("/fetch-image")
    public void fetchImage(@RequestParam("url") String url, HttpServletResponse response) {
        try {
            // Remove the domain part (e.g., https://minio-dev.medhir.in/)
            String path = url.replaceFirst("https?://[^/]+/", "");

            // Split remaining path into bucket and object
            int firstSlashIndex = path.indexOf("/");
            if (firstSlashIndex == -1 || firstSlashIndex == path.length() - 1) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid image URL");
                return;
            }

            String bucket = path.substring(0, firstSlashIndex);
            String objectName = path.substring(firstSlashIndex + 1);

            minioService.streamImageFromMinio(bucket, objectName, response);

        } catch (Exception e) {
            e.printStackTrace();
            try {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to fetch image");
            } catch (IOException ignored) {}
        }
    }

}
