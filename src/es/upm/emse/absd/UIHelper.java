package es.upm.emse.absd;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.java.Log;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.util.List;

@Log
public class UIHelper {

    private static final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .build();
    private static final ObjectMapper mapper = new ObjectMapper();

    public static String sendPostRequest(String url, String jsonBody) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:3000" + url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            return response.body();
        } catch (java.net.ConnectException ce) {
            log.warning("Game Interface server not reachable at " + url);
            return null;
        } catch (IOException | InterruptedException e) {
            System.err.println("Failed to send POST request to " + url);
            e.printStackTrace();
            return null;
        }
    }

    public static void startGame(String mapFilePath, List<Integer> players) {
        ObjectNode mapNode = null;
        try {
            mapNode = (ObjectNode) mapper.readTree(new File(mapFilePath));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        ObjectNode requestBody = mapper.createObjectNode();
        ArrayNode playersArray = requestBody.putArray("players");

        for (Integer player : players) {
            playersArray.add(player);
        }

        requestBody.set("map", mapNode);

        String json = null;
        try {
            json = mapper.writeValueAsString(requestBody);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
        String response = sendPostRequest("/api/start", json);
    }

    public static void endGame(){
        sendPostRequest("/api/end", "");
    }

    public static void notifyUnitCreated(int tribeId, int unitId, int x, int y) {
        ObjectNode unitNode = mapper.createObjectNode();
        unitNode.put("player_id", tribeId);
        unitNode.put("agent_id", unitId);

        ObjectNode tileNode = mapper.createObjectNode();
        tileNode.put("x", x);
        tileNode.put("y", y);

        unitNode.set("tile", tileNode);

        try {
            String json = mapper.writeValueAsString(unitNode);
            sendPostRequest("/api/agent/create", json);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    public static void moveUnit(int unitId, int x, int y) {
        ObjectNode moveNode = mapper.createObjectNode();
        moveNode.put("agent_id", unitId);
        ObjectNode tileNode = mapper.createObjectNode();
        tileNode.put("x", x);
        tileNode.put("y", y);
        moveNode.set("tile", tileNode);

        try {
            String json = mapper.writeValueAsString(moveNode);
            sendPostRequest("/api/agent/move", json);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    public static void notifyTileEmpty(int x, int y) {
        ObjectNode tileNode = mapper.createObjectNode();
        tileNode.put("x", x);
        tileNode.put("y", y);
        tileNode.put("resource", ""); // Empty or null string to represent depletion

        try {
            String json = mapper.writeValueAsString(tileNode);
            sendPostRequest("/api/tile/deplete", json);  // This assumes the endpoint is /api/tile/update
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    public static void notifyResourceGain(int playerId, int agentId, String resource, int amount) {
        ObjectNode gainNode = mapper.createObjectNode();
        gainNode.put("player_id", playerId);
        gainNode.put("agent_id", agentId);
        gainNode.put("resource", resource);
        gainNode.put("amount", amount);

        try {
            String json = mapper.writeValueAsString(gainNode);
            sendPostRequest("/api/resource/gain", json);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    public static void notifyResourceLoss(int playerId, int agentId, String resource, int amount) {
        ObjectNode gainNode = mapper.createObjectNode();
        gainNode.put("player_id", playerId);
        gainNode.put("agent_id", agentId);
        gainNode.put("resource", resource);
        gainNode.put("amount", amount);

        try {
            String json = mapper.writeValueAsString(gainNode);
            sendPostRequest("/api/resource/lose", json);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }

    public static void notifyBuildingCreated(int agentId, String type) {
        ObjectNode buildingNode = mapper.createObjectNode();
        buildingNode.put("agent_id", agentId);
        buildingNode.put("type", type);

        try {
            String json = mapper.writeValueAsString(buildingNode);
            sendPostRequest("/api/building/create", json);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }



}