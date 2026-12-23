package com.velas.transitAds.repository;

import com.velas.transitAds.core.domain.ApplicationStatus;
import com.velas.transitAds.entity.CampaignApplication;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Slf4j
@Repository
public class CampaignApplicationRepository {

    private final MongoTemplate mongoTemplate;

    @Autowired
    public CampaignApplicationRepository(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public CampaignApplication save(CampaignApplication campaignApplication) {
        return mongoTemplate.save(campaignApplication);
    }

    public Optional<CampaignApplication> findById(ObjectId id) {
        try {
            return Optional.ofNullable(mongoTemplate.findById(id, CampaignApplication.class));
        } catch (Exception e) {
            log.error("Error finding application by id: ", e);
            return Optional.empty();
        }
    }

    public List<CampaignApplication> findByUserId(ObjectId userId) {
        Query query = new Query(Criteria.where("userId").is(userId));
        return mongoTemplate.find(query, CampaignApplication.class);
    }

    public List<CampaignApplication> findByCampaignId(ObjectId campaignId) {
        Query query = new Query(Criteria.where("campaignId").is(campaignId));
        return mongoTemplate.find(query, CampaignApplication.class);
    }

    public Optional<CampaignApplication> findByUserIdAndCampaignId(ObjectId userId, ObjectId campaignId) {
        Query query = new Query(Criteria.where("userId").is(userId).and("campaignId").is(campaignId));
        return Optional.ofNullable(mongoTemplate.findOne(query, CampaignApplication.class));
    }

    public void updateStatus(ObjectId id, ApplicationStatus status) {
        Query query = new Query(Criteria.where("_id").is(id));
        Update update = new Update()
                .set("status", status)
                .set("updatedAt", Instant.now());
        mongoTemplate.updateFirst(query, update, CampaignApplication.class);
    }
}