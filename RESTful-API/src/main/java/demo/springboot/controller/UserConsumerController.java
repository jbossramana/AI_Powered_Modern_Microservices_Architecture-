package demo.springboot.controller;


import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import demo.springboot.consumer.UserConsumer;
import demo.springboot.model.User;

@RestController
@RequestMapping("/consumer/user")
public class UserConsumerController {

    @Autowired
    private UserConsumer userConsumer;

    // ------------------- Get All Users -------------------
    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userConsumer.getAllUsers());
    }

    // ------------------- Get User By ID -------------------
    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(userConsumer.getUserById(id));
    }

    // ------------------- Create User -------------------
    @PostMapping
    public ResponseEntity<String> createUser(@RequestBody User user) {
        String response = userConsumer.createUser(user);
        return ResponseEntity.ok(response);
    }

    // ------------------- Update User -------------------
    @PutMapping("/{id}")
    public ResponseEntity<String> updateUser(@PathVariable Long id, @RequestBody User user) {
        userConsumer.updateUser(id, user);
        return ResponseEntity.ok("User updated successfully");
    }

    // ------------------- Delete User -------------------
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteUser(@PathVariable Long id) {
        userConsumer.deleteUser(id);
        return ResponseEntity.ok("User deleted successfully");
    }
}
