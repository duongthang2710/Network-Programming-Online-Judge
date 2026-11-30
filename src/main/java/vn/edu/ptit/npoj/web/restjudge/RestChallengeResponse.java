package vn.edu.ptit.npoj.web.restjudge;

import tools.jackson.databind.JsonNode;

public record RestChallengeResponse(String requestId, JsonNode data) {
}
