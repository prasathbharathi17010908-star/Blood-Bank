package com.lifeflow.bloodbank.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

/** One document per blood group; the group itself is the _id. */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
@Document("blood_stock")
public class BloodStock {
    @Id private String bloodGroup;
    private int units;
    private LocalDate nearestExpiry;
}
