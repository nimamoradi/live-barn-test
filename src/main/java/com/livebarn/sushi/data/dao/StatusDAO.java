package com.livebarn.sushi.data.dao;

import com.livebarn.sushi.data.model.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StatusDAO extends JpaRepository<Status, Integer> {
}