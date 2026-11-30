package com.auth.reglog.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SavedAddressRequest {

    @Size(max = 40, message = "Label cannot exceed 40 characters")
    private String label = "Home";

    @Size(max = 120)
    private String recipientName;

    @Size(max = 20)
    private String phone;

    @NotBlank(message = "Street address is required")
    @Size(max = 255)
    private String addressLine1;

    @Size(max = 255)
    private String addressLine2;

    @NotBlank(message = "City is required")
    @Size(max = 100)
    private String city;

    @NotBlank(message = "State is required")
    @Size(max = 100)
    private String state;

    @NotBlank(message = "PIN / postal code is required")
    @Size(max = 20)
    private String postalCode;

    @Size(max = 100)
    private String country = "India";

    private Double latitude;
    private Double longitude;
    private Integer accuracyMeters;
    private String source = "manual";
    private Boolean makeDefault = true;

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddressLine1() { return addressLine1; }
    public void setAddressLine1(String addressLine1) { this.addressLine1 = addressLine1; }
    public String getAddressLine2() { return addressLine2; }
    public void setAddressLine2(String addressLine2) { this.addressLine2 = addressLine2; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public Integer getAccuracyMeters() { return accuracyMeters; }
    public void setAccuracyMeters(Integer accuracyMeters) { this.accuracyMeters = accuracyMeters; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public Boolean getMakeDefault() { return makeDefault; }
    public void setMakeDefault(Boolean makeDefault) { this.makeDefault = makeDefault; }
}
