package com.example.football.repository;

import com.example.football.model.MatchState;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MatchStateRepository extends CrudRepository<MatchState, String> {
}
