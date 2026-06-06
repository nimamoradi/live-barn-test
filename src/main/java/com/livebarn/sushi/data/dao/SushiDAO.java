package com.livebarn.sushi.data.dao;

import com.livebarn.sushi.data.model.Sushi;
import org.springframework.data.repository.CrudRepository;

public interface SushiDAO extends CrudRepository<Sushi, Integer> {
    Sushi findByName(String name);
}
