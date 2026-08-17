package com.example.metricsdemo.service;

import com.example.metricsdemo.model.User;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class UserService {

    private final Map<Long, User> users = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(0);

    private final Counter userCreatedCounter;
    private final Counter userDeletedCounter;

    public UserService(MeterRegistry meterRegistry) {
        // Custom application metrics - these will show up in /actuator/prometheus
        // and can be graphed in Grafana just like the built-in JVM/HTTP metrics.
        this.userCreatedCounter = Counter.builder("app_users_created_total")
                .description("Total number of users created")
                .register(meterRegistry);

        this.userDeletedCounter = Counter.builder("app_users_deleted_total")
                .description("Total number of users deleted")
                .register(meterRegistry);

        meterRegistry.gauge("app_users_current", users, Map::size);
    }

    public Collection<User> findAll() {
        return users.values();
    }

    public User findById(Long id) {
        return users.get(id);
    }

    public User create(User user) {
        long id = idGenerator.incrementAndGet();
        user.setId(id);
        users.put(id, user);
        userCreatedCounter.increment();
        return user;
    }

    public User update(Long id, User user) {
        if (!users.containsKey(id)) {
            return null;
        }
        user.setId(id);
        users.put(id, user);
        return user;
    }

    public boolean delete(Long id) {
        User removed = users.remove(id);
        if (removed != null) {
            userDeletedCounter.increment();
            return true;
        }
        return false;
    }
}
