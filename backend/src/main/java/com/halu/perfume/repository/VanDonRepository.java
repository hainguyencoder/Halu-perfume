package com.halu.perfume.repository;

import com.halu.perfume.model.entity.VanDon;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VanDonRepository extends JpaRepository<VanDon, Long> {

    Optional<VanDon> findByMaVanDon(String maVanDon);
}
