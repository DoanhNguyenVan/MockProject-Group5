package com.boxcinema.common.repository;

import com.boxcinema.common.entity.FnbPolicyConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FnbPolicyConfigRepository extends JpaRepository<FnbPolicyConfig, Long> {

    Optional<FnbPolicyConfig> findByConfigKey(String configKey);
}
