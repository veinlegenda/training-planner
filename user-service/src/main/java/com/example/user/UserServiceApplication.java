package com.example.user;

import java.util.List;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@SpringBootApplication
public class UserServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}

record User(Long id, String name, String email) {}

record NewUser(String name, String email) {}

@RestController
@RequestMapping("/users")
class UserController {
    private final JdbcTemplate jdbc;
    private final RowMapper<User> mapper = (rs, i) ->
            new User(rs.getLong("id"), rs.getString("name"), rs.getString("email"));

    UserController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostMapping
    User create(@RequestBody NewUser u) {
        Long id = jdbc.queryForObject(
                "INSERT INTO users(name, email) VALUES (?, ?) RETURNING id",
                Long.class, u.name(), u.email());
        return new User(id, u.name(), u.email());
    }

    @GetMapping
    List<User> all() {
        return jdbc.query("SELECT id, name, email FROM users ORDER BY id", mapper);
    }

    @GetMapping("/{id}")
    User one(@PathVariable Long id) {
        List<User> found = jdbc.query("SELECT id, name, email FROM users WHERE id = ?", mapper, id);
        if (found.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "user not found");
        }
        return found.get(0);
    }
}
