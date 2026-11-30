package comp3011.assignment1.service;

import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import comp3011.assignment1.dto.SubtitleResponse;

@Service
public class SubtitleCache {
    private final ConcurrentHashMap<String, SubtitleResponse> entries =
            new ConcurrentHashMap<>();

    public SubtitleResponse get(String key) {
        return entries.get(key);
    }

    public void put(String key, SubtitleResponse response) {
        entries.put(key, response);
    }
}
