package com.lifeflow.bloodbank.dto;

import com.lifeflow.bloodbank.model.RequestStatus;
import com.lifeflow.bloodbank.model.Urgency;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

/** All request/response shapes in one place. */
public final class Dtos {
    private Dtos() {}

    private static final String GROUP = "(A|B|AB|O)[+-]";

    // ---- incoming ----
    public record DonorForm(
            @NotBlank @Size(max = 80) String name,
            @NotNull @Past LocalDate dob,
            @NotBlank @Pattern(regexp = "male|female|other") String gender,
            @NotBlank @Pattern(regexp = GROUP) String bloodGroup,
            @NotNull @Min(50) @Max(200) Integer weight,
            @NotBlank @Pattern(regexp = "[0-9]{10}") String phone,
            @Email @Size(max = 120) String email,
            @NotBlank @Size(max = 80) String city,
            @Size(max = 300) String address,
            boolean donatedRecently,
            @PastOrPresent LocalDate lastDonated) {}

    public record RequestForm(
            @NotBlank @Size(max = 80) String patient,
            @NotNull @Min(0) @Max(120) Integer age,
            @NotBlank @Pattern(regexp = GROUP) String bloodGroup,
            @NotNull @Min(1) @Max(10) Integer units,
            @NotBlank @Size(max = 120) String hospital,
            @NotBlank @Size(max = 80) String contactPerson,
            @NotBlank @Pattern(regexp = "[0-9]{10}") String phone,
            @NotNull @FutureOrPresent LocalDate neededBy,
            @NotNull Urgency urgency,
            @Size(max = 300) String reason) {}

    public record StockUpdate(
            @NotNull @Min(0) @Max(100000) Integer units,
            LocalDate nearestExpiry) {}

    public record LoginForm(@NotBlank String username, @NotBlank String password) {}

    // ---- outgoing ----
    public record DonorView(String code, String name, String bloodGroup, String city,
                            LocalDate lastDonated, boolean eligible, long waitDays) {}

    public record PendingDonorView(String id, String code, String name, String bloodGroup,
                                   String city, String phone) {}

    public record RequestView(String id, String code, String patient, String bloodGroup, int units,
                              String hospital, String contactPerson, String phone,
                              Urgency urgency, LocalDate neededBy, RequestStatus status) {}

    public record StockView(String bloodGroup, int units, String status, LocalDate nearestExpiry) {}

    public record Stats(long donors, long unitsAvailable, long fulfilledThisMonth, long hospitalsServed) {}

    public record AdminSummary(long totalDonors, long unitsInStock, long pendingRequests,
                               long lowGroups, long pendingDonors) {}

    public record Created(String code) {}
    public record Token(String token) {}
}
