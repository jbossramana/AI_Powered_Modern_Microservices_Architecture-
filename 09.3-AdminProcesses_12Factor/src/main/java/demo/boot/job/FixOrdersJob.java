package demo.boot.job;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import demo.boot.service.OrderService;

@Component
public class FixOrdersJob implements AdminJob {

    @Autowired
    private OrderService orderService;

    @Override
    public String getName() {
        return "fix-orders";
    }

    @Override
    public void run() {
        orderService.fixOrders();
    }
}