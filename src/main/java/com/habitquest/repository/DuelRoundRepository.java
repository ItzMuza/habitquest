package com.habitquest.repository;

import com.habitquest.model.AppUser;
import com.habitquest.model.Duel;
import com.habitquest.model.DuelRound;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DuelRoundRepository extends JpaRepository<DuelRound, Long> {

    Optional<DuelRound> findByDuelAndPlayer(Duel duel, AppUser player);

    List<DuelRound> findByDuel(Duel duel);
}
