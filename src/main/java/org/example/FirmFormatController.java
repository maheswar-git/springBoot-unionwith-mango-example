package org.example;

import com.citi.stg.service.FirmAggregationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Set;

@RestController
@RequestMapping("/api/firms")
public class FirmFormatController {

    @Autowired
    private FirmAggregationService aggregationService;

    @GetMapping("/{firmCode}/formats")
    public ResponseEntity<Set<String>> getFormats(@PathVariable String firmCode) {
        Set<String> formats = aggregationService.getCombinedUniqueFormats(firmCode);
        
        if (formats.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        
        return ResponseEntity.ok(formats);
    }
}