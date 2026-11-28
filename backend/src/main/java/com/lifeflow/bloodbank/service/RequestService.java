package com.lifeflow.bloodbank.service;

import com.lifeflow.bloodbank.dto.Dtos.RequestForm;
import com.lifeflow.bloodbank.dto.Dtos.RequestView;
import com.lifeflow.bloodbank.model.BloodRequest;
import com.lifeflow.bloodbank.model.RequestStatus;
import com.lifeflow.bloodbank.repo.BloodRequestRepository;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

@Service
public class RequestService {
    private final BloodRequestRepository repo;
    private final StockService stock;
    private final MongoTemplate mongo;

    public RequestService(BloodRequestRepository repo, StockService stock, MongoTemplate mongo) {
        this.repo = repo;
        this.stock = stock;
        this.mongo = mongo;
    }

    public static String code(String id) {
        return "R" + id.substring(id.length() - 5).toUpperCase();
    }

    public RequestView view(BloodRequest r) {
        return new RequestView(r.getId(), code(r.getId()), r.getPatient(), r.getBloodGroup(), r.getUnits(),
                r.getHospital(), r.getContactPerson(), r.getPhone(), r.getUrgency(), r.getNeededBy(), r.getStatus());
    }

    public BloodRequest submit(RequestForm f) {
        BloodRequest r = new BloodRequest();
        r.setPatient(f.patient().trim());
        r.setAge(f.age());
        r.setBloodGroup(f.bloodGroup());
        r.setUnits(f.units());
        r.setHospital(f.hospital().trim());
        r.setContactPerson(f.contactPerson().trim());
        r.setPhone(f.phone());
        r.setNeededBy(f.neededBy());
        r.setUrgency(f.urgency());
        r.setReason(f.reason() == null || f.reason().isBlank() ? null : f.reason().trim());
        r.setStatus(RequestStatus.PENDING);
        r.setCreatedAt(Instant.now());
        return repo.save(r);
    }

    /** Most urgent first, then oldest first. */
    public List<RequestView> pending() {
        return repo.findByStatus(RequestStatus.PENDING).stream()
                .sorted(Comparator.comparing(BloodRequest::getUrgency).thenComparing(BloodRequest::getCreatedAt))
                .map(this::view)
                .toList();
    }

    /**
     * Claims the request atomically (PENDING -> APPROVED) so a double click cannot approve it twice,
     * then takes the units from stock. If stock is too low the claim is rolled back.
     */
    public RequestView approve(String id) {
        BloodRequest r = mongo.findAndModify(
                Query.query(Criteria.where("_id").is(id).and("status").is(RequestStatus.PENDING)),
                new Update().set("status", RequestStatus.APPROVED).set("decidedAt", Instant.now()),
                FindAndModifyOptions.options().returnNew(true),
                BloodRequest.class);
        if (r == null) throw notPendingOrMissing(id);

        if (!stock.take(r.getBloodGroup(), r.getUnits())) {
            mongo.updateFirst(Query.query(Criteria.where("_id").is(id)),
                    new Update().set("status", RequestStatus.PENDING).unset("decidedAt"), BloodRequest.class);
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Not enough " + r.getBloodGroup() + " in stock (" + stock.available(r.getBloodGroup())
                            + " available, " + r.getUnits() + " needed).");
        }
        return view(r);
    }

    public RequestView reject(String id) {
        BloodRequest r = mongo.findAndModify(
                Query.query(Criteria.where("_id").is(id).and("status").is(RequestStatus.PENDING)),
                new Update().set("status", RequestStatus.REJECTED).set("decidedAt", Instant.now()),
                FindAndModifyOptions.options().returnNew(true),
                BloodRequest.class);
        if (r == null) throw notPendingOrMissing(id);
        return view(r);
    }

    private ResponseStatusException notPendingOrMissing(String id) {
        return repo.existsById(id)
                ? new ResponseStatusException(HttpStatus.CONFLICT, "This request has already been handled.")
                : new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found.");
    }

    public long pendingCount() {
        return repo.countByStatus(RequestStatus.PENDING);
    }

    public long fulfilledThisMonth() {
        Instant start = LocalDate.now().withDayOfMonth(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
        return mongo.count(Query.query(Criteria.where("status").is(RequestStatus.APPROVED)
                .and("decidedAt").gte(start)), BloodRequest.class);
    }

    public long hospitalsServed() {
        return mongo.findDistinct(Query.query(Criteria.where("status").is(RequestStatus.APPROVED)),
                "hospital", BloodRequest.class, String.class).size();
    }
}
