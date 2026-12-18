package io.joshuasalcedo.wikijs.cli;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Leads another hostname through the Cloudflare tunnel that a wiki is already behind. */
final class Cloudflare implements AutoCloseable {

    static final String API = "https://api.cloudflare.com/client/v4";
    static final String TOKEN_PAGE = "https://dash.cloudflare.com/profile/api-tokens";
    static final String PERMISSIONS = "Account > Cloudflare Tunnel > Edit, Zone > DNS > Edit, Zone > Zone > Read";

    private static final JsonMapper JSON = new JsonMapper();

    /** What has to be done. Nothing is changed before {@link #apply}. */
    record Plan(String hostname, String zone, String account, String tunnel, JsonNode rule, boolean addsRule,
                boolean addsRecord, boolean inFile) {

        List<String> steps() {
            List<String> steps = new ArrayList<>();
            if (addsRule) {
                steps.add("Cloudflare tunnel: lead " + hostname + " to " + rule.path("service").asString());
            }
            if (addsRecord) {
                steps.add("Cloudflare DNS: add the record " + hostname + " for that tunnel");
            }
            return steps;
        }
    }

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String api;
    private final String token;

    Cloudflare(String api, String token) {
        this.api = api;
        this.token = token;
    }

    /** @param wiki hostname of the wiki that is behind the tunnel */
    Plan plan(String hostname, String wiki) throws IOException, InterruptedException {
        JsonNode zone = zone(hostname);
        if (zone == null) {
            throw new CliException("This Cloudflare token sees no domain for " + hostname
                    + ". Give it access to that domain, with: " + PERMISSIONS);
        }
        String account = zone.at("/account/id").asString();
        String tunnel = null;
        JsonNode rule = null;
        JsonNode existing = null;
        for (JsonNode candidate : get("/accounts/" + account + "/cfd_tunnel?is_deleted=false&per_page=100")) {
            JsonNode rules = configuration(account, candidate.path("id").asString()).path("ingress");
            rule = rule(rules, wiki);
            if (rule != null) {
                tunnel = candidate.path("id").asString();
                existing = exact(rules, hostname);
                break;
            }
        }
        boolean inFile = tunnel == null;
        if (inFile) {
            tunnel = tunnelOfRecord(wiki);
            if (tunnel == null) {
                throw new CliException("No Cloudflare tunnel in the account of " + zone.path("name").asString()
                        + " leads to " + wiki + ", so " + hostname + " cannot use it");
            }
        }
        if (existing != null && !existing.path("service").equals(rule.path("service"))) {
            throw new CliException("The tunnel already leads " + hostname + " to "
                    + existing.path("service").asString() + ", so nothing was changed");
        }
        String target = tunnel + ".cfargotunnel.com";
        boolean addsRecord = true;
        for (JsonNode record : records(zone, hostname)) {
            if (List.of("A", "AAAA", "CNAME").contains(record.path("type").asString())) {
                if (!target.equalsIgnoreCase(record.path("content").asString())) {
                    throw new CliException(hostname + " already has a DNS record, " + record.path("type").asString()
                            + " " + record.path("content").asString() + ", so nothing was changed");
                }
                addsRecord = false;
            }
        }
        return new Plan(hostname, zone.path("id").asString(), account, tunnel, rule, !inFile && existing == null,
                addsRecord, inFile);
    }

    void apply(Plan plan) throws IOException, InterruptedException {
        if (plan.addsRule()) {
            // Read again, because the whole configuration is replaced.
            String path = "/accounts/" + plan.account() + "/cfd_tunnel/" + plan.tunnel() + "/configurations";
            if (!(configuration(plan.account(), plan.tunnel()) instanceof ObjectNode configuration)
                    || !(configuration.get("ingress") instanceof ArrayNode rules)) {
                throw new CliException("The configuration of the tunnel has changed meanwhile. Try again");
            }
            if (exact(rules, plan.hostname()) == null) {
                ObjectNode added = ((ObjectNode) plan.rule()).deepCopy();
                added.remove("id");
                added.put("hostname", plan.hostname());
                rules.insert(0, added); // The first that fits counts, and this one fits nothing else.
                ObjectNode body = JSON.createObjectNode();
                body.set("config", configuration);
                send("PUT", path, body);
            }
        }
        if (plan.addsRecord()) {
            send("POST", "/zones/" + plan.zone() + "/dns_records", JSON.createObjectNode().put("type", "CNAME")
                    .put("name", plan.hostname()).put("content", plan.tunnel() + ".cfargotunnel.com")
                    .put("proxied", true).put("comment", "Wiki.js site, added by wikijs site init"));
        }
    }

    private static JsonNode exact(JsonNode rules, String hostname) {
        for (JsonNode rule : rules) {
            if (hostname.equalsIgnoreCase(rule.path("hostname").asString("")) && rule.path("path").asString("")
                    .isEmpty()) {
                return rule;
            }
        }
        return null;
    }

    /** The one for the wiki, also if it is for all names of a domain. */
    private static JsonNode rule(JsonNode rules, String hostname) {
        JsonNode exact = exact(rules, hostname);
        return exact != null ? exact : exact(rules, "*" + hostname.substring(Math.max(hostname.indexOf('.'), 0)));
    }

    private JsonNode configuration(String account, String tunnel) throws IOException, InterruptedException {
        return get("/accounts/" + account + "/cfd_tunnel/" + tunnel + "/configurations").path("config");
    }

    private String tunnelOfRecord(String hostname) throws IOException, InterruptedException {
        JsonNode zone = zone(hostname);
        if (zone != null) {
            for (JsonNode record : records(zone, hostname)) {
                String content = record.path("content").asString("");
                if (content.endsWith(".cfargotunnel.com")) {
                    return content.substring(0, content.indexOf('.'));
                }
            }
        }
        return null;
    }

    private JsonNode records(JsonNode zone, String hostname) throws IOException, InterruptedException {
        return get("/zones/" + zone.path("id").asString() + "/dns_records?name=" + encode(hostname));
    }

    /** The domain of a hostname, or null. */
    private JsonNode zone(String hostname) throws IOException, InterruptedException {
        for (String name = hostname; name.contains("."); name = name.substring(name.indexOf('.') + 1)) {
            for (JsonNode zone : get("/zones?name=" + encode(name))) {
                if (name.equalsIgnoreCase(zone.path("name").asString())) {
                    return zone;
                }
            }
        }
        return null;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private JsonNode get(String path) throws IOException, InterruptedException {
        return send("GET", path, null);
    }

    private JsonNode send(String method, String path, JsonNode body) throws IOException, InterruptedException {
        HttpResponse<String> response;
        try {
            response = client.send(HttpRequest.newBuilder(URI.create(api + path)).timeout(Duration.ofSeconds(30))
                    .header("Authorization", "Bearer " + token).header("Content-Type", "application/json")
                    .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build(),
                    HttpResponse.BodyHandlers.ofString());
        } catch (IllegalArgumentException e) { // Without its text, which has the token in it.
            throw new CliException("This is not a Cloudflare token");
        }
        JsonNode answer;
        try {
            answer = JSON.readTree(response.body());
        } catch (JacksonException e) {
            answer = JSON.createObjectNode();
        }
        if (response.statusCode() / 100 != 2 || !answer.path("success").asBoolean(false)) {
            throw new CliException("Cloudflare refused " + method + " " + path.replaceAll("\\?.*", "") + ": "
                    + answer.at("/errors/0/message").asString("HTTP " + response.statusCode())
                    + "\nThe token needs: " + PERMISSIONS);
        }
        return answer.path("result");
    }

    @Override
    public void close() {
        client.close();
    }
}
