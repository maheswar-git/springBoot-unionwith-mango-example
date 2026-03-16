package org.example;

import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Set;

@Service
public class FirmAggregationService {

    @Autowired
    private MongoTemplate mongoTemplate;

    public Set<String> getCombinedUniqueFormats(String firmCode) {
        
        // Define the sub-pipeline for the dispatcherMapping collection
        // We match by clientName and grab the fileFormat from the formatDetails array
        String unionPipeline = "[ " +
                "{ $match: { 'clientName': '" + firmCode + "' } }," +
                "{ $project: { 'combined': '$formatDetails.fileFormat' } }" +
                "]";

        Aggregation aggregation = Aggregation.newAggregation(
            // 1. Start with RefFirm
            Aggregation.match(Criteria.where("firmCode").is(firmCode)),
            
            // 2. Flatten RefFirm: inboundConfigs -> configurations -> fileType
            // Using a project with $reduce or simply double unwind
            Aggregation.project()
                .and("inboundConfigs.configurations.fileType").as("combined"),
            
            // 3. Union with dispatcherMapping
            AggregationOperation.unionWith("dispatcherMapping", unionPipeline),
            
            // 4. Unwind 'combined' (it might be an array of arrays or just an array)
            Aggregation.unwind("combined", true), // first level
            Aggregation.unwind("combined", true), // second level for nested configs
            
            // 5. Filter out nulls/blanks
            Aggregation.match(Criteria.where("combined").exists(true).ne(null).ne("")),
            
            // 6. Group into a unique set
            Aggregation.group().addToSet("combined").as("uniqueFormats"),
            
            Aggregation.project("uniqueFormats").andExclude("_id")
        );

        List<Document> result = mongoTemplate.aggregate(aggregation, "RefFirm", Document.class).getMappedResults();

        if (result.isEmpty()) return Set.of();
        
        return (Set<String>) result.get(0).get("uniqueFormats");
    }
}