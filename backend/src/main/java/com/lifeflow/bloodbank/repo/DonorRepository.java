package com.lifeflow.bloodbank.repo;

import com.lifeflow.bloodbank.model.Donor;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface DonorRepository extends MongoRepository<Donor, String> {
    List<Donor> findByScreenedTrueOrderByCreatedAtDesc();
    List<Donor> findByScreenedFalseOrderByCreatedAtAsc();
    long countByScreened(boolean screened);
    boolean existsByPhone(String phone);
}
