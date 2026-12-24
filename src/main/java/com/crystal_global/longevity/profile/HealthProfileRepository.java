package com.crystal_global.longevity.profile;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface HealthProfileRepository extends JpaRepository<HealthProfile, UUID> {
}
