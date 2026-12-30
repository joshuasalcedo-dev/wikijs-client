package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.GroupsApi;
import io.joshuasalcedo.wikijs.api.UsersApi;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.GroupCore;
import io.joshuasalcedo.wikijs.api.model.GroupRule;
import io.joshuasalcedo.wikijs.api.model.User;
import io.joshuasalcedo.wikijs.api.model.UserCore;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsForbiddenException;
import io.joshuasalcedo.wikijs.client.WikiJsUnauthorizedException;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.stream.Collectors;

/**
 * Gives an AI tool an account of its own on the wiki, so that comments and pages have its name and not the user's.
 * Only its token is kept. The password is random, and used once: Wiki.js creates a token only for someone signed in.
 */
final class AiAccount {

    /** What the account may do. */
    enum Rights {
        /** The groups of the user. */
        SAME,
        /** Read, comment and write pages. */
        WRITE
    }

    static final String GROUP = "AI assistants";
    private static final JsonMapper JSON = new JsonMapper();
    /** The rights of the account decide. These only leave out its own profile. */
    private static final List<String> SCOPES = List.of("mcp:write", "pages:write", "comments:write", "assets:write",
            "glossary:write", "navigation:write", "approvals:write", "profile:read");

    private final WikiJsApi api;
    private final String host;
    private final AuthCommand.Prompt prompt;
    private final PrintStream out;

    /** @param client with the API key */
    AiAccount(WikiJsClient client, String host, AuthCommand.Prompt prompt, PrintStream out) {
        this.api = new WikiJsApi(client);
        this.host = host;
        this.prompt = prompt;
        this.out = out;
    }

    /** Whether the wiki still accepts the token. */
    static boolean works(String host, String token) throws IOException {
        try (WikiJsClient client = WikiJsClient.create(new ClientConfiguration(host, token))) {
            new WikiJsApi(client).users().getUsersWhoami(null).join();
            return true;
        } catch (CompletionException e) {
            if (e.getCause() instanceof WikiJsForbiddenException) {
                return true; // Only not for this.
            }
            if (e.getCause() instanceof WikiJsUnauthorizedException) {
                return false;
            }
            throw e;
        }
    }

    /** Result of creating or reusing a dedicated AI assistant account. */
    record ProvisionedAccount(UUID userId, String email, String token, boolean avatarUploaded) {
    }

    /**
     * Provisions an account with a custom display name, {@code @handle}, and optional avatar file.
     * Existing accounts matching {@code handle@} are reused cleanly.
     */
    ProvisionedAccount provision(String handle, String displayName, AiTool builtInTool, Path customAvatar,
                                 UUID owner, Rights rights) throws IOException, InterruptedException {
        String normalizedHandle = normalizeHandle(handle);
        String name = displayName == null || displayName.isBlank() ? normalizedHandle : displayName.strip();
        UUID site = api.sites().getSitesBySiteIdorHostname("current", null, null).join().id();
        UUID strategy = strategyByKey(site, normalizedHandle);
        String password = password();

        User existing = findByHandlePrefix(normalizedHandle, owner);
        UUID userId;
        String email;
        if (existing != null) {
            userId = existing.id();
            email = existing.email();
            replacePassword(existing, password);
        } else {
            email = normalizedHandle + "@" + domain();
            List<UUID> groups = groupsFor(normalizedHandle, owner, rights);
            userId = api.users().postUsers(UsersApi.PostUsersRequest.builder()
                    .name(name).email(email).password(password).groups(groups).build(), null).join().id();
        }

        boolean[] avatarUploaded = new boolean[1];
        String token = signedIn(site, strategy, email, password, (client, cookie) -> {
            updateProfile(client, cookie, name, normalizedHandle);
            avatarUploaded[0] = uploadAvatar(client, cookie, normalizedHandle, builtInTool, customAvatar);
            return createToken(client, cookie, email);
        });
        out.println("@" + normalizedHandle + ": " + (existing != null ? "updated account " : "created account ")
                + "\"" + name + "\" <" + email + ">");
        return new ProvisionedAccount(userId, email, token, avatarUploaded[0]);
    }

