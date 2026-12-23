package com.velas.transitAds.entity;

import com.velas.transitAds.core.domain.CampaignStatus;
import com.velas.transitAds.core.domain.Vehicle;
import lombok.*;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.geo.Point;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexed;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Document(collection = "campaigns")
public class Campaign {

    @Id
    private ObjectId id;
    @Indexed
    private ObjectId companyId;
    @Indexed
    private List<ObjectId> applicantIds;

    private String title;
    private String description;
    private String posterUrl;
    private BigDecimal budget;
    private Integer duration;
    private List<Vehicle> vehicleTypesRequired;
    private String targetArea;

    @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE)
    private Point centreLocation;

    private Double radiusMeters;

    @Builder.Default
    private CampaignStatus status = CampaignStatus.ACTIVE;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
