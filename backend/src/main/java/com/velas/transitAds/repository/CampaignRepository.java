package com.velas.transitAds.repository;

import com.velas.transitAds.core.domain.CampaignStatus;
import com.velas.transitAds.entity.Campaign;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Slf4j
@Repository
public class CampaignRepository {

    private final MongoTemplate mongoTemplate;

    @Autowired
    public CampaignRepository(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public Campaign save(Campaign campaign) {
        return mongoTemplate.save(campaign);
    }

    public Optional<Campaign> findById(ObjectId id) {
        try {
            return Optional.ofNullable(mongoTemplate.findById(id, Campaign.class));
        } catch (Exception e) {
            log.error("Error finding campaign by id: ", e);
            return Optional.empty();
        }
    }

    public List<Campaign> findByCompanyId(ObjectId companyId) {
        Query query = new Query(Criteria.where("companyId").is(companyId));
        return mongoTemplate.find(query, Campaign.class);
    }

    public List<Campaign> findByStatus(CampaignStatus status) {
        Query query = new Query(Criteria.where("status").is(status));
        return mongoTemplate.find(query, Campaign.class);
    }

    public void addApplicant(ObjectId campaignId, ObjectId userId) {
        Query query = new Query(Criteria.where("_id").is(campaignId));
        Update update = new Update().addToSet("applicantIds", userId);
        mongoTemplate.updateFirst(query, update, Campaign.class);
    }


    public void update(ObjectId id, String key, Object value) {
        Query query = new Query(Criteria.where("_id").is(id));
        Update update = new Update().set(key, value);
        mongoTemplate.updateFirst(query, update, Campaign.class);
    }

    public void deleteById(ObjectId id) {
        Query query = new Query(Criteria.where("_id").is(id));
        mongoTemplate.remove(query, Campaign.class);
    }
}
