package com.example.workout;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@SpringBootApplication
public class WorkoutServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(WorkoutServiceApplication.class, args);
    }
}

record NewWorkout(Long userId, String type, String city) {}

record Workout(Long id, Long userId, String type, String city, String advice) {}

@RestController
@RequestMapping("/workouts")
class WorkoutController {
    private final JdbcTemplate jdbc;
    private final RestClient rest = RestClient.create();
    private final String userUrl;
    private final String adviceUrl;
    private final RowMapper<Workout> mapper = (rs, i) -> new Workout(
            rs.getLong("id"), rs.getLong("user_id"), rs.getString("type"),
            rs.getString("city"), rs.getString("advice"));

    WorkoutController(JdbcTemplate jdbc,
                      @Value("${user.service.url}") String userUrl,
                      @Value("${advice.service.url}") String adviceUrl) {
        this.jdbc = jdbc;
        this.userUrl = userUrl;
        this.adviceUrl = adviceUrl;
    }

    @PostMapping
    Workout create(@RequestBody NewWorkout w) {
        // 1. Взаимодействие с user-service: проверяем, что пользователь существует
        try {
            rest.get().uri(userUrl + "/users/{id}", w.userId()).retrieve().body(Map.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "user not found");
        }

        // 2. Взаимодействие с advice-service: совет по погоде
        String advice;
        try {
            Map<?, ?> a = rest.get().uri(adviceUrl + "/advice?city={c}", w.city()).retrieve().body(Map.class);
            advice = String.valueOf(a.get("advice"));
        } catch (RuntimeException e) {
            advice = "Нет данных о погоде";
        }

        // 3. Сохраняем в PostgreSQL
        Long id = jdbc.queryForObject(
                "INSERT INTO workouts(user_id, type, city, advice) VALUES (?, ?, ?, ?) RETURNING id",
                Long.class, w.userId(), w.type(), w.city(), advice);
        return new Workout(id, w.userId(), w.type(), w.city(), advice);
    }

    @GetMapping
    List<Workout> list(@RequestParam(required = false) Long userId) {
        if (userId == null) {
            return jdbc.query("SELECT * FROM workouts ORDER BY id", mapper);
        }
        return jdbc.query("SELECT * FROM workouts WHERE user_id = ? ORDER BY id", mapper, userId);
    }
}
