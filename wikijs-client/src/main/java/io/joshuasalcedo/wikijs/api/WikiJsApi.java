// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.client.WikiJsClient;

/// Entry point to every Wiki.js API group.
public final class WikiJsApi {

    private final APIKeysApi apiKeys;
    private final AnalyticsApi analytics;
    private final ApprovalsApi approvals;
    private final AssetsApi assets;
    private final AuditLogApi auditLog;
    private final AuthenticationApi authentication;
    private final BlocksApi blocks;
    private final CommentsApi comments;
    private final GlossaryApi glossary;
    private final GroupsApi groups;
    private final IconsApi icons;
    private final ImportApi import_;
    private final LiveNotesApi liveNotes;
    private final LocalesApi locales;
    private final MailApi mail;
    private final NavigationApi navigation;
    private final NotificationsApi notifications;
    private final OAuthApi oauth;
    private final PagesApi pages;
    private final PersonalAccessTokensApi personalAccessTokens;
    private final SchedulerApi scheduler;
    private final SitesApi sites;
    private final StorageApi storage;
    private final SystemApi system;
    private final TreeApi tree;
    private final UsersApi users;
    private final WebhooksApi webhooks;

    public WikiJsApi(WikiJsClient client) {
        this.apiKeys = new APIKeysApi(client);
        this.analytics = new AnalyticsApi(client);
        this.approvals = new ApprovalsApi(client);
        this.assets = new AssetsApi(client);
        this.auditLog = new AuditLogApi(client);
        this.authentication = new AuthenticationApi(client);
        this.blocks = new BlocksApi(client);
        this.comments = new CommentsApi(client);
        this.glossary = new GlossaryApi(client);
        this.groups = new GroupsApi(client);
        this.icons = new IconsApi(client);
        this.import_ = new ImportApi(client);
        this.liveNotes = new LiveNotesApi(client);
        this.locales = new LocalesApi(client);
        this.mail = new MailApi(client);
        this.navigation = new NavigationApi(client);
        this.notifications = new NotificationsApi(client);
        this.oauth = new OAuthApi(client);
        this.pages = new PagesApi(client);
        this.personalAccessTokens = new PersonalAccessTokensApi(client);
        this.scheduler = new SchedulerApi(client);
        this.sites = new SitesApi(client);
        this.storage = new StorageApi(client);
        this.system = new SystemApi(client);
        this.tree = new TreeApi(client);
        this.users = new UsersApi(client);
        this.webhooks = new WebhooksApi(client);
    }

    public APIKeysApi apiKeys() {
        return apiKeys;
    }

    public AnalyticsApi analytics() {
        return analytics;
    }

    public ApprovalsApi approvals() {
        return approvals;
    }

    public AssetsApi assets() {
        return assets;
    }

    public AuditLogApi auditLog() {
        return auditLog;
    }

    public AuthenticationApi authentication() {
        return authentication;
    }

    public BlocksApi blocks() {
        return blocks;
    }

    public CommentsApi comments() {
        return comments;
    }

    public GlossaryApi glossary() {
        return glossary;
    }

    public GroupsApi groups() {
        return groups;
    }

    public IconsApi icons() {
        return icons;
    }

    public ImportApi import_() {
        return import_;
    }

    public LiveNotesApi liveNotes() {
        return liveNotes;
    }

    public LocalesApi locales() {
        return locales;
    }

    public MailApi mail() {
        return mail;
    }

    public NavigationApi navigation() {
        return navigation;
    }

    public NotificationsApi notifications() {
        return notifications;
    }

    public OAuthApi oauth() {
        return oauth;
    }

    public PagesApi pages() {
        return pages;
    }

    public PersonalAccessTokensApi personalAccessTokens() {
        return personalAccessTokens;
    }

    public SchedulerApi scheduler() {
        return scheduler;
    }

    public SitesApi sites() {
        return sites;
    }

    public StorageApi storage() {
        return storage;
    }

    public SystemApi system() {
        return system;
    }

    public TreeApi tree() {
        return tree;
    }

    public UsersApi users() {
        return users;
    }

    public WebhooksApi webhooks() {
        return webhooks;
    }
}
