package com.spring2025.vietchefs.services;

import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.repositories.ChatMessageRepository;
import com.spring2025.vietchefs.repositories.ImageRepository;
import com.spring2025.vietchefs.repositories.UserRepository;
import com.spring2025.vietchefs.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class MediaAccess {
    public static final String DOWNLOAD_PATH = "/api/v1/media/download/";
    private static final Pattern PUBLIC_CATALOG = Pattern.compile("^images/(dish|menu|user|review)/.*$");
    private static final Pattern CHAT_UPLOAD = Pattern.compile("^chat/users/(\\d+)/(\\d+)/.+$");
    private static final Pattern OWNED_UPLOAD = Pattern.compile("^media/users/(\\d+)/.+$");

    private final BookingReadAccess bookingAccess;
    private final ImageRepository images;
    private final ChatMessageRepository messages;
    private final UserRepository users;

    @Value("${storage.s3.bucket:${minio.bucket-name:vietchefs-media}}")
    private String bucket;

    public String uploadFolder(String folder, String recipient) {
        Long owner = SecurityUtils.getCurrentUserId();
        return switch (folder) {
            case "media" -> "media/users/" + owner;
            case "chat" -> "chat/users/" + owner + "/" + requireUserId(recipient);
            default -> throw new VchefApiException(HttpStatus.BAD_REQUEST, "Unsupported upload folder");
        };
    }

    public void requireRead(String objectName) {
        if (PUBLIC_CATALOG.matcher(objectName).matches() || SecurityUtils.isAdmin()) return;
        String userId = SecurityUtils.getCurrentUserId().toString();
        var chat = CHAT_UPLOAD.matcher(objectName);
        if (chat.matches()) {
            if (!userId.equals(chat.group(1)) && !userId.equals(chat.group(2))) throw forbidden();
            return;
        }
        var upload = OWNED_UPLOAD.matcher(objectName);
        if (upload.matches() && userId.equals(upload.group(1))) return;

        if (objectName.startsWith("images/booking_detail/")) {
            var image = images.findByEntityTypeAndImageUrlEndingWith("BOOKING_DETAIL", "/" + objectName)
                    .stream().filter(value -> objectName.equals(objectNameFromUrl(value.getImageUrl())))
                    .findFirst().orElseThrow(MediaAccess::forbidden);
            bookingAccess.detail(image.getEntityId());
            return;
        }
        if (objectName.startsWith("chat/")) {
            String username = SecurityUtils.getCurrentUsername();
            boolean participant = messages.findByContentTypeAndContentEndingWith("image", "/" + objectName).stream()
                    .anyMatch(message -> objectName.equals(objectNameFromUrl(message.getContent()))
                            && (username.equals(message.getSenderId()) || username.equals(message.getRecipientId())));
            if (participant) return;
        }
        throw forbidden();
    }

    public void requireDelete(String objectName) {
        if (SecurityUtils.isAdmin()) return;
        var upload = OWNED_UPLOAD.matcher(objectName);
        if (!upload.matches() || !SecurityUtils.getCurrentUserId().toString().equals(upload.group(1))) throw forbidden();
    }

    public String chatAttachment(String value, String sender, String recipient) {
        String objectName = objectNameFromUrl(value);
        if (objectName == null) {
            throw new VchefApiException(HttpStatus.BAD_REQUEST, "Use a chat upload for image messages");
        }
        var upload = CHAT_UPLOAD.matcher(objectName);
        if (!upload.matches() || !requireUserId(sender).toString().equals(upload.group(1))
                || !requireUserId(recipient).toString().equals(upload.group(2))) throw forbidden();
        return DOWNLOAD_PATH + objectName;
    }

    private Long requireUserId(String username) {
        if (username == null || username.isBlank()) {
            throw new VchefApiException(HttpStatus.BAD_REQUEST, "Chat recipient is required");
        }
        return users.findByUsername(username).orElseThrow(
                () -> new VchefApiException(HttpStatus.NOT_FOUND, "Chat user not found")).getId();
    }

    private String objectNameFromUrl(String value) {
        if (value == null) return null;
        try {
            String path = URI.create(value).getPath();
            if (path == null) return null;
            if (path.startsWith(DOWNLOAD_PATH)) return path.substring(DOWNLOAD_PATH.length());
            String legacyPrefix = "/" + bucket + "/";
            return path.startsWith(legacyPrefix) ? path.substring(legacyPrefix.length()) : null;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static VchefApiException forbidden() {
        return new VchefApiException(HttpStatus.FORBIDDEN, "You do not have access to this media");
    }
}
