package com.example.advice;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@SpringBootApplication
public class AdviceServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AdviceServiceApplication.class, args);
    }
}

@RestController
class AdviceController {
    private final RestClient rest = RestClient.create();

    // Внешнее API Open-Meteo (бесплатное, без ключа): геокодинг + текущая погода
    @SuppressWarnings("unchecked")
    @GetMapping("/advice")
    Map<String, Object> advice(@RequestParam String city) {
        Map<String, Object> geo = rest.get()
                .uri("https://geocoding-api.open-meteo.com/v1/search?name={c}&count=1&language=ru", city)
                .retrieve().body(Map.class);
        List<Map<String, Object>> results = geo == null ? null : (List<Map<String, Object>>) geo.get("results");
        if (results == null || results.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "city not found");
        }
        Number lat = (Number) results.get(0).get("latitude");
        Number lon = (Number) results.get(0).get("longitude");

        Map<String, Object> weather = rest.get()
                .uri("https://api.open-meteo.com/v1/forecast?latitude={la}&longitude={lo}"
                        + "&current=temperature_2m,precipitation,wind_speed_10m", lat, lon)
                .retrieve().body(Map.class);
        Map<String, Object> current = (Map<String, Object>) weather.get("current");
        double temp = ((Number) current.get("temperature_2m")).doubleValue();
        double rain = ((Number) current.get("precipitation")).doubleValue();
        double wind = ((Number) current.get("wind_speed_10m")).doubleValue();

        boolean bad = temp < -15 || temp > 32 || rain > 0.2 || wind > 30;
        String text = bad
                ? "Погода неподходящая, лучше потренироваться в зале"
                : "Погода хорошая, можно тренироваться на улице";

        Map<String, Object> answer = new LinkedHashMap<>();
        answer.put("city", city);
        answer.put("temperature", temp);
        answer.put("precipitation", rain);
        answer.put("wind", wind);
        answer.put("advice", text);
        return answer;
    }
}
