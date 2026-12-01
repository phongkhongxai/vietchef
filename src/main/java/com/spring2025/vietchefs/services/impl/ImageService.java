package com.spring2025.vietchefs.services.impl;

import com.spring2025.vietchefs.models.entity.*;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.repositories.*;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ImageService {
//    AzureBlobStorageService azureBlobStorageService;
    RustfsStorageService rustfsStorageService;
    ImageRepository imageRepository;
    DishRepository dishRepository;
    UserRepository userRepository;
    BookingDetailRepository bookingDetailRepository;
    ReviewRepository reviewRepository;
    MenuRepository menuRepository;

    public String uploadImage(MultipartFile file, Long entityId, String entityType) throws IOException {
        // Upload ảnh lên Azure Blob Storage
        String imageUrl = rustfsStorageService.uploadMedia(file, "images/" + entityType.toLowerCase()).getUrl();
        Image image = new Image();

        // Lưu thông tin ảnh vào cơ sở dữ liệu (ví dụ: món ăn, người dùng, review, v.v.)
        if ("DISH".equals(entityType)) {
            Optional<Dish> dishOptional = dishRepository.findById(entityId);
            if (dishOptional.isPresent()) {
                Dish dish = dishOptional.get();
                dish.setImageUrl(imageUrl);
                dishRepository.save(dish); // Cập nhật ảnh cho món ăn
                Image image1 = Image.builder()
                        .imageUrl(imageUrl) // Link ảnh
                        .entityType(entityType)
                        .entityId(entityId)
                        .build();

                image = imageRepository.save(image1);
            }else{
                throw new VchefApiException(HttpStatus.NOT_FOUND, "Dish not found");
            }
        } else if ("USER".equals(entityType)) {
            // Nếu entity là người dùng
            Optional<User> userOptional = userRepository.findById(entityId);
            if (userOptional.isPresent()) {
                User user = userOptional.get();
                user.setAvatarUrl(imageUrl);
                userRepository.save(user); // Cập nhật ảnh avatar cho người dùng
                 Image image1 = Image.builder()
                        .imageUrl(imageUrl) // Link ảnh
                        .entityType(entityType)
                        .entityId(entityId)
                        .build();
                image = imageRepository.save(image1);
            }else{
                throw new VchefApiException(HttpStatus.NOT_FOUND, "User not found");
            }
        } else if ("REVIEW".equals(entityType)) {
            // Nếu entity là review
            Optional<Review> reviewOptional = reviewRepository.findById(entityId);
            if (reviewOptional.isPresent()) {
                Review review = reviewOptional.get();
                // Cập nhật ảnh đại diện cho review nếu chưa có
                if (review.getImageUrl() == null || review.getImageUrl().isEmpty()) {
                    review.setImageUrl(imageUrl);
                    reviewRepository.save(review);
                }

                Image image1 = Image.builder()
                        .imageUrl(imageUrl)
                        .entityType(entityType)
                        .entityId(entityId)
                        .build();
                image = imageRepository.save(image1);
            }
            else {
                throw new VchefApiException(HttpStatus.NOT_FOUND, "Review not found");
            }
        }else if ("BOOKING_DETAIL".equals(entityType)) {
            Optional<BookingDetail> detailOptional = bookingDetailRepository.findById(entityId);
            if (detailOptional.isPresent()) {
                Image image1 = Image.builder()
                        .imageUrl(imageUrl)
                        .entityType(entityType)
                        .entityId(entityId)
                        .build();
                image = imageRepository.save(image1);
            }
            else {
                throw new VchefApiException(HttpStatus.NOT_FOUND, "BookingDetail not found");
            }
        }
        else if ("MENU".equals(entityType)) {
            Optional<Menu> menuOp = menuRepository.findById(entityId);
            if (menuOp.isPresent()) {
                Menu menu = menuOp.get();
                menu.setImageUrl(imageUrl);
                menuRepository.save(menu);
                Image image1 = Image.builder()
                        .imageUrl(imageUrl)
                        .entityType(entityType)
                        .entityId(entityId)
                        .build();
                image = imageRepository.save(image1);
            } else {
                throw new VchefApiException(HttpStatus.NOT_FOUND, "Menu not found");
            }
        }
        return image.getImageUrl();
    }
    
    public List<Image> getImagesByEntity(String entityType, Long entityId) {
        return imageRepository.findByEntityTypeAndEntityId(entityType, entityId);
    }
}
