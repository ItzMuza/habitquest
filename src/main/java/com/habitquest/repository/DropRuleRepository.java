package com.habitquest.repository;

import com.habitquest.model.DropRule;
import com.habitquest.model.DropSource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DropRuleRepository extends JpaRepository<DropRule, Long> {

    Optional<DropRule> findBySource(DropSource source);
}
