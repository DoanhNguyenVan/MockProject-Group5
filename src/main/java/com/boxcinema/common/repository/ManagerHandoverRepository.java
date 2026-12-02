package com.boxcinema.common.repository;

import com.boxcinema.common.entity.ManagerHandover;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ManagerHandoverRepository extends JpaRepository<ManagerHandover, Long> {

    List<ManagerHandover> findAllByOrderByEffectiveAtDescIdDesc();

    List<ManagerHandover> findByCinemaIdOrderByEffectiveAtDescIdDesc(Long cinemaId);

    List<ManagerHandover> findByOutgoingManagerIdOrIncomingManagerIdOrderByEffectiveAtDescIdDesc(Long outgoingManagerId, Long incomingManagerId);
}
