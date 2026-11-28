package com.lifeflow.bloodbank.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;

@Getter @Setter @NoArgsConstructor
@Document("blood_requests")
public class BloodRequest {
    @Id private String id;
    private String patient;
    private int age;
    private String bloodGroup;
    private int units;
    private String hospital;
    private String contactPerson;
    private String phone;
    private LocalDate neededBy;
    private Urgency urgency;
    private String reason;
    @Indexed private RequestStatus status = RequestStatus.PENDING;
    private Instant createdAt;
    private Instant decidedAt;
}
