package com.driveeasy.crfms.vehicle;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PricingService {

    private final PricingRuleConfigRepository repository;

    public PricingRuleConfig getConfig() {
        return repository.findAll().stream().findFirst().orElseGet(() -> repository.save(new PricingRuleConfig()));
    }

    public PricingRuleConfig save(PricingRuleConfig config) {
        return repository.save(config);
    }
}
