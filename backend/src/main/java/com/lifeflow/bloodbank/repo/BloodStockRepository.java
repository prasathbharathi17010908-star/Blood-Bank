package com.lifeflow.bloodbank.repo;

import com.lifeflow.bloodbank.model.BloodStock;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface BloodStockRepository extends MongoRepository<BloodStock, String> {
}
