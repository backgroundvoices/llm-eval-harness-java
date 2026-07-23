package com.example.eval;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/** Loads the versioned, labeled golden set from the classpath. */
@Component
public class GoldenSet {

    private final ObjectMapper mapper;

    public GoldenSet(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public List<GoldenExample> load() throws IOException {
        try (InputStream in = new ClassPathResource("golden-set.json").getInputStream()) {
            return mapper.readValue(in, new TypeReference<List<GoldenExample>>() {
            });
        }
    }
}
