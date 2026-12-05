package com.campaignorbit.campaign;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChannelRepository extends JpaRepository<Channel, UUID> {
    List<Channel> findByRetiredFalseOrderByName();
    boolean existsByNameIgnoreCase(String name);
}
