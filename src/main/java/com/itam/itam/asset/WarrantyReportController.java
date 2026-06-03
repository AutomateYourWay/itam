package com.itam.itam.asset;

import com.itam.itam.asset.dto.WarrantyReportItem;
import com.itam.itam.common.response.ApiResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** REST API for warranty lifecycle reporting. */
@RestController
@RequestMapping("/v1/reports/warranties")
public class WarrantyReportController {

    private final AssetRepository assetRepository;
    private final Clock clock;

    public WarrantyReportController(AssetRepository assetRepository, Clock clock) {
        this.assetRepository = assetRepository;
        this.clock = clock;
    }

    @GetMapping
    public ApiResponse<List<WarrantyReportItem>> list(
            @RequestParam(required = false) WarrantyStatus status,
            @RequestParam(required = false) Long daysRemaining,
            @RequestParam(required = false) UUID vendor
    ) {
        LocalDate today = LocalDate.now(clock);
        return ApiResponse.success(
                assetRepository.findAllByOrderByNameAsc().stream()
                        .map(asset -> WarrantyReportItem.from(asset, today))
                        .filter(item -> status == null || item.warrantyStatus() == status)
                        .filter(item -> vendor == null || vendor.equals(item.vendorId()))
                        .filter(
                                item -> daysRemaining == null || item.daysRemaining() != null
                                        && item.daysRemaining() <= daysRemaining
                        ).toList()
        );
    }
}
