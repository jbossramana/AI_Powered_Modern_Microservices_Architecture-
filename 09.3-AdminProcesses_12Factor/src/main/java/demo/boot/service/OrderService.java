package demo.boot.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import demo.boot.data.OrderRepository;
import demo.boot.model.Order;
import jakarta.transaction.Transactional;

@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Transactional
    public void fixOrders() {

        List<Order> wrongOrders = orderRepository.findByStatus("WRONG");

        for (Order order : wrongOrders) {
            order.setStatus("CORRECTED");
            orderRepository.save(order);
        }

        System.out.println("Fixed " + wrongOrders.size() + " orders");
    }
}