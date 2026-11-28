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
@Document("donors")
public class Donor {
    @Id private String id;
    private String name;
    private LocalDate dob;
    private String gender;
    private String bloodGroup;
    private int weight;
    @Indexed(unique = true) private String phone;
    private String email;
    private String city;
    private String address;
    private LocalDate lastDonated;
    @Indexed private boolean screened;
    private Instant createdAt;
}
