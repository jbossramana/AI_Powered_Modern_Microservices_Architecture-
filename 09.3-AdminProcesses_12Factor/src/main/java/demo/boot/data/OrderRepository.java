package demo.boot.data;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import demo.boot.model.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByStatus(String status);
}