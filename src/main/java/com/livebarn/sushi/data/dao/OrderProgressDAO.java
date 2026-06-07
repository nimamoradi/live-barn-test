package com.livebarn.sushi.data.dao;

import com.livebarn.sushi.data.model.OrderProgress;
import org.springframework.data.repository.CrudRepository;

public interface OrderProgressDAO extends CrudRepository<OrderProgress, Integer> {
}
