package com.spring2025.vietchefs.services.impl;

import com.spring2025.vietchefs.models.entity.Address;
import com.spring2025.vietchefs.models.entity.User;
import com.spring2025.vietchefs.models.exception.ResourceNotFoundException;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.models.payload.requestModel.CreateAddressRequest;
import com.spring2025.vietchefs.models.payload.requestModel.UpdateAddressRequest;
import com.spring2025.vietchefs.models.payload.responseModel.AddressResponse;
import com.spring2025.vietchefs.repositories.AddressRepository;
import com.spring2025.vietchefs.repositories.UserRepository;
import com.spring2025.vietchefs.services.AddressService;
import com.spring2025.vietchefs.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;

    private final UserRepository userRepository;

    private final GeoapifyService geoapify;

    private final ModelMapper modelMapper;

    @Override
    public AddressResponse getAddressById(Long id) {
        Address address = addressRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Address","id",id));
        return modelMapper.map(address, AddressResponse.class);
    }

    @Override
    public List<AddressResponse> getMyAddress() {
        // 1. Lấy đối tượng Authentication từ context
        var authentication = SecurityContextHolder.getContext().getAuthentication();

        // 2. Trích xuất userId từ claim (ép kiểu về Jwt)
        Long userId;
        if (authentication != null && authentication.getPrincipal() instanceof org.springframework.security.oauth2.jwt.Jwt jwt) {
            userId = jwt.getClaim("userId");
        } else {
            userId = null;
        }

        if (userId == null) {
            throw new VchefApiException(HttpStatus.FORBIDDEN,"Không tìm thấy UserId trong Token");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new VchefApiException(HttpStatus.NOT_FOUND, "User not found with id: " + userId));
        List<Address> addresses = addressRepository.findByUserAndIsDeletedFalse(user);

        return addresses.stream()
                .map(address -> modelMapper.map(address, AddressResponse.class))
                .collect(Collectors.toList());
    }

    @Override
    public List<AddressResponse> getAddressesFromUser() {
        Long userId = SecurityUtils.getCurrentUserId();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new VchefApiException(HttpStatus.NOT_FOUND, "User not found with id: " + userId));

        List<Address> addresses = addressRepository.findByUserAndIsDeletedFalse(user);

        return addresses.stream()
                .map(address -> modelMapper.map(address, AddressResponse.class))
                .collect(Collectors.toList());
    }

    @Override
    public AddressResponse createAddress(CreateAddressRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new VchefApiException(HttpStatus.NOT_FOUND, "User not found with id: " + userId));

        List<Address> existingAddresses = addressRepository.findByUserAndIsDeletedFalse(user);
        if (existingAddresses.size() >= 5) {
            throw new VchefApiException(HttpStatus.BAD_REQUEST, "User cannot have more than 5 addresses");
        }

        Address address = modelMapper.map(request, Address.class);

        address.setUser(user);
        locateAddress(address, request.getAddress(), request.getLatitude(), request.getLongitude());
        Address savedAddress = addressRepository.save(address);
        return modelMapper.map(savedAddress, AddressResponse.class);
    }

    @Override
    public AddressResponse updateAddress(UpdateAddressRequest request) {
        Long addressId = request.getId();
        Address existingAddress = addressRepository.findByIdAndUserIdAndIsDeletedFalse(addressId, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new VchefApiException(HttpStatus.NOT_FOUND,"Address not found with id: " + addressId));

        if (request.getTitle() != null) {
            existingAddress.setTitle(request.getTitle());
        }

        if (request.getAddress() != null || request.getLatitude() != null || request.getLongitude() != null) {
            String address = request.getAddress() != null ? request.getAddress() : existingAddress.getAddress();
            locateAddress(existingAddress, address, request.getLatitude(), request.getLongitude());
        }
        Address updatedAddress = addressRepository.save(existingAddress);
        return modelMapper.map(updatedAddress, AddressResponse.class);
    }

    private void locateAddress(Address entity, String address, Double latitude, Double longitude) {
        if (address == null || address.isBlank()) {
            throw new VchefApiException(HttpStatus.BAD_REQUEST, "Vui lòng nhập địa chỉ.");
        }
        var coordinates = geoapify.resolveCoordinates(address, latitude, longitude);
        entity.setAddress(address.strip());
        entity.setLatitude(coordinates.latitude());
        entity.setLongitude(coordinates.longitude());
        entity.setCoordinatesResolved(coordinates.isValid());
    }

    @Override
    public void deleteAddress(Long id) {
        Address address = addressRepository.findById(id)
                .orElseThrow(() -> new VchefApiException(HttpStatus.NOT_FOUND, "Address not found with id: " + id));
        address.setDeleted(true);
        addressRepository.save(address);
    }

}
