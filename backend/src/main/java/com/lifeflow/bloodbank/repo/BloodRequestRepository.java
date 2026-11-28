package com.lifeflow.bloodbank.repo;

import com.lifeflow.bloodbank.model.BloodRequest;
import com.lifeflow.bloodbank.model.RequestStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface BloodRequestRepository extends MongoRepository<BloodRequest, String> {
    List<BloodRequest> findByStatus(RequestStatus status);
    long countByStatus(RequestStatus status);
}