    static String normalizeHandle(String raw) {
        String cleaned = raw == null ? "" : raw.strip().replaceAll("^@+", "").toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9._-]+", "-").replaceAll("^[-._]+|[-._]+$", "");
        if (cleaned.isEmpty()) {
            throw new CliException("Handle cannot be empty. Use letters, numbers, dashes or underscores.");
        }
        return cleaned;
    }

    private UUID strategyByKey(UUID site, String label) {
        return api.authentication().getAuthStrategies(site, null, null).join().stream()
                .filter(item -> item.activeStrategy() != null && item.activeStrategy().strategy() != null
                        && "local".equals(item.activeStrategy().strategy().key()))
                .findFirst().orElseThrow(() -> new CliException("This wiki has no sign-in with a password, which an"
                        + " account for " + label + " needs")).id();
    }

    private User findByHandlePrefix(String handle, UUID owner) {
        List<UserCore> found = api.users().getUsers(UsersApi.GetUsersOptions.builder().filter(handle + "@").limit(50L)
                .build(), null).join().users();
        for (UserCore user : found == null ? List.<UserCore>of() : found) {
            if (user.email() == null || !user.email().toLowerCase(Locale.ROOT).startsWith(handle + "@")
                    || user.id().equals(owner) || Boolean.TRUE.equals(user.isSystem())) {
                continue;
            }
            return api.users().getUsersByUserId(user.id(), null).join();
        }
        return null;
    }

    private List<UUID> groupsFor(String label, UUID owner, Rights rights) {
        User user = api.users().getUsersByUserId(owner, null).join();
        Rights effective = rights != null ? rights : Rights.WRITE;
        return effective == Rights.WRITE ? List.of(writers())
                : user.groups() == null ? List.of() : user.groups().stream().map(User.GroupsItem::id).toList();
    }

    private void updateProfile(HttpClient client, String cookie, String name, String handle) {
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("name", name);
            body.put("handle", handle);
            HttpResponse<String> response = client.send(HttpRequest.newBuilder(
                            URI.create(host + "/_api/users/profile")).timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json").header("Cookie", cookie)
                    .PUT(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build(),
                    HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                out.println("@" + handle + ": could not update profile handle: "
                        + read(response).path("message").asString("HTTP " + response.statusCode()));
            }
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            out.println("@" + handle + ": could not update profile handle (" + e.getMessage() + ")");
        }
    }

    private boolean uploadAvatar(HttpClient client, String cookie, String handle, AiTool builtInTool, Path customAvatar)
            throws IOException, InterruptedException {
        byte[] bytes = null;
        String contentType = "image/png";
        if (customAvatar != null) {
            if (!Files.isRegularFile(customAvatar)) {
                throw new CliException("Avatar file not found: " + customAvatar);
            }
            bytes = Files.readAllBytes(customAvatar);
            String lower = customAvatar.getFileName().toString().toLowerCase(Locale.ROOT);
            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                contentType = "image/jpeg";
            } else if (lower.endsWith(".webp")) {
                contentType = "image/webp";
            }
        } else if (builtInTool != null) {
            try (InputStream in = AiAccount.class.getResourceAsStream("avatars/" + builtInTool + ".png")) {
                if (in != null) {
                    bytes = in.readAllBytes();
                }
            }
        }
        if (bytes == null || bytes.length == 0) {
            return false;
        }
        HttpResponse<String> response = client.send(HttpRequest.newBuilder(
                        URI.create(host + "/_api/users/profile/avatar")).timeout(Duration.ofSeconds(30))
                .header("Content-Type", contentType).header("Cookie", cookie)
                .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes)).build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 300) {
            out.println("@" + handle + ": avatar uploaded"
                    + (customAvatar != null ? " (" + customAvatar.getFileName() + ")" : " (built-in logo)"));
            return true;
        }
        out.println("@" + handle + ": avatar skipped (wiki returned "
                + read(response).path("message").asString("HTTP " + response.statusCode()) + ")");
        return false;
    }

    /**
     * @param owner  ID of the user, whose own account is never taken
     * @param rights asked for if null
     * @return the token of the account
     */
    String token(AiTool tool, UUID owner, Rights rights) throws IOException, InterruptedException {
        UUID site = api.sites().getSitesBySiteIdorHostname("current", null, null).join().id();
        // First, so that no account is left behind if this cannot work.
        UUID strategy = strategy(site, tool);
        String password = password();

        User existing = existing(tool, owner);
        String email = existing != null ? existing.email() : tool + "@" + domain();
        if (existing != null) {
            replacePassword(existing, password);
        } else {
            List<UUID> groups = groups(tool, owner, rights);
            api.users().postUsers(UsersApi.PostUsersRequest.builder().name(tool.title() + " (AI)").email(email)
                    .password(password).groups(groups).build(), null).join();
        }
        String token = signedIn(site, strategy, email, password, (client, cookie) -> {
            if (existing == null || !Boolean.TRUE.equals(existing.hasAvatar())) {
                upload(client, cookie, tool);
            }
            return createToken(client, cookie, email);
        });
        out.println(tool + ": " + (existing != null ? "uses the account " : "created the account ") + email);
        return token;
    }

    /** Offers the logo of the tool to an account that has no picture. Its token may not change its own profile. */
    void offerPicture(AiTool tool, String token) throws IOException, InterruptedException {
        UUID id;
        try (WikiJsClient client = WikiJsClient.create(new ClientConfiguration(host, token))) {
            id = UUID.fromString(new WikiJsApi(client).users().getUsersWhoami(null).join().path("id").asString());
        }
        User account = api.users().getUsersByUserId(id, null).join();
        if (Boolean.TRUE.equals(account.hasAvatar())) {
            return;
        }
        String answer = prompt.line("The account \"" + account.name() + "\" (" + account.email()
                + ") has no picture. Add the logo of " + tool.title()
                + "? Its password is replaced for that, and its tokens stay. [y/N]: ");
        if (answer == null || !answer.strip().matches("(?i)y(es)?")) {
            return;
        }
        UUID site = api.sites().getSitesBySiteIdorHostname("current", null, null).join().id();
        UUID strategy = strategy(site, tool);
        String password = password();
        replacePassword(account, password);
        signedIn(site, strategy, account.email(), password, (client, cookie) -> {
            upload(client, cookie, tool);
            return null;
        });
    }

    private UUID strategy(UUID site, AiTool tool) {
        return api.authentication().getAuthStrategies(site, null, null).join().stream()
                .filter(item -> item.activeStrategy() != null && item.activeStrategy().strategy() != null
                        && "local".equals(item.activeStrategy().strategy().key()))
                .findFirst().orElseThrow(() -> new CliException("This wiki has no sign-in with a password, which an"
                        + " account for " + tool + " needs")).id();
    }

    private static String password() {
        byte[] random = new byte[32];
        new SecureRandom().nextBytes(random);
        return "Ai1-" + Base64.getUrlEncoder().withoutPadding().encodeToString(random);
    }

    private void replacePassword(User account, String password) {
        api.users().putUsersPassword(account.id(), UsersApi.PutUsersPasswordRequest.builder()
                .newPassword(password).mustChangePassword(false).build(), null).join();
    }

    private User existing(AiTool tool, UUID owner) {
        List<UserCore> found = api.users().getUsers(UsersApi.GetUsersOptions.builder().filter(tool + "@").limit(50L)
                .build(), null).join().users();
        for (UserCore user : found == null ? List.<UserCore>of() : found) {
            if (user.email() == null || !user.email().toLowerCase().startsWith(tool + "@")
                    || user.id().equals(owner) || Boolean.TRUE.equals(user.isSystem())) {
                continue;
            }
            User account = api.users().getUsersByUserId(user.id(), null).join();
            out.println("The wiki already has the account \"" + account.name() + "\" (" + account.email()
                    + "), in these groups: " + names(account));
            String answer = prompt.line("Use it for " + tool
                    + "? It keeps its groups, but its password is replaced. [y/N]: ");
            if (answer != null && answer.strip().matches("(?i)y(es)?")) {
                return account;
            }
        }
        return null;
    }

    private static String names(User account) {
        return account.groups() == null || account.groups().isEmpty() ? "none"
                : account.groups().stream().map(User.GroupsItem::name).collect(Collectors.joining(", "));
    }

    private List<UUID> groups(AiTool tool, UUID owner, Rights rights) {
        User user = api.users().getUsersByUserId(owner, null).join();
        if (rights == null) {
            out.println("What may " + tool + " do on the wiki?");
            out.println("  1. The same as you, as it gets your groups: " + names(user));
            out.println("  2. Read, comment and write pages, but not delete them");
            String answer = prompt.line("1 or 2 [1]: ");
            if (answer == null || !answer.strip().matches("[12]?")) {
                throw new CliException("Neither 1 nor 2 was chosen, so no account was created");
            }
            rights = answer.strip().equals("2") ? Rights.WRITE : Rights.SAME;
        }
        return rights == Rights.WRITE ? List.of(writers())
                : user.groups() == null ? List.of() : user.groups().stream().map(User.GroupsItem::id).toList();
    }

    /** The group is only set up when it is created, so what an administrator changes in it stays. */
    private UUID writers() {
        for (GroupCore group : api.groups().getGroups(null).join()) {
            if (GROUP.equalsIgnoreCase(group.name())) {
                return group.id();
            }
        }
        UUID id = api.groups().postGroups(GroupsApi.PostGroupsRequest.builder().name(GROUP).build(), null).join().id();
        GroupRule rule = new GroupRule(UUID.randomUUID().toString(), "Read, discuss and write",
                List.of("read:pages", "read:source", "read:history", "read:assets", "read:comments", "write:comments",
                        "write:pages", "write:tags", "read:glossary", "manage:glossary"),
                GroupRule.Match.START, GroupRule.Mode.ALLOW, "", List.of(), List.of(), List.of());
        api.groups().putGroupsByGroupId(id, GroupsApi.PutGroupsByGroupIdRequest.builder()
                .permissions(List.of("use:mcp")).rules(List.of(rule)).build(), null).join();
        out.println("Created the group \"" + GROUP + "\"");
        return id;
    }

    /** An address that nobody receives mail at, if the wiki has no domain. */
    private String domain() {
        String name = URI.create(host).getHost();
        return name.matches("(?i)([a-z0-9-]+\\.)+[a-z][a-z0-9-]*") ? name : "wiki.invalid";
    }

    private interface Session {
        String use(HttpClient client, String cookie) throws IOException, InterruptedException;
    }

    private String signedIn(UUID site, UUID strategy, String email, String password, Session session)
            throws IOException, InterruptedException {
        // Wiki.js refuses the offer of HTTP/2 that Java makes otherwise.
        try (HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10)).build()) {
            HttpResponse<String> login = send(client, "PUT", "/sites/" + site + "/auth/login", "",
                    Map.of("strategyId", strategy, "username", email, "password", password));
            String cookie = login.headers().allValues("set-cookie").stream().map(value -> value.split(";")[0])
                    .collect(Collectors.joining("; "));
            String next = read(login).path("nextAction").asString("");
            if (cookie.isEmpty() || !next.isEmpty() && !next.equals("redirect")) {
                throw new CliException("The wiki wants more than a password from " + email + " (" + next
                        + "), so it could not be set up");
            }
            String result = session.use(client, cookie);
            send(client, "POST", "/sites/" + site + "/auth/logout", cookie, Map.of());
            return result;
        }
    }

    private String createToken(HttpClient client, String cookie, String email)
            throws IOException, InterruptedException {
        String token = read(send(client, "POST", "/users/profile/tokens", cookie,
                Map.of("name", "wikijs mcp", "expiration", "1y", "scopes", SCOPES))).path("token").asString("");
        if (token.isEmpty()) {
            throw new CliException("The wiki created no token for " + email);
        }
        return token;
    }

    /** The account works without a picture too, so a wiki that refuses it is no error. */
    private void upload(HttpClient client, String cookie, AiTool tool) throws IOException, InterruptedException {
        byte[] logo;
        try (InputStream in = AiAccount.class.getResourceAsStream("avatars/" + tool + ".png")) {
            logo = in.readAllBytes();
        }
        HttpResponse<String> response = client.send(HttpRequest.newBuilder(
                        URI.create(host + "/_api/users/profile/avatar")).timeout(Duration.ofSeconds(30))
                .header("Content-Type", "image/png").header("Cookie", cookie)
                .PUT(HttpRequest.BodyPublishers.ofByteArray(logo)).build(), HttpResponse.BodyHandlers.ofString());
        out.println(tool + ": " + (response.statusCode() < 300 ? "has its logo as the picture"
                : "has no picture, because the wiki refused it: "
                + read(response).path("message").asString("HTTP " + response.statusCode())));
    }

    private HttpResponse<String> send(HttpClient client, String method, String path, String cookie, Object body)
            throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(host + "/_api" + path))
                .timeout(Duration.ofSeconds(30)).header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        if (!cookie.isEmpty()) {
            request.header("Cookie", cookie);
        }
        HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 300 && !path.endsWith("/logout")) {
            throw new CliException("The wiki refused to sign the account in, or to give it a token: "
                    + read(response).path("message").asString("HTTP " + response.statusCode()));
        }
        return response;
    }

    private static JsonNode read(HttpResponse<String> response) {
        try {
            return JSON.readTree(response.body());
        } catch (JacksonException e) {
            return JSON.createObjectNode();
        }
    }
}
