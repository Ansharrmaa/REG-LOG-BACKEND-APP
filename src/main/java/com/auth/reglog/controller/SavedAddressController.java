package com.auth.reglog.controller;

import com.auth.reglog.dto.request.SavedAddressRequest;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.entity.SavedAddress;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.SavedAddressRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/addresses")
@Tag(name = "Addresses", description = "Saved delivery address book and PIN code serviceability")
public class SavedAddressController {

    private static final Set<String> EXPRESS_PREFIXES = Set.of(
            "11", "12", "20", "30", "40", "41", "50", "56", "60", "70"
    );

    private final SavedAddressRepository addressRepository;

    public SavedAddressController(SavedAddressRepository addressRepository) {
        this.addressRepository = addressRepository;
    }

    @GetMapping
    @Operation(summary = "List saved addresses", description = "Returns all saved addresses for the logged-in user (default first).")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse> listAddresses(HttpServletRequest request) {
        User user = getAuthenticatedUser(request);
        List<Map<String, Object>> dtos = addressRepository.findByUserOrderByIsDefaultDescUpdatedAtDesc(user)
                .stream()
                .map(this::toDto)
                .toList();
        return ResponseEntity.ok(ApiResponse.of("Addresses retrieved", dtos));
    }

    @PostMapping
    @Operation(summary = "Save delivery address", description = "Saves a GPS-detected or entered delivery address under Home/Work/Boutique Pickup.")
    @Transactional
    public ResponseEntity<ApiResponse> saveAddress(
            @Valid @RequestBody SavedAddressRequest body,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        List<SavedAddress> existing = addressRepository.findByUserOrderByIsDefaultDescUpdatedAtDesc(user);
        boolean shouldSetDefault = Boolean.TRUE.equals(body.getMakeDefault()) || existing.isEmpty();

        if (shouldSetDefault) {
            addressRepository.clearDefaultForUser(user);
        }

        SavedAddress address = new SavedAddress();
        address.setUser(user);
        address.setLabel(body.getLabel() != null && !body.getLabel().isBlank() ? body.getLabel().trim() : "Home");
        address.setRecipientName(body.getRecipientName());
        address.setPhone(body.getPhone());
        address.setAddressLine1(body.getAddressLine1().trim());
        address.setAddressLine2(body.getAddressLine2() != null ? body.getAddressLine2().trim() : null);
        address.setCity(body.getCity().trim());
        address.setState(body.getState().trim());
        address.setPostalCode(body.getPostalCode().trim());
        address.setCountry(body.getCountry() != null && !body.getCountry().isBlank() ? body.getCountry().trim() : "India");
        address.setLatitude(body.getLatitude());
        address.setLongitude(body.getLongitude());
        address.setAccuracyMeters(body.getAccuracyMeters());
        address.setSource(body.getSource() != null ? body.getSource() : "manual");
        address.setDefault(shouldSetDefault);

        SavedAddress saved = addressRepository.save(address);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.of("Address saved to your account", toDto(saved)));
    }

    @PutMapping("/{id}/default")
    @Operation(summary = "Set default address", description = "Marks a saved address as the user's primary delivery destination.")
    @Transactional
    public ResponseEntity<ApiResponse> setDefault(
            @PathVariable("id") Long id,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        SavedAddress target = addressRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Address not found"));

        addressRepository.clearDefaultForUser(user);
        target.setDefault(true);
        SavedAddress updated = addressRepository.save(target);
        return ResponseEntity.ok(ApiResponse.of("Default delivery address updated", toDto(updated)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete saved address", description = "Removes a saved address from the user's address book.")
    @Transactional
    public ResponseEntity<ApiResponse> deleteAddress(
            @PathVariable("id") Long id,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        SavedAddress target = addressRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Address not found"));

        boolean wasDefault = target.isDefault();
        addressRepository.delete(target);

        if (wasDefault) {
            List<SavedAddress> remaining = addressRepository.findByUserOrderByIsDefaultDescUpdatedAtDesc(user);
            if (!remaining.isEmpty()) {
                SavedAddress first = remaining.get(0);
                first.setDefault(true);
                addressRepository.save(first);
            }
        }

        return ResponseEntity.ok(ApiResponse.of("Address deleted", Map.of("deletedId", id)));
    }

    @GetMapping("/serviceability")
    @Operation(summary = "Check PIN serviceability & ETA", description = "Returns delivery eligibility and estimated arrival date for an Indian PIN code.")
    public ResponseEntity<ApiResponse> checkServiceability(@RequestParam("postalCode") String postalCode) {
        String cleanPin = postalCode != null ? postalCode.trim() : "";
        if (!cleanPin.matches("^[1-9][0-9]{5}$")) {
            throw new AuthException(HttpStatus.BAD_REQUEST,
                    "Please enter a valid 6-digit Indian PIN code (e.g. 560076 or 400001).");
        }

        boolean isMetroExpress = EXPRESS_PREFIXES.contains(cleanPin.substring(0, 2));
        int businessDays = isMetroExpress ? 2 : 4;
        LocalDate etaDate = LocalDate.now().plusDays(businessDays);
        String formattedDate = etaDate.format(DateTimeFormatter.ofPattern("MMM d"));
        String tier = isMetroExpress ? "Complimentary Insured Express" : "Insured Pan-India Handloom Dispatch";

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("postalCode", cleanPin);
        result.put("serviceable", true);
        result.put("codAvailable", true);
        result.put("estimatedDays", businessDays);
        result.put("estimatedDate", formattedDate);
        result.put("serviceTier", tier);
        result.put("bannerText", "Estimated delivery to " + cleanPin + " by " + formattedDate + " — " + tier);
        return ResponseEntity.ok(ApiResponse.of("PIN code serviceable", result));
    }

    private Map<String, Object> toDto(SavedAddress a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("label", a.getLabel());
        m.put("recipientName", a.getRecipientName());
        m.put("phone", a.getPhone());
        m.put("addressLine1", a.getAddressLine1());
        m.put("addressLine2", a.getAddressLine2());
        m.put("city", a.getCity());
        m.put("state", a.getState());
        m.put("postalCode", a.getPostalCode());
        m.put("country", a.getCountry());
        m.put("latitude", a.getLatitude());
        m.put("longitude", a.getLongitude());
        m.put("accuracyMeters", a.getAccuracyMeters());
        m.put("source", a.getSource());
        m.put("isDefault", a.isDefault());
        m.put("formattedAddress", buildFormatted(a));
        return m;
    }

    private String buildFormatted(SavedAddress a) {
        return java.util.stream.Stream.of(
                        a.getAddressLine1(), a.getAddressLine2(), a.getCity(), a.getState(), a.getPostalCode(), a.getCountry()
                )
                .filter(s -> s != null && !s.isBlank())
                .collect(java.util.stream.Collectors.joining(", "));
    }

    private User getAuthenticatedUser(HttpServletRequest request) {
        Object attr = request.getAttribute("currentUser");
        if (attr instanceof User user) {
            return user;
        }
        throw new AuthException(HttpStatus.UNAUTHORIZED, "Authentication required");
    }
}
