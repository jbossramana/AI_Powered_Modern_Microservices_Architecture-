package demo.springboot.consumer;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import demo.springboot.model.User;

@Component
public class UserConsumer {

    private static final String BASE_URL = "http://localhost:8080/user";

    @Autowired
    private RestTemplate restTemplate;

    // ------------------- Get All Users -------------------

    public List<User> getAllUsers() {
        ResponseEntity<User[]> response =
                restTemplate.getForEntity(BASE_URL, User[].class);

        return Arrays.asList(response.getBody());
    }

    // ------------------- Get User By ID -------------------

    public User getUserById(Long id) {
        return restTemplate.getForObject(BASE_URL + "/" + id, User.class);
    }

    // ------------------- Create User -------------------

    public String createUser(User user) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<User> request = new HttpEntity<>(user, headers);

        ResponseEntity<String> response =
                restTemplate.postForEntity(BASE_URL, request, String.class);

        return "Status: " + response.getStatusCode();
    }

    // ------------------- Update User -------------------

    public void updateUser(Long id, User user) {
        restTemplate.put(BASE_URL + "/" + id, user);
    }

    // ------------------- Delete User -------------------

    public void deleteUser(Long id) {
        restTemplate.delete(BASE_URL + "/" + id);
    }
}
