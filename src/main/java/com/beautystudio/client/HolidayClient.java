package com.beautystudio.client;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** 3rd party API #1: Nager.Date public holidays. The studio is closed on public holidays. */
@Component
@Slf4j
public class HolidayClient {
    private final RestClient client;
    private final String countryCode;
    private final Map<Integer, Map<LocalDate, String>> cache = new ConcurrentHashMap<>();

    public HolidayClient(@Value("${app.holidays.base-url}") String baseUrl,
                         @Value("${app.studio.country-code}") String countryCode) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(3000);
        f.setReadTimeout(5000);
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(f).build();
        this.countryCode = countryCode;
    }

    /** Name of the public holiday on that date, or empty (also empty if the API is unreachable: fail-open). */
    public Optional<String> holidayName(LocalDate date) {
        Map<LocalDate, String> year = cache.get(date.getYear());
        if (year == null) {
            year = fetch(date.getYear());
            if (year == null) return Optional.empty();
            cache.put(date.getYear(), year);
        }
        return Optional.ofNullable(year.get(date));
    }

    private Map<LocalDate, String> fetch(int year) {
        try {
            JsonNode arr = client.get().uri("/api/v3/PublicHolidays/{year}/{cc}", year, countryCode)
                    .retrieve().body(JsonNode.class);
            if (arr == null || !arr.isArray()) return null;
            Map<LocalDate, String> map = new HashMap<>();
            for (JsonNode n : arr) {
                boolean global = n.path("global").asBoolean(true);
                boolean isPublic = !n.has("types");
                for (JsonNode t : n.path("types")) if ("Public".equals(t.asText())) isPublic = true;
                if (global && isPublic) {
                    map.put(LocalDate.parse(n.path("date").asText()),
                            n.path("name").asText(n.path("localName").asText("Public holiday")));
                }
            }
            return map;
        } catch (Exception e) {
            log.warn("Holiday API failed for {}/{}: {}", year, countryCode, e.getMessage());
            return null;
        }
    }
}
