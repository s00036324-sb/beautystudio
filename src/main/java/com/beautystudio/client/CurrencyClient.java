package com.beautystudio.client;

import com.beautystudio.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/** 3rd party API #2: Frankfurter (ECB exchange rates) to show service prices in other currencies. */
@Component
@Slf4j
public class CurrencyClient {
    public record Rate(BigDecimal rate, LocalDate date) {}

    private final RestClient client;

    public CurrencyClient(@Value("${app.currency.base-url}") String baseUrl) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(3000);
        f.setReadTimeout(5000);
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(f).build();
    }

    public Optional<Rate> rate(String base, String target) {
        try {
            JsonNode root = client.get().uri(u -> u.path("/v1/latest")
                    .queryParam("base", base).queryParam("symbols", target).build())
                    .retrieve().body(JsonNode.class);
            if (root == null) return Optional.empty();
            JsonNode r = root.path("rates").path(target);
            if (r.isMissingNode() || !r.isNumber()) return Optional.empty();
            return Optional.of(new Rate(r.decimalValue(), LocalDate.parse(root.path("date").asText())));
        } catch (HttpClientErrorException e) {
            throw ApiException.badRequest("Currency not supported: " + target);
        } catch (Exception e) {
            log.warn("Currency API failed: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
