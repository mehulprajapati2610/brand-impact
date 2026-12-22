package com.brandimpact;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;
import org.springframework.web.client.RestClient;

final class YouTubeClient {
    record Channel(String id, String name, String uploadsId, Long subscribers, Long views) {}
    record Video(String id, String title, String publishedAt, Long views, Long likes, Long comments) {}
    record Report(Channel channel, List<Video> videos) {}
    private final RestClient api;
    YouTubeClient(RestClient api) { this.api = api; }

    List<Channel> channels(String token) {
        JsonNode body = api.get().uri(b -> b.path("/channels")
                .queryParam("part","snippet,contentDetails,statistics").queryParam("mine","true").build())
                .headers(h -> h.setBearerAuth(token)).retrieve().body(JsonNode.class);
        List<Channel> result = new ArrayList<>();
        for (JsonNode item : items(body)) {
            var stats = item.path("statistics");
            String id = item.path("id").asText();
            String uploads = item.path("contentDetails").path("relatedPlaylists").path("uploads").asText();
            if (!id.isBlank() && !uploads.isBlank()) result.add(new Channel(id, item.path("snippet").path("title").asText(),
                    uploads, stats.path("hiddenSubscriberCount").asBoolean() ? null : count(stats,"subscriberCount"), count(stats,"viewCount")));
        }
        return List.copyOf(result);
    }

    Report report(String token, Channel channel) {
        JsonNode listing = api.get().uri(b -> b.path("/playlistItems").queryParam("part","contentDetails")
                .queryParam("playlistId", channel.uploadsId()).queryParam("maxResults", 10).build())
                .headers(h -> h.setBearerAuth(token)).retrieve().body(JsonNode.class);
        Set<String> ids = new LinkedHashSet<>();
        for (JsonNode item : items(listing)) {
            String id = item.path("contentDetails").path("videoId").asText();
            if (!id.isBlank()) ids.add(id);
        }
        if (ids.isEmpty()) return new Report(channel, List.of());
        JsonNode batch = api.get().uri(b -> b.path("/videos").queryParam("part","snippet,statistics")
                .queryParam("id",String.join(",",ids)).build()).headers(h -> h.setBearerAuth(token))
                .retrieve().body(JsonNode.class);
        Map<String,Video> result = new HashMap<>();
        for (JsonNode item : items(batch)) {
            String id = item.path("id").asText();
            var snippet = item.path("snippet");
            // Do not accidentally show any item from a different channel.
            if (!channel.id().equals(snippet.path("channelId").asText()) || !ids.contains(id)) continue;
            var stats = item.path("statistics");
            result.put(id,new Video(id,snippet.path("title").asText(),snippet.path("publishedAt").asText(),
                    count(stats,"viewCount"),count(stats,"likeCount"),count(stats,"commentCount")));
        }
        return new Report(channel,ids.stream().map(result::get).filter(Objects::nonNull).toList());
    }

    private static JsonNode items(JsonNode body) {
        if (body == null || !body.path("items").isArray()) throw new IllegalStateException("YouTube response did not contain items");
        return body.path("items");
    }
    static Long count(JsonNode stats,String name) {
        String value=stats.path(name).asText();
        try { long n=Long.parseLong(value); return n>=0?n:null; }
        catch(NumberFormatException ignored){ return null; }
    }
}

