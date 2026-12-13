package com.kerolos119.inkora.services;

import java.io.IOException;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.kerolos119.inkora.exception.CustomException;
import com.kerolos119.inkora.exception.ExceptionMessage;

@Service 
public class CloudinarySevice {

    private static final Logger log = LoggerFactory.getLogger(CloudinarySevice.class);
    
    private final Cloudinary cloudinary;

    @Value("${cloudinary.cloud-name:}")
    private String cloudName;

    @Value("${cloudinary.api-key:}")
    private String apiKey;

    @Value("${cloudinary.api-secret:}")
    private String apiSecret;

    public CloudinarySevice(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    private static final Map<String, String> FOLDERS = Map.of(
        "book", "inkora/books",
        "author", "inkora/authors",
        "post", "inkora/posts",
        "news", "inkora/news"
    );

    public String uploadImage(MultipartFile file, String type) throws IOException {

        if(file == null || file.isEmpty()) {
            throw new CustomException(ExceptionMessage.FILE_NOT_EMPTY);
        }

        String contentType = file.getContentType();
        if(contentType == null || !contentType.toLowerCase(java.util.Locale.ROOT).startsWith("image/")){
            throw new CustomException(ExceptionMessage.FILE_NOT_IMAGE);
        };

        String folder = FOLDERS.get(type == null ? "" : type.toLowerCase());
        if(folder == null) {
            throw new CustomException(ExceptionMessage.INVALID_UPLOAD_TYPE);
        }

        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank()) {
            throw new CustomException(ExceptionMessage.CLOUDINARY_NOT_CONFIGURED);
        }

        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                file.getBytes(),
                ObjectUtils.asMap(
                    "folder", folder,
                    "resource_type", "image"
                ));
            Object secureUrl = result.get("secure_url");
            if (secureUrl == null || secureUrl.toString().isBlank()) {
                throw new IllegalStateException("Cloudinary response did not include secure_url");
            }
            return secureUrl.toString();
        } catch (Exception ex) {
            log.error("Cloudinary image upload failed (type={}, contentType={}, size={} bytes)",
                type, contentType, file.getSize(), ex);
            throw new CustomException(ExceptionMessage.IMAGE_UPLOAD_FAILED, HttpStatus.BAD_GATEWAY);
        }
    }
}
